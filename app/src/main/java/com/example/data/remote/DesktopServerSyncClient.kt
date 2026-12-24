package com.example.data.remote

import android.content.Context
import androidx.core.content.edit
import com.example.data.WorkshopRepository
import com.example.data.local.CustomerEntity
import com.example.data.local.FinancialTransactionEntity
import com.example.data.local.PartEntity
import com.example.data.local.ServiceOrderEntity
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopEntity
import com.example.data.model.PaymentMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class DesktopSyncState(
  val serverUrl: String = "",
  val isConnected: Boolean = false,
  val isAuthenticated: Boolean = false,
  val connectedUserName: String = "",
  val remoteDatabaseName: String = "",
  val needsInitialSetup: Boolean = false,
  val isBusy: Boolean = false,
  val lastSyncAtMs: Long = 0L,
  val statusMessage: String? = null,
  val isError: Boolean = false
)

/**
 * Client for synchronizing the Android app with the Windows Desktop SQLite Server (AutoGestServer.exe).
 *
 * Security & durability:
 * - Only non-sensitive server URL and last-sync timestamp are persisted in SharedPreferences.
 * - Bearer session token is kept strictly in memory.
 * - Sync is strictly additive/upsert (never resets or deletes local or remote records).
 */
class DesktopServerSyncClient(
  context: Context,
  private val repository: WorkshopRepository
) {
  private val prefs = context.applicationContext.getSharedPreferences("autogest_desktop_sync_prefs", Context.MODE_PRIVATE)

  @Volatile
  private var sessionToken: String? = null

  private val _state = MutableStateFlow(
    DesktopSyncState(
      serverUrl = prefs.getString(KEY_URL, "") ?: "",
      lastSyncAtMs = prefs.getLong(KEY_LAST_SYNC, 0L)
    )
  )
  val state: StateFlow<DesktopSyncState> = _state.asStateFlow()

  fun updateServerUrl(raw: String) {
    val clean = raw.trim()
    prefs.edit { putString(KEY_URL, clean) }
    if (clean != _state.value.serverUrl) {
      sessionToken = null
      _state.value = _state.value.copy(
        serverUrl = clean,
        isConnected = false,
        isAuthenticated = false,
        connectedUserName = "",
        statusMessage = null,
        isError = false
      )
    }
  }

  private fun normalizeBaseUrl(raw: String): String? {
    val trimmed = raw.trim().trimEnd('/')
    if (trimmed.isBlank()) return null
    val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
      trimmed
    } else {
      "http://$trimmed"
    }
    return runCatching {
      val uri = URI(withScheme)
      val scheme = uri.scheme?.lowercase()
      if ((scheme != "http" && scheme != "https") || uri.host.isNullOrBlank()) null
      else withScheme
    }.getOrNull()
  }

  suspend fun testConnection(rawUrl: String) {
    val base = normalizeBaseUrl(rawUrl)
    if (base == null) {
      _state.value = _state.value.copy(
        isConnected = false,
        statusMessage = "Endereço inválido. Use o formato http://192.168.x.x:8080",
        isError = true
      )
      return
    }
    prefs.edit { putString(KEY_URL, base) }
    _state.value = _state.value.copy(serverUrl = base, isBusy = true, statusMessage = null, isError = false)

    val result = withContext(Dispatchers.IO) {
      httpRequest("GET", "$base/api/health", null, null)
    }
    if (result.code in 200..299 && result.json != null) {
      val dbName = result.json.optString("database", "autogest_producao.db")
      val needsSetup = result.json.optBoolean("needsSetup", false)
      _state.value = _state.value.copy(
        isConnected = true,
        isBusy = false,
        remoteDatabaseName = dbName,
        needsInitialSetup = needsSetup,
        statusMessage = if (needsSetup) {
          "Servidor encontrado ($dbName), mas ainda precisa criar o Administrador inicial no navegador do PC."
        } else {
          "Conectado ao servidor desktop ($dbName)."
        },
        isError = false
      )
    } else {
      _state.value = _state.value.copy(
        isConnected = false,
        isAuthenticated = false,
        isBusy = false,
        statusMessage = result.error ?: "Não foi possível conectar. Verifique o IP, a porta 8080 e se o AutoGestServer.exe está aberto.",
        isError = true
      )
    }
  }

  suspend fun login(username: String, password: String) {
    val base = normalizeBaseUrl(_state.value.serverUrl)
    if (base == null) {
      _state.value = _state.value.copy(statusMessage = "Informe e teste o endereço do servidor primeiro.", isError = true)
      return
    }
    if (username.isBlank() || password.isBlank()) {
      _state.value = _state.value.copy(statusMessage = "Informe usuário e senha do servidor desktop.", isError = true)
      return
    }
    _state.value = _state.value.copy(isBusy = true, statusMessage = null, isError = false)
    val body = JSONObject().put("username", username.trim()).put("password", password)
    val result = withContext(Dispatchers.IO) {
      httpRequest("POST", "$base/api/login", body.toString(), null)
    }
    if (result.code in 200..299 && result.json != null) {
      val token = result.json.optString("token", "")
      val userObj = result.json.optJSONObject("user")
      val fullName = userObj?.optString("fullName", username).orEmpty()
      sessionToken = token.takeIf { it.isNotBlank() }
      _state.value = _state.value.copy(
        isConnected = true,
        isAuthenticated = sessionToken != null,
        connectedUserName = fullName,
        isBusy = false,
        statusMessage = "Autenticado no PC como $fullName.",
        isError = false
      )
    } else {
      val msg = result.json?.optString("message")?.takeIf { it.isNotBlank() } ?: result.error ?: "Credenciais inválidas."
      _state.value = _state.value.copy(isBusy = false, isAuthenticated = false, statusMessage = msg, isError = true)
    }
  }

  fun disconnect() {
    sessionToken = null
    _state.value = _state.value.copy(
      isAuthenticated = false,
      connectedUserName = "",
      statusMessage = "Desconectado do servidor desktop.",
      isError = false
    )
  }

  suspend fun syncNow(isSuperAdmin: Boolean, activeWorkshopId: Long?) {
    val base = normalizeBaseUrl(_state.value.serverUrl)
    val token = sessionToken
    if (base == null || token.isNullOrBlank()) {
      _state.value = _state.value.copy(statusMessage = "Conecte e faça login no servidor desktop antes de sincronizar.", isError = true)
      return
    }
    _state.value = _state.value.copy(isBusy = true, statusMessage = "Sincronizando dados...", isError = false)

    val syncOutcome = withContext(Dispatchers.IO) {
      runCatching {
        // 1. Gather local data scoped to user's authorization
        val workshops = repository.allWorkshops.first().filter { isSuperAdmin || it.id == activeWorkshopId }
        val customers = repository.allCustomersGlobal.first().filter { isSuperAdmin || it.workshopId == activeWorkshopId }
        val vehicles = repository.allVehiclesGlobal.first().filter { isSuperAdmin || it.workshopId == activeWorkshopId }
        val parts = repository.allPartsGlobal.first().filter { isSuperAdmin || it.workshopId == activeWorkshopId }
        val orders = repository.allOrdersFullGlobal.first().filter { isSuperAdmin || it.order.workshopId == activeWorkshopId }
        val transactions = repository.allTransactionsGlobal.first().filter { isSuperAdmin || it.workshopId == activeWorkshopId }

        val pushPayload = JSONObject().apply {
          put("workshops", JSONArray().apply {
            workshops.forEach { w ->
              put(
                JSONObject()
                  .put("id", w.id)
                  .put("tradeName", w.tradeName)
                  .put("cnpj", w.cnpj)
                  .put("phone", w.phone)
                  .put("email", w.email)
                  .put("plan", w.plan)
                  .put("subscriptionStatus", w.subscriptionStatus)
                  .put("subscriptionDueDate", w.subscriptionDueDate)
                  .put("active", w.active)
              )
            }
          })
          put("customers", JSONArray().apply {
            customers.forEach { c ->
              put(
                JSONObject()
                  .put("id", c.id)
                  .put("workshopId", c.workshopId)
                  .put("isCompany", c.isCompany)
                  .put("name", c.name)
                  .put("document", c.document)
                  .put("phone", c.phone)
                  .put("email", c.email)
                  .put("address", c.address)
                  .put("notes", c.notes)
              )
            }
          })
          put("vehicles", JSONArray().apply {
            vehicles.forEach { v ->
              put(
                JSONObject()
                  .put("id", v.id)
                  .put("workshopId", v.workshopId)
                  .put("customerId", v.customerId)
                  .put("plate", v.plate)
                  .put("brand", v.brand)
                  .put("model", v.model)
                  .put("year", v.year)
                  .put("color", v.color)
                  .put("fuelType", v.fuelType)
                  .put("currentKm", v.currentKm)
                  .put("chassis", v.chassis)
                  .put("renavam", v.renavam)
              )
            }
          })
          put("parts", JSONArray().apply {
            parts.forEach { p ->
              put(
                JSONObject()
                  .put("id", p.id)
                  .put("workshopId", p.workshopId)
                  .put("sku", p.sku)
                  .put("name", p.name)
                  .put("category", p.category)
                  .put("brandApplication", p.brandApplication)
                  .put("unit", p.unit)
                  .put("costPrice", p.costPrice)
                  .put("salePrice", p.salePrice)
                  .put("currentStock", p.currentStock)
                  .put("minStock", p.minStock)
              )
            }
          })
          put("orders", JSONArray().apply {
            orders.forEach { full ->
              val o = full.order
              put(
                JSONObject()
                  .put("id", o.id)
                  .put("workshopId", o.workshopId)
                  .put("orderNumber", o.orderNumber)
                  .put("customerId", o.customerId)
                  .put("vehicleId", o.vehicleId)
                  .put("status", o.status)
                  .put("entryKm", o.entryKm)
                  .put("entryDate", o.entryDate)
                  .put("customerComplaint", o.customerComplaint)
                  .put("technicalDiagnosis", o.technicalDiagnosis)
                  .put("generalDiscount", o.generalDiscount)
                  .put("notes", o.notes)
                  .put("total", full.total)
              )
            }
          })
          put("transactions", JSONArray().apply {
            transactions.forEach { tx ->
              put(
                JSONObject()
                  .put("id", tx.id)
                  .put("workshopId", tx.workshopId)
                  .put("description", tx.description)
                  .put("category", tx.category)
                  .put("type", tx.type)
                  .put("status", tx.status)
                  .put("amount", tx.amount)
                  .put("dueDate", tx.dueDate)
                  .put("timestamp", tx.timestamp)
              )
            }
          })
        }

        // 2. Push local -> desktop SQLite (upsert)
        val pushRes = httpRequest("POST", "$base/api/sync/push", pushPayload.toString(), token)
        if (pushRes.code !in 200..299) {
          val msg = pushRes.json?.optString("message")?.takeIf { it.isNotBlank() } ?: pushRes.error ?: "Falha ao enviar dados."
          if (pushRes.code == 401) sessionToken = null
          throw IllegalStateException(msg)
        }

        // 3. Pull desktop SQLite -> local Room (additive INSERT OR IGNORE only; never overwrites or deletes!)
        val pullRes = httpRequest("GET", "$base/api/sync/pull", null, token)
        var pulledCount = 0
        if (pullRes.code in 200..299 && pullRes.json != null) {
          val localCustIds = repository.allCustomersGlobal.first().map { it.id }.toSet()
          val remoteCusts = pullRes.json.optJSONArray("customers") ?: JSONArray()
          for (i in 0 until remoteCusts.length()) {
            val c = remoteCusts.optJSONObject(i) ?: continue
            val id = c.optLong("id", 0L)
            val wid = c.optLong("workshop_id", 0L)
            if (id > 0L && wid > 0L && id !in localCustIds && (isSuperAdmin || wid == activeWorkshopId)) {
              val inserted = repository.importCustomerFromSync(
                CustomerEntity(
                  id = id,
                  workshopId = wid,
                  isCompany = c.optInt("is_company", 0) == 1,
                  name = c.optString("name", ""),
                  document = c.optString("document", ""),
                  phone = c.optString("phone", ""),
                  email = c.optString("email", ""),
                  address = c.optString("address", ""),
                  notes = c.optString("notes", "")
                )
              )
              if (inserted) pulledCount++
            }
          }

          val localVehIds = repository.allVehiclesGlobal.first().map { it.id }.toSet()
          val remoteVehs = pullRes.json.optJSONArray("vehicles") ?: JSONArray()
          for (i in 0 until remoteVehs.length()) {
            val v = remoteVehs.optJSONObject(i) ?: continue
            val id = v.optLong("id", 0L)
            val wid = v.optLong("workshop_id", 0L)
            if (id > 0L && wid > 0L && id !in localVehIds && (isSuperAdmin || wid == activeWorkshopId)) {
              val inserted = repository.importVehicleFromSync(
                VehicleEntity(
                  id = id,
                  workshopId = wid,
                  customerId = v.optLong("customer_id", 0L),
                  plate = v.optString("plate", ""),
                  brand = v.optString("brand", ""),
                  model = v.optString("model", ""),
                  year = v.optString("year", ""),
                  color = v.optString("color", ""),
                  fuelType = v.optString("fuel_type", ""),
                  currentKm = v.optInt("current_km", 0),
                  chassis = v.optString("chassis", ""),
                  renavam = v.optString("renavam", "")
                )
              )
              if (inserted) pulledCount++
            }
          }

          val localPartIds = repository.allPartsGlobal.first().map { it.id }.toSet()
          val remoteParts = pullRes.json.optJSONArray("parts") ?: JSONArray()
          for (i in 0 until remoteParts.length()) {
            val p = remoteParts.optJSONObject(i) ?: continue
            val id = p.optLong("id", 0L)
            val wid = p.optLong("workshop_id", 0L)
            if (id > 0L && wid > 0L && id !in localPartIds && (isSuperAdmin || wid == activeWorkshopId)) {
              val inserted = repository.importPartFromSync(
                PartEntity(
                  id = id,
                  workshopId = wid,
                  sku = p.optString("sku", ""),
                  name = p.optString("name", ""),
                  category = p.optString("category", ""),
                  brandApplication = p.optString("brand_application", ""),
                  unit = p.optString("unit", "UN"),
                  costPrice = p.optDouble("cost_price", 0.0).takeIf { it.isFinite() } ?: 0.0,
                  salePrice = p.optDouble("sale_price", 0.0).takeIf { it.isFinite() } ?: 0.0,
                  currentStock = p.optDouble("current_stock", 0.0).takeIf { it.isFinite() } ?: 0.0,
                  minStock = p.optDouble("min_stock", 0.0).takeIf { it.isFinite() } ?: 0.0
                )
              )
              if (inserted) pulledCount++
            }
          }

          val localOrderIds = repository.allOrdersGlobal.first().map { it.id }.toSet()
          val remoteOrders = pullRes.json.optJSONArray("orders") ?: JSONArray()
          for (i in 0 until remoteOrders.length()) {
            val o = remoteOrders.optJSONObject(i) ?: continue
            val id = o.optLong("id", 0L)
            val wid = o.optLong("workshop_id", 0L)
            if (id > 0L && wid > 0L && id !in localOrderIds && (isSuperAdmin || wid == activeWorkshopId)) {
              val entryDate = o.optLong("entry_date", System.currentTimeMillis())
              val inserted = repository.importServiceOrderFromSync(
                ServiceOrderEntity(
                  id = id,
                  workshopId = wid,
                  orderNumber = o.optInt("order_number", 0),
                  customerId = o.optLong("customer_id", 0L),
                  vehicleId = o.optLong("vehicle_id", 0L),
                  status = o.optString("status", "ORCAMENTO").ifBlank { "ORCAMENTO" },
                  entryKm = o.optInt("entry_km", 0),
                  entryDate = if (entryDate > 0L) entryDate else System.currentTimeMillis(),
                  customerComplaint = o.optString("customer_complaint", ""),
                  technicalDiagnosis = o.optString("technical_diagnosis", ""),
                  generalDiscount = o.optDouble("general_discount", 0.0).takeIf { it.isFinite() } ?: 0.0,
                  notes = o.optString("notes", "")
                )
              )
              if (inserted) pulledCount++
            }
          }

          val localTxIds = repository.allTransactionsGlobal.first().map { it.id }.toSet()
          val remoteTxs = pullRes.json.optJSONArray("transactions") ?: JSONArray()
          for (i in 0 until remoteTxs.length()) {
            val tx = remoteTxs.optJSONObject(i) ?: continue
            val id = tx.optLong("id", 0L)
            val wid = tx.optLong("workshop_id", 0L)
            if (id > 0L && wid > 0L && id !in localTxIds && (isSuperAdmin || wid == activeWorkshopId)) {
              val dueDate = tx.optLong("due_date", System.currentTimeMillis())
              val timestamp = tx.optLong("timestamp", System.currentTimeMillis())
              val inserted = repository.importTransactionFromSync(
                FinancialTransactionEntity(
                  id = id,
                  workshopId = wid,
                  type = tx.optString("type", "RECEITA").ifBlank { "RECEITA" },
                  category = tx.optString("category", "Geral"),
                  description = tx.optString("description", ""),
                  amount = tx.optDouble("amount", 0.0).takeIf { it.isFinite() } ?: 0.0,
                  paymentMethod = PaymentMethod.PIX.name,
                  status = tx.optString("status", "PENDENTE").ifBlank { "PENDENTE" },
                  dueDate = if (dueDate > 0L) dueDate else System.currentTimeMillis(),
                  timestamp = if (timestamp > 0L) timestamp else System.currentTimeMillis()
                )
              )
              if (inserted) pulledCount++
            }
          }

          if (isSuperAdmin) {
            val localWsIds = repository.allWorkshops.first().map { it.id }.toSet()
            val remoteWs = pullRes.json.optJSONArray("workshops") ?: JSONArray()
            for (i in 0 until remoteWs.length()) {
              val w = remoteWs.optJSONObject(i) ?: continue
              val id = w.optLong("id", 0L)
              if (id > 0L && id !in localWsIds) {
                val inserted = repository.importWorkshopFromSync(
                  WorkshopEntity(
                    id = id,
                    tradeName = w.optString("trade_name", ""),
                    cnpj = w.optString("cnpj", ""),
                    phone = w.optString("phone", ""),
                    email = w.optString("email", ""),
                    plan = w.optString("plan", "Profissional"),
                    subscriptionStatus = w.optString("subscription_status", "ATIVO"),
                    subscriptionDueDate = w.optLong("subscription_due_date", System.currentTimeMillis() + 30L * 86_400_000L),
                    active = w.optInt("active", 1) == 1
                  )
                )
                if (inserted) pulledCount++
              }
            }
          }
        }

        val pushedTotal = customers.size + vehicles.size + parts.size + orders.size + transactions.size + workshops.size
        Pair(pushedTotal, pulledCount)
      }
    }

    syncOutcome.onSuccess { (pushed, pulled) ->
      val now = System.currentTimeMillis()
      prefs.edit { putLong(KEY_LAST_SYNC, now) }
      _state.value = _state.value.copy(
        isBusy = false,
        lastSyncAtMs = now,
        statusMessage = "Sincronizado! $pushed registro(s) enviado(s) ao PC e $pulled novo(s) importado(s).",
        isError = false
      )
    }.onFailure { err ->
      _state.value = _state.value.copy(
        isBusy = false,
        isAuthenticated = sessionToken != null,
        statusMessage = err.message ?: "Erro ao sincronizar com o servidor desktop.",
        isError = true
      )
    }
  }

  private data class HttpRes(val code: Int, val json: JSONObject?, val error: String?)

  private fun httpRequest(method: String, urlString: String, body: String?, bearer: String?): HttpRes {
    return try {
      val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
        requestMethod = method
        connectTimeout = 4_000
        readTimeout = 8_000
        setRequestProperty("Accept", "application/json")
        if (!bearer.isNullOrBlank()) {
          setRequestProperty("Authorization", "Bearer $bearer")
        }
        if (body != null) {
          doOutput = true
          setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
      }
      if (body != null) {
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
      }
      val code = conn.responseCode
      val stream = if (code in 200..299) conn.inputStream else conn.errorStream
      val text = stream?.use { s ->
        BufferedReader(InputStreamReader(s, Charsets.UTF_8)).readText()
      }.orEmpty()
      conn.disconnect()
      val json = runCatching { JSONObject(text) }.getOrNull()
      HttpRes(code, json, null)
    } catch (e: Exception) {
      HttpRes(-1, null, e.localizedMessage ?: "Falha de conexão na rede local.")
    }
  }

  companion object {
    private const val KEY_URL = "desktop_server_url"
    private const val KEY_LAST_SYNC = "desktop_last_sync_ms"
  }
}
