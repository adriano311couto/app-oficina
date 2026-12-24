package com.example.server

import com.example.data.AuthResult
import com.example.data.WorkshopRepository
import com.example.data.local.CustomerEntity
import com.example.data.local.UserEntity
import com.example.data.model.OsStatus
import com.example.data.model.StockMoveType
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.data.model.UserRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

data class DesktopServerState(
  val isRunning: Boolean = false,
  val url: String = "",
  val localIp: String = "",
  val port: Int = 8080,
  val activeSessions: Int = 0,
  val errorMessage: String? = null
)

private data class DesktopSession(
  val token: String,
  val userId: Long,
  val workshopId: Long?,
  val sessionVersion: Int,
  val username: String,
  val fullName: String,
  val role: String,
  val createdAtMs: Long,
  @Volatile var lastSeenMs: Long
)

/**
 * Lightweight embedded HTTP/1.1 server enabling Desktop Browser access on the same Wi-Fi/LAN.
 *
 * Safeguards:
 * - Zero external dependencies; pure Kotlin + ServerSocket.
 * - Authenticated via real WorkshopRepository.authenticate() (hashed passwords + trial/block gate).
 * - Session tokens are 32-byte SecureRandom hex strings kept strictly in memory with 8h TTL.
 * - Every authenticated request re-verifies user active flag, sessionVersion, and workshop scoping.
 * - No wildcard CORS headers; strict Content-Security-Policy and X-Content-Type-Options: nosniff.
 * - Never resets or deletes any database record.
 */
class DesktopWebServer(
  private val repository: WorkshopRepository,
  private val appNameProvider: () -> String
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val secureRandom = SecureRandom()
  private val sessions = ConcurrentHashMap<String, DesktopSession>()
  private val loginFailuresByIp = ConcurrentHashMap<String, Pair<Int, Long>>()

  private var serverSocket: ServerSocket? = null
  private var acceptJob: Job? = null

  private val _state = MutableStateFlow(DesktopServerState(localIp = resolveLocalIpv4() ?: "127.0.0.1"))
  val state: StateFlow<DesktopServerState> = _state.asStateFlow()

  private val sessionTtlMs = 8L * 3600L * 1000L
  private val maxBodyBytes = 64 * 1024

  @Synchronized
  fun start() {
    if (_state.value.isRunning) return
    val ip = resolveLocalIpv4() ?: "127.0.0.1"
    var boundSocket: ServerSocket? = null
    var chosenPort = 8080
    for (p in 8080..8090) {
      val attempt = runCatching { ServerSocket(p) }.getOrNull()
      if (attempt != null) {
        boundSocket = attempt
        chosenPort = p
        break
      }
    }
    if (boundSocket == null) {
      _state.value = DesktopServerState(
        isRunning = false,
        localIp = ip,
        errorMessage = "Nenhuma porta disponível (8080–8090) no dispositivo."
      )
      return
    }
    serverSocket = boundSocket
    val url = "http://$ip:$chosenPort"
    _state.value = DesktopServerState(
      isRunning = true,
      url = url,
      localIp = ip,
      port = chosenPort,
      activeSessions = countActiveSessions(),
      errorMessage = null
    )
    acceptJob = scope.launch {
      while (isActive && !boundSocket.isClosed) {
        val client = runCatching { boundSocket.accept() }.getOrNull() ?: break
        launch { handleConnection(client) }
      }
    }
  }

  @Synchronized
  fun stop() {
    acceptJob?.cancel()
    acceptJob = null
    runCatching { serverSocket?.close() }
    serverSocket = null
    sessions.clear()
    loginFailuresByIp.clear()
    val ip = resolveLocalIpv4() ?: "127.0.0.1"
    _state.value = DesktopServerState(
      isRunning = false,
      localIp = ip,
      port = _state.value.port,
      activeSessions = 0
    )
  }

  fun revokeAllSessions() {
    sessions.clear()
    _state.value = _state.value.copy(activeSessions = 0)
  }

  fun refreshIp() {
    val ip = resolveLocalIpv4() ?: "127.0.0.1"
    val s = _state.value
    _state.value = s.copy(
      localIp = ip,
      url = if (s.isRunning) "http://$ip:${s.port}" else ""
    )
  }

  private suspend fun handleConnection(socket: Socket) {
    socket.use { sock ->
      sock.soTimeout = 10_000
      val input = BufferedInputStream(sock.getInputStream())
      val output = BufferedOutputStream(sock.getOutputStream())
      val remoteIp = sock.inetAddress?.hostAddress ?: "unknown"

      val req = readHttpRequest(input) ?: return
      if (req.payloadTooLarge) {
        writeJson(
          output,
          413,
          "Payload Too Large",
          JSONObject().put("message", "Requisição muito grande.")
        )
        return
      }
      try {
        when {
          req.method == "GET" && (req.path == "/" || req.path == "/index.html") -> {
            writeHtml(output, 200, "OK", DesktopWebHtml.buildPage(appNameProvider()))
          }
          req.method == "GET" && req.path == "/api/health" -> {
            val json = JSONObject()
              .put("status", "ok")
              .put("app", appNameProvider())
            writeJson(output, 200, "OK", json)
          }
          req.method == "POST" && req.path == "/api/login" -> {
            handleLogin(output, remoteIp, req.body)
          }
          req.method == "POST" && req.path == "/api/logout" -> {
            extractBearer(req.headers)?.let { sessions.remove(it) }
            updateSessionCount()
            writeJson(output, 200, "OK", JSONObject().put("ok", true))
          }
          req.method == "GET" && req.path == "/api/snapshot" -> {
            val (session, user) = requireAuth(req, output) ?: return
            handleSnapshot(output, session, user)
          }
          req.method == "POST" && req.path == "/api/customers" -> {
            val (session, user) = requireAuth(req, output) ?: return
            handleCreateCustomer(output, session, user, req.body)
          }
          req.method == "PATCH" && req.path == "/api/orders/status" -> {
            val (session, user) = requireAuth(req, output) ?: return
            handleUpdateOrderStatus(output, session, user, req.body)
          }
          req.method == "POST" && req.path == "/api/stock/move" -> {
            val (session, user) = requireAuth(req, output) ?: return
            handleStockMove(output, session, user, req.body)
          }
          else -> {
            writeJson(output, 404, "Not Found", JSONObject().put("error", "Rota não encontrada."))
          }
        }
      } catch (e: Exception) {
        writeJson(
          output,
          500,
          "Internal Server Error",
          JSONObject().put("message", "Erro interno ao processar solicitação.")
        )
      }
    }
  }

  private suspend fun handleLogin(output: BufferedOutputStream, remoteIp: String, body: String) {
    val now = System.currentTimeMillis()
    loginFailuresByIp.entries.removeIf { now >= it.value.second }
    val failInfo = loginFailuresByIp[remoteIp]
    if (failInfo != null && failInfo.first >= 8 && now < failInfo.second) {
      writeJson(
        output,
        429,
        "Too Many Requests",
        JSONObject().put("message", "Muitas tentativas deste computador. Aguarde 1 minuto.")
      )
      return
    }
    val json = runCatching { JSONObject(body) }.getOrNull()
    val username = json?.optString("username", "")?.trim().orEmpty()
    val password = json?.optString("password", "").orEmpty()
    if (username.isBlank() || password.isBlank()) {
      writeJson(output, 400, "Bad Request", JSONObject().put("message", "Informe usuário/e-mail e senha."))
      return
    }

    when (val res = repository.authenticate(username, password)) {
      is AuthResult.Error -> {
        val count = if (failInfo != null && now < failInfo.second) failInfo.first + 1 else 1
        loginFailuresByIp[remoteIp] = count to (now + 60_000L)
        writeJson(output, 401, "Unauthorized", JSONObject().put("message", res.message))
      }
      is AuthResult.Success -> {
        val user = res.user
        val isAdmin = user.role == UserRole.SUPER_ADMIN.name
        if (!isAdmin && user.workshopId != null) {
          val ws = repository.enforceWorkshopSubscription(user.workshopId, forceNetwork = false)
          if (ws != null && ws.isBlockedOrCanceled()) {
            writeJson(
              output,
              403,
              "Forbidden",
              JSONObject().put(
                "message",
                "Seu período de teste ou contrato está bloqueado. Renove pelo aplicativo ou WhatsApp do administrador."
              )
            )
            return
          }
        }
        loginFailuresByIp.remove(remoteIp)
        val token = generateSecureToken()
        val session = DesktopSession(
          token = token,
          userId = user.id,
          workshopId = user.workshopId,
          sessionVersion = user.sessionVersion,
          username = user.username,
          fullName = user.fullName,
          role = user.role,
          createdAtMs = now,
          lastSeenMs = now
        )
        sessions[token] = session
        updateSessionCount()
        val payload = JSONObject()
          .put("token", token)
          .put("isAdmin", isAdmin)
          .put(
            "user",
            JSONObject()
              .put("id", user.id)
              .put("username", user.username)
              .put("fullName", user.fullName)
              .put("role", user.role)
              .put("roleLabel", UserRole.fromRaw(user.role).label)
          )
        writeJson(output, 200, "OK", payload)
      }
    }
  }

  private suspend fun requireAuth(
    req: ParsedHttpRequest,
    output: BufferedOutputStream
  ): Pair<DesktopSession, UserEntity>? {
    val token = extractBearer(req.headers)
    if (token.isNullOrBlank()) {
      writeJson(output, 401, "Unauthorized", JSONObject().put("message", "Autenticação obrigatória."))
      return null
    }
    val session = sessions[token]
    val now = System.currentTimeMillis()
    if (session == null || now - session.lastSeenMs > sessionTtlMs) {
      sessions.remove(token)
      updateSessionCount()
      writeJson(output, 401, "Unauthorized", JSONObject().put("message", "Sessão expirada."))
      return null
    }
    val user = repository.allUsers.first().firstOrNull { it.id == session.userId }
    if (user == null || !user.active || user.sessionVersion != session.sessionVersion) {
      sessions.remove(token)
      updateSessionCount()
      writeJson(output, 401, "Unauthorized", JSONObject().put("message", "Sessão revogada pelo administrador."))
      return null
    }
    if (user.role != UserRole.SUPER_ADMIN.name && user.workshopId != null) {
      val ws = repository.enforceWorkshopSubscription(user.workshopId, forceNetwork = false)
      if (ws != null && ws.isBlockedOrCanceled()) {
        writeJson(
          output,
          403,
          "Forbidden",
          JSONObject().put("message", "Acesso bloqueado por vencimento do teste ou contrato.")
        )
        return null
      }
    }
    session.lastSeenMs = now
    return session to user
  }

  private suspend fun handleSnapshot(
    output: BufferedOutputStream,
    session: DesktopSession,
    user: UserEntity
  ) {
    val isAdmin = user.role == UserRole.SUPER_ADMIN.name
    val wid = user.workshopId
    val trustedNow = repository.resolveAndPersistTrustedNow(forceNetwork = false)

    val allWs = repository.allWorkshops.first()
    val scopedWs = if (isAdmin) allWs else allWs.filter { it.id == wid }
    val allOrders = repository.allOrdersFullGlobal.first().filter { isAdmin || it.order.workshopId == wid }
    val allCustomers = repository.allCustomersGlobal.first().filter { isAdmin || it.workshopId == wid }
    val allVehicles = repository.allVehiclesGlobal.first().filter { isAdmin || it.workshopId == wid }
    val allParts = repository.allPartsGlobal.first().filter { isAdmin || it.workshopId == wid }
    val allTx = repository.allTransactionsGlobal.first().filter { isAdmin || it.workshopId == wid }

    val vehiclesByCust = allVehicles.groupBy { it.customerId }
    val ordersByCust = allOrders.groupBy { it.order.customerId }

    val openOrders = allOrders.count {
      it.order.status != OsStatus.PRONTO_ENTREGUE.name && it.order.status != OsStatus.CANCELADO.name
    }
    val inProgress = allOrders.count { it.order.status == OsStatus.EM_EXECUCAO.name }
    val quotes = allOrders.count { it.order.status == OsStatus.ORCAMENTO.name }
    val lowStock = allParts.count { it.currentStock <= it.minStock }
    val revenuePaid = allTx
      .filter { it.type == TransactionType.RECEITA.name && it.status == TransactionStatus.PAGO.name }
      .sumOf { it.amount }
    val expensePaid = allTx
      .filter { it.type == TransactionType.DESPESA.name && it.status == TransactionStatus.PAGO.name }
      .sumOf { it.amount }

    val scopeLabel = if (isAdmin) {
      "Todas as Unidades (${allWs.size})"
    } else {
      scopedWs.firstOrNull()?.tradeName ?: appNameProvider()
    }

    val ordersArr = JSONArray()
    allOrders.take(250).forEach { full ->
      val vehicleLabel = full.vehicle?.let { "${it.brand} ${it.model} (${it.year})" } ?: "-"
      ordersArr.put(
        JSONObject()
          .put("id", full.order.id)
          .put("orderNumber", full.order.orderNumber)
          .put("customerName", full.customer?.name ?: "-")
          .put("vehicleLabel", vehicleLabel)
          .put("vehiclePlate", full.vehicle?.plate ?: "-")
          .put("problem", full.order.customerComplaint)
          .put("total", full.total)
          .put("entryDate", full.order.entryDate)
          .put("status", full.order.status)
      )
    }

    val custArr = JSONArray()
    allCustomers.take(300).forEach { c ->
      val plates = vehiclesByCust[c.id].orEmpty().joinToString(", ") { it.plate }
      custArr.put(
        JSONObject()
          .put("id", c.id)
          .put("name", c.name)
          .put("isCompany", c.isCompany)
          .put("phone", c.phone)
          .put("document", c.document)
          .put("email", c.email)
          .put("plates", plates.ifBlank { "-" })
          .put("ordersCount", ordersByCust[c.id].orEmpty().size)
      )
    }

    val partsArr = JSONArray()
    allParts.take(300).forEach { p ->
      partsArr.put(
        JSONObject()
          .put("id", p.id)
          .put("code", p.sku)
          .put("name", p.name)
          .put("brand", p.brandApplication)
          .put("currentStock", p.currentStock)
          .put("minStock", p.minStock)
          .put("salePrice", p.salePrice)
      )
    }

    val txArr = JSONArray()
    allTx.take(250).forEach { tx ->
      txArr.put(
        JSONObject()
          .put("id", tx.id)
          .put("dueDate", tx.dueDate)
          .put("timestamp", tx.timestamp)
          .put("description", tx.description)
          .put("category", tx.category)
          .put("type", tx.type)
          .put("status", tx.status)
          .put("amount", tx.amount)
      )
    }

    val wsArr = JSONArray()
    if (isAdmin) {
      allWs.forEach { ws ->
        wsArr.put(
          JSONObject()
            .put("id", ws.id)
            .put("tradeName", ws.tradeName)
            .put("cnpj", ws.cnpj)
            .put("phone", ws.phone)
            .put("email", ws.email)
            .put("subscriptionStatus", ws.subscriptionStatus)
            .put("subscriptionDueDate", ws.subscriptionDueDate)
            .put("statusLabel", ws.subscriptionStatusLabel(trustedNow))
        )
      }
    }

    val root = JSONObject()
      .put("scopeLabel", scopeLabel)
      .put("serverTime", trustedNow)
      .put(
        "kpis",
        JSONObject()
          .put("openOrders", openOrders)
          .put("inProgressOrders", inProgress)
          .put("quotes", quotes)
          .put("customers", allCustomers.size)
          .put("vehicles", allVehicles.size)
          .put("lowStock", lowStock)
          .put("revenuePaid", revenuePaid)
          .put("expensePaid", expensePaid)
      )
      .put("orders", ordersArr)
      .put("customers", custArr)
      .put("parts", partsArr)
      .put("transactions", txArr)
      .put("workshops", wsArr)

    writeJson(output, 200, "OK", root)
  }

  private suspend fun handleCreateCustomer(
    output: BufferedOutputStream,
    session: DesktopSession,
    user: UserEntity,
    body: String
  ) {
    val targetWorkshopId = user.workshopId ?: repository.allWorkshops.first().firstOrNull()?.id
    if (targetWorkshopId == null) {
      writeJson(output, 400, "Bad Request", JSONObject().put("message", "Nenhuma oficina vinculada."))
      return
    }
    val json = runCatching { JSONObject(body) }.getOrNull()
    val name = json?.optString("name", "")?.trim().orEmpty().take(120)
    val phone = json?.optString("phone", "")?.trim().orEmpty().take(32)
    if (name.isBlank() || phone.isBlank()) {
      writeJson(output, 400, "Bad Request", JSONObject().put("message", "Nome e telefone são obrigatórios."))
      return
    }
    val customer = CustomerEntity(
      workshopId = targetWorkshopId,
      isCompany = json?.optBoolean("isCompany", false) ?: false,
      name = name,
      phone = phone,
      document = json?.optString("document", "")?.trim().orEmpty().take(24),
      email = json?.optString("email", "")?.trim().orEmpty().take(120),
      address = json?.optString("address", "")?.trim().orEmpty().take(200)
    )
    val id = repository.saveCustomer(targetWorkshopId, customer)
    repository.logAudit(
      actor = user,
      workshopId = targetWorkshopId,
      action = "CLIENTE_CRIADO_WEB",
      module = "CLIENTES",
      targetLabel = name,
      details = "Cadastrado via Acesso Desktop (Navegador)."
    )
    writeJson(output, 201, "Created", JSONObject().put("id", id).put("ok", true))
  }

  private suspend fun handleUpdateOrderStatus(
    output: BufferedOutputStream,
    session: DesktopSession,
    user: UserEntity,
    body: String
  ) {
    val json = runCatching { JSONObject(body) }.getOrNull()
    val orderId = json?.optLong("orderId", -1L) ?: -1L
    val statusRaw = json?.optString("status", "")?.trim().orEmpty()
    val newStatus = runCatching { OsStatus.valueOf(statusRaw) }.getOrNull()
    if (orderId <= 0L || newStatus == null) {
      writeJson(output, 400, "Bad Request", JSONObject().put("message", "OS ou status inválido."))
      return
    }
    val isAdmin = user.role == UserRole.SUPER_ADMIN.name
    val existing = repository.allOrdersGlobal.first().firstOrNull { it.id == orderId }
    if (existing == null || (!isAdmin && existing.workshopId != user.workshopId)) {
      writeJson(output, 403, "Forbidden", JSONObject().put("message", "Sem permissão para alterar esta OS."))
      return
    }
    repository.quickUpdateOrderStatus(existing.workshopId, existing, newStatus)
    repository.logAudit(
      actor = user,
      workshopId = existing.workshopId,
      action = "OS_STATUS_WEB",
      module = "ORDENS_SERVICO",
      targetLabel = "OS #${existing.orderNumber}",
      details = "Status alterado para ${newStatus.label} via Acesso Desktop (Navegador)."
    )
    writeJson(output, 200, "OK", JSONObject().put("ok", true))
  }

  private suspend fun handleStockMove(
    output: BufferedOutputStream,
    session: DesktopSession,
    user: UserEntity,
    body: String
  ) {
    val json = runCatching { JSONObject(body) }.getOrNull()
    val partId = json?.optLong("partId", -1L) ?: -1L
    val qty = json?.optDouble("quantity", 0.0) ?: 0.0
    val typeRaw = json?.optString("type", "")?.trim().orEmpty()
    val note = json?.optString("note", "")?.trim().orEmpty().take(160)
    val moveType = when (typeRaw) {
      StockMoveType.ENTRADA.name -> StockMoveType.ENTRADA
      StockMoveType.SAIDA_MANUAL.name -> StockMoveType.SAIDA_MANUAL
      else -> null
    }
    if (partId <= 0L || moveType == null || qty <= 0.0 || qty.isNaN() || qty.isInfinite()) {
      writeJson(output, 400, "Bad Request", JSONObject().put("message", "Informe peça, operação e quantidade válida."))
      return
    }
    val isAdmin = user.role == UserRole.SUPER_ADMIN.name
    val part = repository.allPartsGlobal.first().firstOrNull { it.id == partId }
    if (part == null || (!isAdmin && part.workshopId != user.workshopId)) {
      writeJson(output, 403, "Forbidden", JSONObject().put("message", "Sem permissão para movimentar esta peça."))
      return
    }
    repository.recordStockMovement(
      workshopId = part.workshopId,
      partId = part.id,
      type = moveType,
      quantity = qty,
      note = note.ifBlank { "Movimentação via Acesso Desktop" },
      performedByName = "${user.fullName} (Web)"
    )
    writeJson(output, 200, "OK", JSONObject().put("ok", true))
  }

  private fun countActiveSessions(): Int {
    val now = System.currentTimeMillis()
    sessions.entries.removeIf { now - it.value.lastSeenMs > sessionTtlMs }
    return sessions.size
  }

  private fun updateSessionCount() {
    _state.value = _state.value.copy(activeSessions = countActiveSessions())
  }

  private fun generateSecureToken(): String {
    val bytes = ByteArray(32)
    secureRandom.nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
  }

  private fun extractBearer(headers: Map<String, String>): String? {
    val auth = headers["authorization"] ?: return null
    return if (auth.startsWith("Bearer ", ignoreCase = true)) {
      auth.substring(7).trim().takeIf { it.length in 32..128 }
    } else null
  }

  private data class ParsedHttpRequest(
    val method: String,
    val path: String,
    val headers: Map<String, String>,
    val body: String,
    val payloadTooLarge: Boolean = false
  )

  private fun readHttpRequest(input: BufferedInputStream): ParsedHttpRequest? {
    val headerBuf = ByteArrayOutputStream()
    var prev3 = 0; var prev2 = 0; var prev1 = 0
    while (headerBuf.size() < 16_384) {
      val b = input.read()
      if (b == -1) return null
      headerBuf.write(b)
      if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) break
      prev3 = prev2; prev2 = prev1; prev1 = b
    }
    val rawHeaders = headerBuf.toString(StandardCharsets.UTF_8.name())
    val lines = rawHeaders.split("\r\n").filter { it.isNotEmpty() }
    if (lines.isEmpty()) return null
    val requestParts = lines.first().split(" ")
    if (requestParts.size < 2) return null
    val method = requestParts[0].uppercase()
    val rawTarget = requestParts[1]
    val path = rawTarget.substringBefore("?")

    val headers = HashMap<String, String>()
    for (i in 1 until lines.size) {
      val idx = lines[i].indexOf(':')
      if (idx > 0) {
        headers[lines[i].substring(0, idx).trim().lowercase()] = lines[i].substring(idx + 1).trim()
      }
    }

    val declaredLen = headers["content-length"]?.toIntOrNull() ?: 0
    if (declaredLen < 0 || declaredLen > maxBodyBytes) {
      return ParsedHttpRequest(method, path, headers, "", payloadTooLarge = true)
    }
    val bodyBytes = ByteArray(declaredLen)
    var readTotal = 0
    while (readTotal < declaredLen) {
      val r = input.read(bodyBytes, readTotal, declaredLen - readTotal)
      if (r <= 0) break
      readTotal += r
    }
    val body = String(bodyBytes, 0, readTotal, StandardCharsets.UTF_8)
    return ParsedHttpRequest(method, path, headers, body)
  }

  private fun writeHtml(output: BufferedOutputStream, code: Int, reason: String, html: String) {
    val bytes = html.toByteArray(StandardCharsets.UTF_8)
    val head = buildString {
      append("HTTP/1.1 $code $reason\r\n")
      append("Content-Type: text/html; charset=utf-8\r\n")
      append("Content-Length: ${bytes.size}\r\n")
      append("Cache-Control: no-store\r\n")
      append("X-Content-Type-Options: nosniff\r\n")
      append("Content-Security-Policy: default-src 'self'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; img-src 'self' data:; connect-src 'self'\r\n")
      append("Connection: close\r\n\r\n")
    }
    output.write(head.toByteArray(StandardCharsets.UTF_8))
    output.write(bytes)
    output.flush()
  }

  private fun writeJson(output: BufferedOutputStream, code: Int, reason: String, json: JSONObject) {
    val bytes = json.toString().toByteArray(StandardCharsets.UTF_8)
    val head = buildString {
      append("HTTP/1.1 $code $reason\r\n")
      append("Content-Type: application/json; charset=utf-8\r\n")
      append("Content-Length: ${bytes.size}\r\n")
      append("Cache-Control: no-store\r\n")
      append("X-Content-Type-Options: nosniff\r\n")
      append("Connection: close\r\n\r\n")
    }
    output.write(head.toByteArray(StandardCharsets.UTF_8))
    output.write(bytes)
    output.flush()
  }

  private fun resolveLocalIpv4(): String? = runCatching {
    val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
    var fallback: String? = null
    while (interfaces.hasMoreElements()) {
      val ni = interfaces.nextElement()
      if (!ni.isUp || ni.isLoopback) continue
      val addrs = ni.inetAddresses
      while (addrs.hasMoreElements()) {
        val addr = addrs.nextElement()
        if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
          val ip = addr.hostAddress ?: continue
          if (ip.startsWith("192.168.") || ip.startsWith("10.")) return ip
          if (fallback == null) fallback = ip
        }
      }
    }
    fallback
  }.getOrNull()
}
