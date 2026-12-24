package com.example.data

import com.example.data.local.AppointmentEntity
import com.example.data.local.ApprovalRequestEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.FinancialTransactionEntity
import com.example.data.local.JsonCodec
import com.example.data.local.MechanicEntity
import com.example.data.local.PartEntity
import com.example.data.local.RescueOrderEntity
import com.example.data.local.ServiceOrderEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.ServiceOrderItemEntity
import com.example.data.local.StockMovementEntity
import com.example.data.local.TeamEntity
import com.example.data.local.UserEntity
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopDao
import com.example.data.local.WorkshopEntity
import com.example.data.local.WorkshopSettingsEntity
import com.example.data.model.ApprovalStatus
import com.example.data.model.ApprovalType
import com.example.data.model.OsItemType
import com.example.data.model.OsStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.RbacDefaults
import com.example.data.model.StockMoveType
import com.example.data.model.SubscriptionStatus
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.data.model.UserRole
import com.example.util.SecurityHelper
import com.example.util.ServerTimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.security.SecureRandom
import java.util.Locale

enum class RecoveryChannel(val label: String) {
  EMAIL("E-mail"),
  WHATSAPP("WhatsApp"),
  SMS("SMS")
}

data class RecoveryDispatchPayload(
  val username: String,
  val fullName: String,
  val channel: RecoveryChannel,
  val rawDestination: String,
  val maskedDestination: String,
  val codeForDispatch: String,
  val expiresAt: Long
)

private data class ActiveRecoveryToken(
  val userId: Long,
  val username: String,
  val codeSalt: String,
  val codeHash: String,
  val expiresAt: Long,
  val attemptsLeft: Int = 5
)

sealed class AuthResult {
  data class Success(val user: UserEntity) : AuthResult()
  data class Error(val message: String) : AuthResult()
}

class WorkshopRepository(private val dao: WorkshopDao) {
  private val secureRandom = SecureRandom()
  private var activeRecoveryToken: ActiveRecoveryToken? = null

  // Global platform streams (for Super Admin)
  val allWorkshops: Flow<List<WorkshopEntity>> = dao.observeWorkshops()
  val allUsers: Flow<List<UserEntity>> = dao.observeUsers()
  val allOrdersGlobal: Flow<List<ServiceOrderEntity>> = dao.observeAllServiceOrders()
  val allOrderItemsGlobal: Flow<List<ServiceOrderItemEntity>> = dao.observeAllServiceOrderItems()
  val allTransactionsGlobal: Flow<List<FinancialTransactionEntity>> = dao.observeAllTransactions()
  val allCustomersGlobal: Flow<List<CustomerEntity>> = dao.observeAllCustomers()
  val allVehiclesGlobal: Flow<List<VehicleEntity>> = dao.observeAllVehicles()
  val allPartsGlobal: Flow<List<PartEntity>> = dao.observeAllParts()
  val allStockMovementsGlobal: Flow<List<StockMovementEntity>> = dao.observeAllStockMovements()
  val allMechanicsGlobal: Flow<List<MechanicEntity>> = dao.observeAllMechanics()
  val allTeams: Flow<List<TeamEntity>> = dao.observeAllTeams()
  val allApprovalRequests: Flow<List<ApprovalRequestEntity>> = dao.observeAllApprovalRequests()
  val auditLogs: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()
  val globalSettings: Flow<WorkshopSettingsEntity> = dao.observeSettings().map { it ?: WorkshopSettingsEntity() }

  val allOrdersFullGlobal: Flow<List<ServiceOrderFull>> = combine(
    allOrdersGlobal,
    allCustomersGlobal,
    allVehiclesGlobal,
    allMechanicsGlobal,
    allOrderItemsGlobal
  ) { orders, customers, vehicles, mechanics, items ->
    val customerMap = customers.associateBy { it.id }
    val vehicleMap = vehicles.associateBy { it.id }
    val mechanicMap = mechanics.associateBy { it.id }
    val itemsByOrder = items.groupBy { it.orderId }
    orders.map { order ->
      ServiceOrderFull(
        order = order,
        customer = customerMap[order.customerId],
        vehicle = vehicleMap[order.vehicleId],
        mechanic = order.mechanicId?.let { mechanicMap[it] },
        items = itemsByOrder[order.id].orEmpty()
      )
    }
  }

  // Workshop-scoped reactive streams
  fun observeWorkshopById(workshopId: Long): Flow<WorkshopEntity?> = dao.observeWorkshopById(workshopId)
  fun observeCustomers(workshopId: Long): Flow<List<CustomerEntity>> = dao.observeCustomersByWorkshop(workshopId)
  fun observeVehicles(workshopId: Long): Flow<List<VehicleEntity>> = dao.observeVehiclesByWorkshop(workshopId)
  fun observeMechanics(workshopId: Long): Flow<List<MechanicEntity>> = dao.observeMechanicsByWorkshop(workshopId)
  fun observeParts(workshopId: Long): Flow<List<PartEntity>> = dao.observePartsByWorkshop(workshopId)
  fun observeStockMovements(workshopId: Long): Flow<List<StockMovementEntity>> = dao.observeStockMovementsByWorkshop(workshopId)
  fun observeTransactions(workshopId: Long): Flow<List<FinancialTransactionEntity>> = dao.observeTransactionsByWorkshop(workshopId)
  fun observeAppointments(workshopId: Long): Flow<List<AppointmentEntity>> = dao.observeAppointmentsByWorkshop(workshopId)
  fun observeRescueOrders(workshopId: Long): Flow<List<RescueOrderEntity>> = dao.observeRescueOrdersByWorkshop(workshopId)
  fun observeUsersForWorkshop(workshopId: Long): Flow<List<UserEntity>> = dao.observeUsersByWorkshop(workshopId)

  fun observeServiceOrdersFull(workshopId: Long): Flow<List<ServiceOrderFull>> = combine(
    dao.observeServiceOrdersByWorkshop(workshopId),
    dao.observeCustomersByWorkshop(workshopId),
    dao.observeVehiclesByWorkshop(workshopId),
    dao.observeMechanicsByWorkshop(workshopId),
    dao.observeServiceOrderItemsByWorkshop(workshopId)
  ) { orders, customers, vehicles, mechanics, items ->
    val customerMap = customers.associateBy { it.id }
    val vehicleMap = vehicles.associateBy { it.id }
    val mechanicMap = mechanics.associateBy { it.id }
    val itemsByOrder = items.groupBy { it.orderId }
    orders.map { order ->
      ServiceOrderFull(
        order = order,
        customer = customerMap[order.customerId],
        vehicle = vehicleMap[order.vehicleId],
        mechanic = order.mechanicId?.let { mechanicMap[it] },
        items = itemsByOrder[order.id].orEmpty()
      )
    }
  }

  suspend fun ensureSeeded() {
    val existingSettings = dao.getSettings()
    val hasWorkshops = dao.getWorkshopsSnapshot().isNotEmpty()
    val hasUsers = dao.getUsersSnapshot().isNotEmpty()
    if (existingSettings == null) {
      SeedData.populate(dao, resetSettings = true)
    } else if (!hasWorkshops || !hasUsers) {
      // Seamless upgrade from v1/v2 single-workshop installs
      val (_, w2Id) = SeedData.seedWorkshopsAndUsersIfEmpty(dao)
      if (dao.getCustomersByWorkshop(w2Id).isEmpty()) {
        SeedData.populateWorkshop2(dao, w2Id)
      }
      if (dao.getMechanicsSnapshot().isEmpty() && dao.getCustomersSnapshot().isNotEmpty()) {
        SeedData.seedDefaultMechanicsIfEmpty(dao)
      }
    }
    // Backfill 5-month financial history for initial installs without older records
    SeedData.seedMonthlyHistoryIfOnlyRecent(dao)
    // Seamless upgrade for workshops migrated from v3 without subscriptionDueDate
    val now = System.currentTimeMillis()
    val day = 86_400_000L
    val workshops = dao.getWorkshopsSnapshot()
    workshops.forEachIndexed { idx, ws ->
      var updated = ws
      if (ws.subscriptionDueDate <= 0L) {
        updated = updated.copy(
          monthlyFee = if (ws.monthlyFee <= 0.0) 80.0 else ws.monthlyFee,
          subscriptionDueDate = now + 30L * day,
          lastRenewedAt = now
        )
      }
      if (workshops.none { it.isHeadquarters } && idx == 0) {
        updated = updated.copy(isHeadquarters = true)
      }
      if (updated != ws) dao.updateWorkshop(updated)
    }
    ensureEnterpriseDefaults()
    enforceAllSubscriptions(forceNetwork = false)
  }

  // Authoritative Server-Time Anti-Tamper Enforcement
  suspend fun resolveAndPersistTrustedNow(forceNetwork: Boolean = false): Long {
    val current = dao.getSettings() ?: WorkshopSettingsEntity()
    val snap = ServerTimeProvider.resolveTrustedNow(
      persistedServerMs = current.lastKnownServerTimeMs,
      persistedElapsedMs = current.lastKnownElapsedRealtimeMs,
      forceNetwork = forceNetwork
    )
    if (snap.nowMs > current.lastKnownServerTimeMs || snap.elapsedRealtimeMs != current.lastKnownElapsedRealtimeMs) {
      dao.saveSettings(
        current.copy(
          id = 1,
          lastKnownServerTimeMs = maxOf(current.lastKnownServerTimeMs, snap.nowMs),
          lastKnownElapsedRealtimeMs = snap.elapsedRealtimeMs
        )
      )
    }
    return snap.nowMs
  }

  suspend fun enforceAllSubscriptions(forceNetwork: Boolean = false): Long {
    val trustedNow = resolveAndPersistTrustedNow(forceNetwork)
    val workshops = dao.getWorkshopsSnapshot()
    workshops.forEach { ws ->
      if ((ws.subscriptionStatus == SubscriptionStatus.TRIAL.name ||
          ws.subscriptionStatus == SubscriptionStatus.ATIVO.name) &&
        ws.subscriptionDueDate > 0L &&
        trustedNow > ws.subscriptionDueDate
      ) {
        val blocked = ws.copy(subscriptionStatus = SubscriptionStatus.BLOQUEADO.name)
        dao.updateWorkshop(blocked)
        logAudit(
          actor = null,
          workshopId = ws.id,
          action = "BLOQUEIO_AUTOMATICO",
          module = "ASSINATURAS",
          targetLabel = ws.tradeName,
          details = "Expirado em ${com.example.util.Formatters.dateTime(ws.subscriptionDueDate)} (status anterior: ${ws.subscriptionStatus}). Dados preservados."
        )
      }
    }
    return trustedNow
  }

  suspend fun enforceWorkshopSubscription(workshopId: Long, forceNetwork: Boolean = false): WorkshopEntity? {
    val trustedNow = resolveAndPersistTrustedNow(forceNetwork)
    val ws = dao.getWorkshopById(workshopId) ?: return null
    if ((ws.subscriptionStatus == SubscriptionStatus.TRIAL.name ||
        ws.subscriptionStatus == SubscriptionStatus.ATIVO.name) &&
      ws.subscriptionDueDate > 0L &&
      trustedNow > ws.subscriptionDueDate
    ) {
      val blocked = ws.copy(subscriptionStatus = SubscriptionStatus.BLOQUEADO.name)
      dao.updateWorkshop(blocked)
      logAudit(
        actor = null,
        workshopId = ws.id,
        action = "BLOQUEIO_AUTOMATICO",
        module = "ASSINATURAS",
        targetLabel = ws.tradeName,
        details = "Expirado em ${com.example.util.Formatters.dateTime(ws.subscriptionDueDate)} (status anterior: ${ws.subscriptionStatus}). Dados preservados."
      )
      return blocked
    }
    return ws
  }

  suspend fun registerTrialWorkshop(
    companyNameRaw: String,
    documentRaw: String,
    phoneRaw: String,
    emailRaw: String,
    password: String,
    confirmPassword: String,
    termsAccepted: Boolean
  ): Result<UserEntity> {
    val companyName = companyNameRaw.trim()
    val document = documentRaw.trim()
    val phone = phoneRaw.trim()
    val email = emailRaw.trim().lowercase()

    if (companyName.length < 3) {
      return Result.failure(IllegalArgumentException("Informe o nome da oficina/empresa (mín. 3 caracteres)."))
    }
    val docDigits = document.filter(Char::isDigit)
    if (docDigits.length != 11 && docDigits.length != 14) {
      return Result.failure(IllegalArgumentException("Informe um CPF (11 dígitos) ou CNPJ (14 dígitos) válido."))
    }
    if (phone.filter(Char::isDigit).length < 10) {
      return Result.failure(IllegalArgumentException("Informe um telefone/WhatsApp válido com DDD."))
    }
    if (email.isBlank() || !email.contains("@") || !email.contains(".")) {
      return Result.failure(IllegalArgumentException("Informe um e-mail válido (será seu login principal)."))
    }
    if (password.length < 6) {
      return Result.failure(IllegalArgumentException("A senha deve ter pelo menos 6 caracteres."))
    }
    if (password != confirmPassword) {
      return Result.failure(IllegalArgumentException("As senhas não coincidem."))
    }
    if (!termsAccepted) {
      return Result.failure(IllegalArgumentException("Aceite os Termos de Uso para iniciar o teste grátis."))
    }

    val existingUser = dao.getUsersSnapshot().firstOrNull {
      it.username.equals(email, ignoreCase = true) ||
        (it.email.isNotBlank() && it.email.equals(email, ignoreCase = true))
    }
    if (existingUser != null) {
      return Result.failure(IllegalArgumentException("Já existe uma conta cadastrada com este e-mail."))
    }

    val serverNow = resolveAndPersistTrustedNow(forceNetwork = true)
    val expiresAt = serverNow + 7L * 86_400_000L

    val workshopId = dao.insertWorkshop(
      WorkshopEntity(
        tradeName = companyName,
        legalName = companyName,
        cnpj = com.example.util.Formatters.formatDocument(document),
        phone = phone,
        email = email,
        plan = "Teste 7 Dias",
        active = true,
        monthlyFee = 80.0,
        subscriptionStatus = SubscriptionStatus.TRIAL.name,
        trialStartDate = serverNow,
        subscriptionDueDate = expiresAt,
        lastRenewedAt = serverNow,
        createdAt = serverNow,
        isHeadquarters = false,
        termsAcceptedAt = serverNow,
        everActivatedContract = false
      )
    )

    val salt = SecurityHelper.generateSalt()
    val hash = SecurityHelper.hashPassword(password, salt)
    val role = UserRole.GERENTE
    val userId = dao.insertUser(
      UserEntity(
        workshopId = workshopId,
        fullName = companyName,
        username = email,
        email = email,
        phone = phone,
        role = role.name,
        passwordSalt = salt,
        passwordHash = hash,
        active = true,
        createdAt = serverNow,
        cpf = if (docDigits.length == 11) com.example.util.Formatters.formatDocument(document) else "",
        employeeCode = "ADM-${workshopId.toString().padStart(3, '0')}",
        jobTitle = "Administrador da Oficina",
        mustChangePassword = false,
        sessionVersion = 1,
        maxDiscountPercent = 100.0,
        canViewFinancials = true,
        permissionsJson = RbacDefaults.encode(RbacDefaults.defaultMatrix(role)),
        lastLoginAt = serverNow
      )
    )

    val createdUser = dao.getUserById(userId)
      ?: return Result.failure(IllegalStateException("Não foi possível carregar a conta recém-criada."))
    saveLastLoggedUserId(createdUser.id, createdUser.sessionVersion)

    logAudit(
      actor = createdUser,
      workshopId = workshopId,
      action = "CADASTRO_TRIAL_7_DIAS",
      module = "ASSINATURAS",
      targetLabel = "$companyName ($email)",
      details = "Trial de 7 dias iniciado em ${com.example.util.Formatters.dateTime(serverNow)} • Expira em ${com.example.util.Formatters.dateTime(expiresAt)}."
    )
    return Result.success(createdUser)
  }

  private suspend fun ensureEnterpriseDefaults() {
    val workshops = dao.getWorkshopsSnapshot()
    val firstWsId = workshops.firstOrNull { it.isHeadquarters }?.id ?: workshops.firstOrNull()?.id ?: return
    val users = dao.getUsersSnapshot()

    // Non-destructively populate RBAC defaults on legacy users lacking permissionsJson
    users.forEach { u ->
      if (u.permissionsJson.isBlank()) {
        val role = UserRole.fromRaw(u.role)
        val matrix = RbacDefaults.defaultMatrix(role)
        dao.updateUser(
          u.copy(
            jobTitle = u.jobTitle.ifBlank { role.label },
            employeeCode = u.employeeCode.ifBlank { "MAT-${u.id.toString().padStart(3, '0')}" },
            maxDiscountPercent = if (u.maxDiscountPercent == 5.0) RbacDefaults.defaultDiscountLimit(role) else u.maxDiscountPercent,
            canViewFinancials = RbacDefaults.defaultCanViewFinancials(role),
            permissionsJson = RbacDefaults.encode(matrix)
          )
        )
      }
    }

    // Seed initial teams ONLY if table is completely empty (never overwrites production teams)
    if (dao.getTeamsSnapshot().isEmpty()) {
      val managerId = users.firstOrNull { it.workshopId == firstWsId && it.role == UserRole.GERENTE.name }?.id
      val mechId = users.firstOrNull { it.workshopId == firstWsId && it.role == UserRole.MECANICO.name }?.id
      val t1 = dao.insertTeam(
        TeamEntity(
          workshopId = firstWsId,
          name = "Mecânica Geral",
          sector = "Motor e Revisão",
          leaderUserId = mechId ?: managerId,
          baysLabel = "Box 1 e 2 • Elevadores A/B"
        )
      )
      dao.insertTeam(
        TeamEntity(
          workshopId = firstWsId,
          name = "Elétrica & Injeção",
          sector = "Diagnóstico Eletrônico",
          leaderUserId = managerId,
          baysLabel = "Box 3 • Scanner OBD"
        )
      )
      dao.insertTeam(
        TeamEntity(
          workshopId = firstWsId,
          name = "Suspensão & Freios",
          sector = "Alinhamento 3D",
          leaderUserId = mechId,
          baysLabel = "Box 4 e 5 • Rampa 3D"
        )
      )
      dao.insertTeam(
        TeamEntity(
          workshopId = firstWsId,
          name = "Revisão Rápida",
          sector = "Troca de Óleo / Filtros",
          leaderUserId = managerId,
          baysLabel = "Box 6 • Express"
        )
      )
      if (mechId != null) {
        dao.getUserById(mechId)?.let { dao.updateUser(it.copy(teamId = t1)) }
      }
    }

    // Seed initial audit entry ONLY if log is empty
    if (dao.getAuditLogsSnapshot().isEmpty()) {
      logAudit(
        actor = null,
        workshopId = null,
        action = "INICIALIZACAO",
        module = "SEGURANCA",
        targetLabel = "Painel Administrativo v6",
        details = "Migração segura concluída sem perda de dados em produção."
      )
    }
  }

  // Auth & Session
  suspend fun authenticate(usernameRaw: String, password: String): AuthResult {
    val username = usernameRaw.trim().lowercase()
    if (username.isEmpty() || password.isEmpty()) {
      return AuthResult.Error("Informe usuário e senha.")
    }
    val user = dao.getUserByUsername(username)
      ?: dao.getUsersSnapshot().firstOrNull { it.email.isNotBlank() && it.email.equals(username, ignoreCase = true) }
      ?: return AuthResult.Error("Usuário ou e-mail não encontrado.")
    if (!SecurityHelper.verifyPassword(password, user.passwordSalt, user.passwordHash)) {
      return AuthResult.Error("Senha incorreta.")
    }
    if (!user.active) {
      return AuthResult.Error("Conta bloqueada. Contate o administrador.")
    }
    if (user.role != UserRole.SUPER_ADMIN.name) {
      val wid = user.workshopId ?: return AuthResult.Error("Usuário sem oficina vinculada.")
      // Enforce real server-time expiration check on every login.
      // Blocked/canceled accounts are still signed in so the app immediately renders
      // the dedicated SubscriptionBlockedScreen with WhatsApp renewal and status recheck.
      val ws = enforceWorkshopSubscription(wid, forceNetwork = true)
        ?: return AuthResult.Error("Oficina vinculada não encontrada.")
      if (!ws.active && !ws.isBlockedOrCanceled()) {
        return AuthResult.Error("A oficina \"${ws.tradeName}\" está suspensa. Contate o administrador para reativação.")
      }
    }
    val updatedUser = user.copy(lastLoginAt = System.currentTimeMillis())
    dao.updateUser(updatedUser)
    saveLastLoggedUserId(updatedUser.id, updatedUser.sessionVersion)
    logAudit(
      actor = updatedUser,
      workshopId = updatedUser.workshopId,
      action = "LOGIN",
      module = "ACESSO",
      targetLabel = "@${updatedUser.username}",
      details = if (updatedUser.mustChangePassword) "Login com senha temporária (troca obrigatória)." else "Acesso autorizado."
    )
    return AuthResult.Success(updatedUser)
  }

  suspend fun getLastLoggedUser(): UserEntity? {
    val settings = dao.getSettings() ?: return null
    val id = settings.lastLoggedUserId ?: return null
    val user = dao.getUserById(id) ?: return null
    if (!user.active) return null
    // Enforce instant remote device disconnect / session revocation
    if (user.sessionVersion != settings.lastLoggedSessionVersion) {
      saveLastLoggedUserId(null, 1)
      return null
    }
    if (user.role != UserRole.SUPER_ADMIN.name) {
      val wid = user.workshopId ?: return null
      val ws = enforceWorkshopSubscription(wid, forceNetwork = false) ?: return null
      if (!ws.active && !ws.isBlockedOrCanceled()) return null
    }
    return user
  }

  suspend fun saveLastLoggedUserId(userId: Long?, sessionVersion: Int = 1) {
    val current = dao.getSettings() ?: WorkshopSettingsEntity()
    dao.saveSettings(
      current.copy(
        id = 1,
        lastLoggedUserId = userId,
        lastLoggedSessionVersion = sessionVersion
      )
    )
  }

  suspend fun changeOwnPassword(
    userId: Long,
    newPassword: String,
    confirmPassword: String
  ): Result<UserEntity> {
    if (newPassword.length < 6) {
      return Result.failure(IllegalArgumentException("A nova senha deve ter pelo menos 6 caracteres."))
    }
    if (newPassword != confirmPassword) {
      return Result.failure(IllegalArgumentException("A confirmação de senha não coincide."))
    }
    val current = dao.getUserById(userId)
      ?: return Result.failure(IllegalArgumentException("Usuário não encontrado."))
    if (SecurityHelper.verifyPassword(newPassword, current.passwordSalt, current.passwordHash)) {
      return Result.failure(IllegalArgumentException("Escolha uma senha diferente da senha temporária."))
    }
    val newSalt = SecurityHelper.generateSalt()
    val newHash = SecurityHelper.hashPassword(newPassword, newSalt)
    val nextSession = current.sessionVersion + 1
    val updated = current.copy(
      passwordSalt = newSalt,
      passwordHash = newHash,
      mustChangePassword = false,
      sessionVersion = nextSession
    )
    dao.updateUser(updated)
    saveLastLoggedUserId(updated.id, nextSession)
    logAudit(
      actor = updated,
      workshopId = updated.workshopId,
      action = "TROCA_SENHA",
      module = "SEGURANCA",
      targetLabel = "@${updated.username}",
      details = "Usuário realizou a troca obrigatória da senha no primeiro acesso."
    )
    return Result.success(updated)
  }

  // Password Recovery (6-digit SecureRandom code, salted SHA-256 hash, 10 min TTL, max 5 attempts)
  suspend fun createRecoveryChallenge(
    identifierRaw: String,
    channel: RecoveryChannel
  ): Result<RecoveryDispatchPayload> {
    val cleanId = identifierRaw.trim().lowercase()
    if (cleanId.isEmpty()) {
      return Result.failure(IllegalArgumentException("Informe seu login, e-mail ou telefone cadastrado."))
    }
    val digitsOnly = cleanId.filter { it.isDigit() }
    val allUsers = dao.getUsersSnapshot()
    val user = allUsers.firstOrNull { u ->
      u.username.lowercase() == cleanId ||
        (u.email.isNotBlank() && u.email.lowercase() == cleanId) ||
        (digitsOnly.length >= 8 && u.phone.filter { it.isDigit() }.endsWith(digitsOnly.takeLast(8)))
    } ?: return Result.failure(
      IllegalArgumentException("Nenhuma conta encontrada com esse dado. Solicite acesso ao Administrador.")
    )

    if (!user.active) {
      return Result.failure(IllegalArgumentException("Esta conta está bloqueada. Procure o Administrador."))
    }

    val destination = when (channel) {
      RecoveryChannel.EMAIL -> user.email.trim()
      RecoveryChannel.WHATSAPP, RecoveryChannel.SMS -> user.phone.filter { it.isDigit() }
    }
    if (channel == RecoveryChannel.EMAIL && (destination.isBlank() || !destination.contains("@"))) {
      return Result.failure(
        IllegalArgumentException("Esta conta não possui e-mail cadastrado. Tente telefone/WhatsApp ou procure o Administrador.")
      )
    }
    if (channel != RecoveryChannel.EMAIL && destination.length < 10) {
      return Result.failure(
        IllegalArgumentException("Esta conta não possui telefone válido cadastrado. Tente e-mail ou procure o Administrador.")
      )
    }

    val code = (100000 + secureRandom.nextInt(900000)).toString()
    val salt = SecurityHelper.generateSalt()
    val hash = SecurityHelper.hashPassword(code, salt)
    val expiresAt = System.currentTimeMillis() + 10 * 60_000L

    activeRecoveryToken = ActiveRecoveryToken(
      userId = user.id,
      username = user.username,
      codeSalt = salt,
      codeHash = hash,
      expiresAt = expiresAt,
      attemptsLeft = 5
    )

    val masked = when (channel) {
      RecoveryChannel.EMAIL -> maskEmail(destination)
      RecoveryChannel.WHATSAPP, RecoveryChannel.SMS -> maskPhone(destination)
    }

    return Result.success(
      RecoveryDispatchPayload(
        username = user.username,
        fullName = user.fullName,
        channel = channel,
        rawDestination = destination,
        maskedDestination = masked,
        codeForDispatch = code,
        expiresAt = expiresAt
      )
    )
  }

  suspend fun verifyCodeAndResetPassword(
    codeRaw: String,
    newPassword: String,
    confirmPassword: String
  ): Result<String> {
    val token = activeRecoveryToken
      ?: return Result.failure(IllegalArgumentException("Solicite um novo código de verificação."))
    if (System.currentTimeMillis() > token.expiresAt) {
      activeRecoveryToken = null
      return Result.failure(IllegalArgumentException("Código expirado. Solicite um novo código."))
    }
    if (token.attemptsLeft <= 0) {
      activeRecoveryToken = null
      return Result.failure(IllegalArgumentException("Limite de tentativas excedido. Solicite um novo código."))
    }
    val code = codeRaw.trim().filter { it.isDigit() }
    if (code.length != 6) {
      return Result.failure(IllegalArgumentException("Digite o código de 6 dígitos enviado."))
    }
    if (!SecurityHelper.verifyPassword(code, token.codeSalt, token.codeHash)) {
      val remaining = token.attemptsLeft - 1
      activeRecoveryToken = if (remaining <= 0) null else token.copy(attemptsLeft = remaining)
      return Result.failure(
        IllegalArgumentException(
          if (remaining > 0) "Código incorreto. Tentativas restantes: $remaining."
          else "Código bloqueado por tentativas inválidas. Solicite um novo código."
        )
      )
    }
    if (newPassword.length < 4) {
      return Result.failure(IllegalArgumentException("A nova senha deve ter ao menos 4 caracteres."))
    }
    if (newPassword != confirmPassword) {
      return Result.failure(IllegalArgumentException("As senhas não coincidem."))
    }
    val user = dao.getUserById(token.userId)
      ?: return Result.failure(IllegalArgumentException("Usuário não encontrado."))
    val newSalt = SecurityHelper.generateSalt()
    val newHash = SecurityHelper.hashPassword(newPassword, newSalt)
    dao.updateUser(
      user.copy(
        passwordSalt = newSalt,
        passwordHash = newHash,
        mustChangePassword = false,
        sessionVersion = user.sessionVersion + 1
      )
    )
    activeRecoveryToken = null
    return Result.success(user.username)
  }

  fun clearRecoveryChallenge() {
    activeRecoveryToken = null
  }

  private fun maskEmail(email: String): String {
    val parts = email.split("@")
    if (parts.size != 2) return "***"
    val local = parts[0]
    val shown = local.take(2)
    return "$shown***@${parts[1]}"
  }

  private fun maskPhone(digits: String): String {
    if (digits.length < 4) return "****"
    val ddd = if (digits.length >= 10) "(${digits.take(2)}) " else ""
    return "${ddd}*****-${digits.takeLast(4)}"
  }

  // Workshops (Admin)
  suspend fun saveWorkshop(workshop: WorkshopEntity): Long =
    if (workshop.id == 0L) dao.insertWorkshop(workshop) else {
      dao.updateWorkshop(workshop)
      workshop.id
    }

  suspend fun renewWorkshopSubscription(workshop: WorkshopEntity, daysToAdd: Int = 30): WorkshopEntity {
    val now = resolveAndPersistTrustedNow(forceNetwork = false)
    val baseDate = maxOf(now, workshop.subscriptionDueDate)
    val updated = workshop.copy(
      active = true,
      subscriptionStatus = SubscriptionStatus.ATIVO.name,
      everActivatedContract = true,
      monthlyFee = if (workshop.monthlyFee <= 0.0) 80.0 else workshop.monthlyFee,
      subscriptionDueDate = baseDate + daysToAdd.toLong() * 86_400_000L,
      lastRenewedAt = now
    )
    dao.updateWorkshop(updated)
    return updated
  }

  suspend fun activateContract(
    workshop: WorkshopEntity,
    newDueDateMs: Long,
    label: String,
    actor: UserEntity?
  ): WorkshopEntity {
    val now = resolveAndPersistTrustedNow(forceNetwork = false)
    val updated = workshop.copy(
      active = true,
      subscriptionStatus = SubscriptionStatus.ATIVO.name,
      everActivatedContract = true,
      plan = if (workshop.plan == "Teste 7 Dias") "Profissional" else workshop.plan,
      subscriptionDueDate = newDueDateMs,
      lastRenewedAt = now
    )
    dao.updateWorkshop(updated)
    logAudit(
      actor = actor,
      workshopId = workshop.id,
      action = "ATIVAR_CONTRATO",
      module = "ASSINATURAS",
      targetLabel = workshop.tradeName,
      details = "$label • Status: ATIVO • Novo vencimento: ${com.example.util.Formatters.dateTime(newDueDateMs)}."
    )
    return updated
  }

  suspend fun extendTrial(
    workshop: WorkshopEntity,
    extraDays: Int,
    actor: UserEntity?
  ): WorkshopEntity {
    val now = resolveAndPersistTrustedNow(forceNetwork = false)
    val base = maxOf(now, workshop.subscriptionDueDate)
    val newDue = base + extraDays.toLong() * 86_400_000L
    val updated = workshop.copy(
      active = true,
      subscriptionStatus = SubscriptionStatus.TRIAL.name,
      trialStartDate = if (workshop.trialStartDate > 0L) workshop.trialStartDate else now,
      subscriptionDueDate = newDue,
      lastRenewedAt = now
    )
    dao.updateWorkshop(updated)
    logAudit(
      actor = actor,
      workshopId = workshop.id,
      action = "PRORROGAR_TESTE",
      module = "ASSINATURAS",
      targetLabel = workshop.tradeName,
      details = "Teste prorrogado em +$extraDays dia(s). Novo prazo: ${com.example.util.Formatters.dateTime(newDue)}."
    )
    return updated
  }

  suspend fun blockWorkshopNow(workshop: WorkshopEntity, actor: UserEntity?): WorkshopEntity {
    val updated = workshop.copy(
      active = false,
      subscriptionStatus = SubscriptionStatus.BLOQUEADO.name
    )
    dao.updateWorkshop(updated)
    // Invalidate all active sessions for this workshop immediately
    dao.getUsersByWorkshopSnapshot(workshop.id).forEach { u ->
      dao.updateUser(u.copy(sessionVersion = u.sessionVersion + 1))
    }
    logAudit(
      actor = actor,
      workshopId = workshop.id,
      action = "BLOQUEIO_MANUAL_ASSINATURA",
      module = "ASSINATURAS",
      targetLabel = workshop.tradeName,
      details = "Acesso bloqueado manualmente e sessões ativas encerradas. Dados preservados."
    )
    return updated
  }

  suspend fun unblockWorkshop(workshop: WorkshopEntity, actor: UserEntity?): WorkshopEntity {
    val now = resolveAndPersistTrustedNow(forceNetwork = false)
    val targetStatus = if (workshop.everActivatedContract) {
      SubscriptionStatus.ATIVO.name
    } else {
      SubscriptionStatus.TRIAL.name
    }
    val safeDue = if (workshop.subscriptionDueDate <= now) {
      now + 7L * 86_400_000L
    } else workshop.subscriptionDueDate
    val updated = workshop.copy(
      active = true,
      subscriptionStatus = targetStatus,
      subscriptionDueDate = safeDue,
      lastRenewedAt = now
    )
    dao.updateWorkshop(updated)
    logAudit(
      actor = actor,
      workshopId = workshop.id,
      action = "DESBLOQUEAR_ASSINATURA",
      module = "ASSINATURAS",
      targetLabel = workshop.tradeName,
      details = "Acesso reativado ($targetStatus) • Vencimento: ${com.example.util.Formatters.dateTime(safeDue)}. Todos os dados intactos."
    )
    return updated
  }

  suspend fun savePlatformAdminWhatsapp(rawPhone: String, actor: UserEntity?) {
    val clean = rawPhone.filter(Char::isDigit).ifBlank { "5511987654321" }
    val current = dao.getSettings() ?: WorkshopSettingsEntity()
    dao.saveSettings(current.copy(id = 1, platformAdminWhatsapp = clean))
    logAudit(
      actor = actor,
      workshopId = null,
      action = "CONFIG_WHATSAPP_PLATAFORMA",
      module = "ASSINATURAS",
      targetLabel = clean,
      details = "WhatsApp de renovação da plataforma atualizado."
    )
  }

  suspend fun deleteWorkshop(workshop: WorkshopEntity) {
    clearAllDataForWorkshop(workshop.id)
    dao.deleteUsersByWorkshop(workshop.id)
    dao.deleteWorkshop(workshop)
  }

  // Users / Employees (Admin & Workshop Manager with RBAC & Onboarding)
  suspend fun saveUser(
    existingId: Long,
    workshopId: Long?,
    fullName: String,
    usernameRaw: String,
    email: String,
    phone: String,
    role: UserRole,
    active: Boolean,
    newPassword: String,
    cpf: String = "",
    employeeCode: String = "",
    jobTitle: String = "",
    teamId: Long? = null,
    mustChangePassword: Boolean = false,
    maxDiscountPercent: Double = RbacDefaults.defaultDiscountLimit(role),
    canViewFinancials: Boolean = RbacDefaults.defaultCanViewFinancials(role),
    permissionsJson: String = "",
    actor: UserEntity? = null
  ): Result<Long> {
    val username = usernameRaw.trim().lowercase().replace(" ", "")
    if (fullName.isBlank()) return Result.failure(IllegalArgumentException("Informe o nome completo."))
    if (username.length < 3) return Result.failure(IllegalArgumentException("O login deve ter ao menos 3 caracteres."))
    if (role != UserRole.SUPER_ADMIN && workshopId == null) {
      return Result.failure(IllegalArgumentException("Selecione uma unidade/filial para este funcionário."))
    }

    val conflict = dao.getUserByUsername(username)
    if (conflict != null && conflict.id != existingId) {
      return Result.failure(IllegalArgumentException("Já existe um usuário com o login \"$username\"."))
    }

    val targetWorkshopId = if (role == UserRole.SUPER_ADMIN) null else workshopId
    val resolvedPerms = permissionsJson.ifBlank { RbacDefaults.encode(RbacDefaults.defaultMatrix(role)) }
    val resolvedTitle = jobTitle.trim().ifBlank { role.label }
    val clampedDiscount = maxDiscountPercent.coerceIn(0.0, 100.0)

    return if (existingId == 0L) {
      if (newPassword.length < 4) {
        return Result.failure(IllegalArgumentException("A senha deve ter ao menos 4 caracteres."))
      }
      val salt = SecurityHelper.generateSalt()
      val hash = SecurityHelper.hashPassword(newPassword, salt)
      val id = dao.insertUser(
        UserEntity(
          workshopId = targetWorkshopId,
          fullName = fullName.trim(),
          username = username,
          email = email.trim(),
          phone = phone.trim(),
          role = role.name,
          passwordSalt = salt,
          passwordHash = hash,
          active = active,
          cpf = cpf.trim(),
          employeeCode = employeeCode.trim().ifBlank { "MAT-${(100..999).random()}" },
          jobTitle = resolvedTitle,
          teamId = teamId,
          mustChangePassword = mustChangePassword,
          sessionVersion = 1,
          maxDiscountPercent = clampedDiscount,
          canViewFinancials = canViewFinancials,
          permissionsJson = resolvedPerms
        )
      )
      logAudit(
        actor = actor,
        workshopId = targetWorkshopId,
        action = "CADASTRO_USUARIO",
        module = "USUARIOS",
        targetLabel = "${fullName.trim()} (@$username)",
        details = "Cargo: $resolvedTitle • Perfil: ${role.label} • Alçada desc.: ${clampedDiscount.toInt()}% • Troca 1º acesso: ${if (mustChangePassword) "Sim" else "Não"}"
      )
      Result.success(id)
    } else {
      val current = dao.getUserById(existingId)
        ?: return Result.failure(IllegalArgumentException("Usuário não encontrado."))
      val passwordChanged = newPassword.isNotBlank()
      val (salt, hash) = if (passwordChanged) {
        if (newPassword.length < 4) {
          return Result.failure(IllegalArgumentException("A nova senha deve ter ao menos 4 caracteres."))
        }
        val s = SecurityHelper.generateSalt()
        s to SecurityHelper.hashPassword(newPassword, s)
      } else {
        current.passwordSalt to current.passwordHash
      }
      val updated = current.copy(
        workshopId = targetWorkshopId,
        fullName = fullName.trim(),
        username = username,
        email = email.trim(),
        phone = phone.trim(),
        role = role.name,
        passwordSalt = salt,
        passwordHash = hash,
        active = active,
        cpf = cpf.trim(),
        employeeCode = employeeCode.trim().ifBlank { current.employeeCode },
        jobTitle = resolvedTitle,
        teamId = teamId,
        mustChangePassword = if (passwordChanged) mustChangePassword else current.mustChangePassword || mustChangePassword,
        sessionVersion = if (passwordChanged) current.sessionVersion + 1 else current.sessionVersion,
        maxDiscountPercent = clampedDiscount,
        canViewFinancials = canViewFinancials,
        permissionsJson = resolvedPerms
      )
      dao.updateUser(updated)
      logAudit(
        actor = actor,
        workshopId = targetWorkshopId,
        action = if (current.active != active) (if (active) "REATIVAR_USUARIO" else "BLOQUEAR_USUARIO") else "EDICAO_USUARIO",
        module = "USUARIOS",
        targetLabel = "${updated.fullName} (@${updated.username})",
        details = "Perfil: ${role.label} • Ativo: ${if (active) "Sim" else "Não"} • Alçada: ${clampedDiscount.toInt()}%${if (passwordChanged) " • Senha redefinida" else ""}"
      )
      Result.success(existingId)
    }
  }

  suspend fun disconnectUserDevices(user: UserEntity, actor: UserEntity?): UserEntity {
    val updated = user.copy(sessionVersion = user.sessionVersion + 1)
    dao.updateUser(updated)
    logAudit(
      actor = actor,
      workshopId = user.workshopId,
      action = "DESCONECTAR_DISPOSITIVOS",
      module = "SEGURANCA",
      targetLabel = "${user.fullName} (@${user.username})",
      details = "Sessões antigas invalidadas (nova versão de sessão: v${updated.sessionVersion})."
    )
    return updated
  }

  suspend fun resetUserToTempPassword(user: UserEntity, actor: UserEntity?): Pair<UserEntity, String> {
    val tempPassword = SecurityHelper.generateTempPassword(8)
    val newSalt = SecurityHelper.generateSalt()
    val newHash = SecurityHelper.hashPassword(tempPassword, newSalt)
    val updated = user.copy(
      passwordSalt = newSalt,
      passwordHash = newHash,
      mustChangePassword = true,
      sessionVersion = user.sessionVersion + 1
    )
    dao.updateUser(updated)
    logAudit(
      actor = actor,
      workshopId = user.workshopId,
      action = "RESET_SENHA_TEMP",
      module = "SEGURANCA",
      targetLabel = "${user.fullName} (@${user.username})",
      details = "Senha temporária gerada com troca obrigatória no próximo acesso."
    )
    return updated to tempPassword
  }

  suspend fun deleteUser(user: UserEntity, actor: UserEntity? = null) {
    dao.deleteUser(user)
    logAudit(
      actor = actor,
      workshopId = user.workshopId,
      action = "EXCLUIR_USUARIO",
      module = "USUARIOS",
      targetLabel = "${user.fullName} (@${user.username})",
      details = "Acesso removido permanentemente pelo administrador."
    )
  }

  // Teams / Sectors
  suspend fun saveTeam(team: TeamEntity, actor: UserEntity?): Long {
    val id = if (team.id == 0L) dao.insertTeam(team) else {
      dao.updateTeam(team)
      team.id
    }
    logAudit(
      actor = actor,
      workshopId = team.workshopId,
      action = if (team.id == 0L) "CRIAR_EQUIPE" else "EDITAR_EQUIPE",
      module = "EQUIPES",
      targetLabel = team.name,
      details = "Setor: ${team.sector} • Boxes: ${team.baysLabel.ifBlank { "-" }}"
    )
    return id
  }

  suspend fun assignUserToTeam(user: UserEntity, teamId: Long?, actor: UserEntity?) {
    dao.updateUser(user.copy(teamId = teamId))
    logAudit(
      actor = actor,
      workshopId = user.workshopId,
      action = "VINCULAR_EQUIPE",
      module = "EQUIPES",
      targetLabel = user.fullName,
      details = if (teamId == null) "Removido da equipe." else "Vinculado à equipe #$teamId."
    )
  }

  suspend fun deleteTeam(team: TeamEntity, actor: UserEntity?) {
    dao.getUsersSnapshot()
      .filter { it.teamId == team.id }
      .forEach { dao.updateUser(it.copy(teamId = null)) }
    dao.deleteTeam(team)
    logAudit(
      actor = actor,
      workshopId = team.workshopId,
      action = "EXCLUIR_EQUIPE",
      module = "EQUIPES",
      targetLabel = team.name,
      details = "Equipe removida e membros desvinculados."
    )
  }

  // Approval Requests
  suspend fun createApprovalRequest(req: ApprovalRequestEntity): Long =
    dao.insertApprovalRequest(req)

  suspend fun reviewApprovalRequest(
    request: ApprovalRequestEntity,
    approved: Boolean,
    note: String,
    actor: UserEntity
  ) {
    val newStatus = if (approved) ApprovalStatus.APROVADA.name else ApprovalStatus.REJEITADA.name
    dao.updateApprovalRequest(
      request.copy(
        status = newStatus,
        reviewedByUserId = actor.id,
        reviewedByName = actor.fullName,
        reviewNote = note.trim(),
        reviewedAt = System.currentTimeMillis()
      )
    )
    logAudit(
      actor = actor,
      workshopId = request.workshopId,
      action = if (approved) "APROVAR_SOLICITACAO" else "REJEITAR_SOLICITACAO",
      module = "APROVACOES",
      targetLabel = request.title,
      details = "Tipo: ${request.type} • Valor: R$ ${String.format(Locale.forLanguageTag("pt-BR"), "%.2f", request.requestedValue)} • Obs.: ${note.ifBlank { "-" }}"
    )
  }

  // Immutable Audit Logging
  suspend fun logAudit(
    actor: UserEntity?,
    workshopId: Long?,
    action: String,
    module: String,
    targetLabel: String,
    details: String
  ) {
    runCatching {
      dao.insertAuditLog(
        AuditLogEntity(
          workshopId = workshopId,
          actorUserId = actor?.id,
          actorName = actor?.fullName ?: "Sistema",
          actorRole = actor?.role ?: "SISTEMA",
          action = action,
          module = module,
          targetLabel = targetLabel.take(120),
          details = details.take(400),
          deviceInfo = SecurityHelper.deviceDisplayName(),
          timestamp = System.currentTimeMillis()
        )
      )
    }
  }

  // Workshop Data Reset/Clear (strictly scoped to one workshop)
  suspend fun resetWorkshopWithSeedData(workshopId: Long) {
    clearAllDataForWorkshop(workshopId)
    SeedData.populateSingleWorkshopDemo(dao, workshopId)
  }

  suspend fun clearAllDataForWorkshop(workshopId: Long) {
    dao.clearServiceOrderItemsByWorkshop(workshopId)
    dao.clearServiceOrdersByWorkshop(workshopId)
    dao.clearRescueOrdersByWorkshop(workshopId)
    dao.clearStockMovementsByWorkshop(workshopId)
    dao.clearTransactionsByWorkshop(workshopId)
    dao.clearAppointmentsByWorkshop(workshopId)
    dao.clearVehiclesByWorkshop(workshopId)
    dao.clearCustomersByWorkshop(workshopId)
    dao.clearMechanicsByWorkshop(workshopId)
    dao.clearPartsByWorkshop(workshopId)
  }

  // Mechanics
  suspend fun saveMechanic(workshopId: Long, mechanic: MechanicEntity): Long {
    val scoped = mechanic.copy(workshopId = workshopId)
    return if (scoped.id == 0L) dao.insertMechanic(scoped) else {
      dao.updateMechanic(scoped)
      scoped.id
    }
  }

  suspend fun deleteMechanic(workshopId: Long, mechanic: MechanicEntity) {
    dao.getServiceOrdersByWorkshop(workshopId)
      .filter { it.mechanicId == mechanic.id }
      .forEach { dao.updateServiceOrder(it.copy(mechanicId = null)) }
    dao.deleteMechanic(mechanic)
  }

  // Customers & Vehicles
  suspend fun saveCustomer(workshopId: Long, customer: CustomerEntity): Long {
    val scoped = customer.copy(workshopId = workshopId)
    return if (scoped.id == 0L) dao.insertCustomer(scoped) else {
      dao.updateCustomer(scoped)
      scoped.id
    }
  }

  suspend fun deleteCustomer(customer: CustomerEntity) {
    dao.deleteVehiclesForCustomer(customer.id)
    dao.deleteCustomer(customer)
  }

  suspend fun saveVehicle(workshopId: Long, vehicle: VehicleEntity): Long {
    val scoped = vehicle.copy(workshopId = workshopId)
    return if (scoped.id == 0L) dao.insertVehicle(scoped) else {
      dao.updateVehicle(scoped)
      scoped.id
    }
  }

  suspend fun deleteVehicle(vehicle: VehicleEntity) = dao.deleteVehicle(vehicle)

  // Parts & Stock
  suspend fun savePart(workshopId: Long, part: PartEntity): Long {
    val scoped = part.copy(workshopId = workshopId, updatedAt = System.currentTimeMillis())
    return if (scoped.id == 0L) {
      val id = dao.insertPart(scoped)
      if (scoped.currentStock > 0) {
        dao.insertStockMovement(
          StockMovementEntity(
            workshopId = workshopId,
            partId = id,
            moveType = StockMoveType.ENTRADA.name,
            quantity = scoped.currentStock,
            note = "Saldo inicial do cadastro"
          )
        )
      }
      id
    } else {
      dao.updatePart(scoped)
      scoped.id
    }
  }

  suspend fun deletePart(part: PartEntity) = dao.deletePart(part)

  suspend fun recordStockMovement(
    workshopId: Long,
    partId: Long,
    type: StockMoveType,
    quantity: Double,
    note: String,
    serviceOrderId: Long? = null,
    performedByName: String = ""
  ) {
    val part = dao.getPartById(partId) ?: return
    if (part.workshopId != workshopId) return
    val newQty = when (type) {
      StockMoveType.ENTRADA -> part.currentStock + quantity
      StockMoveType.SAIDA_OS, StockMoveType.SAIDA_MANUAL -> (part.currentStock - quantity).coerceAtLeast(0.0)
      StockMoveType.AJUSTE -> quantity.coerceAtLeast(0.0)
    }
    dao.updatePart(part.copy(currentStock = newQty, updatedAt = System.currentTimeMillis()))
    dao.insertStockMovement(
      StockMovementEntity(
        workshopId = workshopId,
        partId = partId,
        moveType = type.name,
        quantity = quantity,
        note = note,
        serviceOrderId = serviceOrderId,
        performedByName = performedByName
      )
    )
  }

  // Service Orders
  suspend fun nextOrderNumber(workshopId: Long): Int = (dao.getMaxOrderNumber(workshopId) ?: (workshopId.toInt() * 1000)) + 1

  suspend fun saveServiceOrder(
    workshopId: Long,
    order: ServiceOrderEntity,
    items: List<ServiceOrderItemEntity>,
    autoDeductStock: Boolean = true,
    launchRevenueWhenDelivered: Boolean = false
  ): Long {
    val now = System.currentTimeMillis()
    val statusEnum = runCatching { OsStatus.valueOf(order.status) }.getOrDefault(OsStatus.ORCAMENTO)
    val shouldDeduct = autoDeductStock && !order.stockDeducted &&
      (statusEnum == OsStatus.EM_EXECUCAO || statusEnum == OsStatus.PRONTO_ENTREGUE)

    val savedNum = if (order.orderNumber <= 0) nextOrderNumber(workshopId) else order.orderNumber
    val savedId = if (order.id == 0L) {
      dao.insertServiceOrder(
        order.copy(
          workshopId = workshopId,
          orderNumber = savedNum,
          stockDeducted = shouldDeduct,
          createdAt = now,
          updatedAt = now
        )
      )
    } else {
      dao.updateServiceOrder(
        order.copy(
          workshopId = workshopId,
          orderNumber = savedNum,
          stockDeducted = order.stockDeducted || shouldDeduct,
          updatedAt = now
        )
      )
      order.id
    }

    dao.deleteItemsForOrder(savedId)
    val normalizedItems = items.map { it.copy(id = 0, workshopId = workshopId, orderId = savedId) }
    dao.insertServiceOrderItems(normalizedItems)

    val vehicle = dao.getVehiclesByWorkshop(workshopId).firstOrNull { it.id == order.vehicleId }
    if (vehicle != null && order.entryKm > vehicle.currentKm) {
      dao.updateVehicle(vehicle.copy(currentKm = order.entryKm))
    }

    if (shouldDeduct) {
      normalizedItems.filter {
        it.itemType == OsItemType.PECA.name && !it.suppliedByCustomer && it.partId != null
      }.forEach { item ->
        val partId = item.partId ?: return@forEach
        recordStockMovement(
          workshopId = workshopId,
          partId = partId,
          type = StockMoveType.SAIDA_OS,
          quantity = item.quantity,
          note = "Baixa automática - OS #$savedNum",
          serviceOrderId = savedId
        )
      }
    }

    if (launchRevenueWhenDelivered && statusEnum == OsStatus.PRONTO_ENTREGUE) {
      val total = (normalizedItems.sumOf { it.subtotal } - order.generalDiscount).coerceAtLeast(0.0)
      if (total > 0) {
        val existingTx = dao.getTransactionsByWorkshop(workshopId)
          .firstOrNull { it.serviceOrderId == savedId && it.type == TransactionType.RECEITA.name }
        if (existingTx == null) {
          val customerName = dao.getCustomersByWorkshop(workshopId)
            .firstOrNull { it.id == order.customerId }?.name ?: "Cliente"
          dao.insertTransaction(
            FinancialTransactionEntity(
              workshopId = workshopId,
              type = TransactionType.RECEITA.name,
              category = "Ordem de Serviço",
              description = "OS #$savedNum - $customerName",
              amount = total,
              paymentMethod = PaymentMethod.PIX.name,
              status = TransactionStatus.PAGO.name,
              serviceOrderId = savedId,
              dueDate = now,
              paidDate = now
            )
          )
        }
      }
    }

    return savedId
  }

  suspend fun quickUpdateOrderStatus(workshopId: Long, order: ServiceOrderEntity, newStatus: OsStatus) {
    val items = dao.getItemsForOrder(order.id)
    saveServiceOrder(
      workshopId = workshopId,
      order = order.copy(status = newStatus.name),
      items = items,
      autoDeductStock = true,
      launchRevenueWhenDelivered = newStatus == OsStatus.PRONTO_ENTREGUE
    )
  }

  suspend fun updateOrderPhotos(orderId: Long, photoUris: List<String>) {
    dao.updateServiceOrderPhotos(
      orderId = orderId,
      photoUrisJson = JsonCodec.encodeStringList(photoUris),
      updatedAt = System.currentTimeMillis()
    )
  }

  suspend fun deleteServiceOrder(order: ServiceOrderEntity) {
    dao.deleteItemsForOrder(order.id)
    dao.deleteServiceOrder(order)
  }

  // Transactions
  suspend fun saveTransaction(workshopId: Long, tx: FinancialTransactionEntity): Long {
    val scoped = tx.copy(workshopId = workshopId)
    return if (scoped.id == 0L) dao.insertTransaction(scoped) else {
      dao.updateTransaction(scoped)
      scoped.id
    }
  }

  suspend fun deleteTransaction(tx: FinancialTransactionEntity) = dao.deleteTransaction(tx)

  // Additive sync imports (INSERT OR IGNORE: never overwrites or deletes local records)
  suspend fun importWorkshopFromSync(workshop: WorkshopEntity): Boolean =
    dao.insertWorkshopIgnore(workshop) != -1L

  suspend fun importCustomerFromSync(customer: CustomerEntity): Boolean =
    dao.insertCustomerIgnore(customer) != -1L

  suspend fun importVehicleFromSync(vehicle: VehicleEntity): Boolean =
    dao.insertVehicleIgnore(vehicle) != -1L

  suspend fun importPartFromSync(part: PartEntity): Boolean =
    dao.insertPartIgnore(part) != -1L

  suspend fun importServiceOrderFromSync(order: ServiceOrderEntity): Boolean =
    dao.insertServiceOrderIgnore(order) != -1L

  suspend fun importTransactionFromSync(tx: FinancialTransactionEntity): Boolean =
    dao.insertTransactionIgnore(tx) != -1L

  // Appointments
  suspend fun saveAppointment(workshopId: Long, appointment: AppointmentEntity): Long {
    val scoped = appointment.copy(workshopId = workshopId)
    return if (scoped.id == 0L) dao.insertAppointment(scoped) else {
      dao.updateAppointment(scoped)
      scoped.id
    }
  }

  suspend fun deleteAppointment(appointment: AppointmentEntity) = dao.deleteAppointment(appointment)

  // Rescue Orders (OS de Socorro)
  suspend fun nextRescueNumber(workshopId: Long): Int =
    (dao.getMaxRescueNumber(workshopId) ?: 100) + 1

  suspend fun saveRescueOrder(workshopId: Long, order: RescueOrderEntity): RescueOrderEntity {
    val now = System.currentTimeMillis()
    val number = if (order.rescueNumber <= 0) nextRescueNumber(workshopId) else order.rescueNumber
    return if (order.id == 0L) {
      val toInsert = order.copy(
        workshopId = workshopId,
        rescueNumber = number,
        createdAt = now,
        updatedAt = now
      )
      val id = dao.insertRescueOrder(toInsert)
      toInsert.copy(id = id)
    } else {
      val toUpdate = order.copy(
        workshopId = workshopId,
        rescueNumber = number,
        updatedAt = now
      )
      dao.updateRescueOrder(toUpdate)
      toUpdate
    }
  }

  suspend fun deleteRescueOrder(order: RescueOrderEntity) = dao.deleteRescueOrder(order)

  // Global Theme Preference
  suspend fun saveThemeMode(themeMode: String) {
    val current = dao.getSettings() ?: WorkshopSettingsEntity()
    dao.saveSettings(current.copy(id = 1, themeMode = themeMode))
  }

  suspend fun saveWorkshopSettings(workshopId: Long, projection: WorkshopSettingsEntity) {
    val existing = dao.getWorkshopById(workshopId)
    if (existing != null) {
      dao.updateWorkshop(
        existing.copy(
          tradeName = projection.tradeName,
          legalName = projection.legalName,
          cnpj = projection.cnpj,
          address = projection.address,
          phone = projection.phone,
          logoUri = projection.logoUri,
          defaultLaborRate = projection.defaultLaborRate,
          defaultWarrantyDays = projection.defaultWarrantyDays,
          defaultWarrantyText = projection.defaultWarrantyText
        )
      )
    }
    saveThemeMode(projection.themeMode)
  }

  // Backup Export (strictly active workshop + sanitized employee list)
  suspend fun buildBackupJson(workshopId: Long): String {
    val workshop = dao.getWorkshopById(workshopId)
    val themeMode = dao.getSettings()?.themeMode ?: "SYSTEM"
    val settings = workshop?.toSettingsProjection(themeMode) ?: WorkshopSettingsEntity(themeMode = themeMode)
    val users = dao.getUsersSnapshot().filter { it.workshopId == workshopId }
    return JsonCodec.buildBackupJson(
      settings = settings,
      customers = dao.getCustomersByWorkshop(workshopId),
      vehicles = dao.getVehiclesByWorkshop(workshopId),
      mechanics = dao.getMechanicsByWorkshop(workshopId),
      parts = dao.getPartsByWorkshop(workshopId),
      orders = dao.getServiceOrdersByWorkshop(workshopId),
      orderItems = dao.getServiceOrderItemsByWorkshop(workshopId),
      transactions = dao.getTransactionsByWorkshop(workshopId),
      appointments = dao.getAppointmentsByWorkshop(workshopId),
      workshop = workshop,
      users = users
    )
  }

  suspend fun buildGlobalBackupJson(actor: UserEntity?): String {
    val root = org.json.JSONObject()
    root.put("app", "AutoGest Painel Administrativo")
    root.put("schemaVersion", 8)
    root.put("exportedAt", System.currentTimeMillis())
    root.put("exportedBy", actor?.fullName ?: "Administrador")
    root.put(
      "workshops",
      org.json.JSONArray().apply {
        dao.getWorkshopsSnapshot().forEach { ws ->
          put(
            org.json.JSONObject()
              .put("id", ws.id)
              .put("tradeName", ws.tradeName)
              .put("cnpj", ws.cnpj)
              .put("plan", ws.plan)
              .put("isHeadquarters", ws.isHeadquarters)
              .put("active", ws.active)
          )
        }
      }
    )
    root.put(
      "users",
      org.json.JSONArray().apply {
        dao.getUsersSnapshot().forEach { u ->
          put(
            org.json.JSONObject()
              .put("id", u.id)
              .put("workshopId", u.workshopId ?: org.json.JSONObject.NULL)
              .put("fullName", u.fullName)
              .put("username", u.username)
              .put("cpf", u.cpf)
              .put("employeeCode", u.employeeCode)
              .put("jobTitle", u.jobTitle)
              .put("role", u.role)
              .put("email", u.email)
              .put("phone", u.phone)
              .put("active", u.active)
              .put("maxDiscountPercent", u.maxDiscountPercent)
              .put("canViewFinancials", u.canViewFinancials)
          )
        }
      }
    )
    root.put(
      "teams",
      org.json.JSONArray().apply {
        dao.getTeamsSnapshot().forEach { t ->
          put(
            org.json.JSONObject()
              .put("id", t.id)
              .put("workshopId", t.workshopId)
              .put("name", t.name)
              .put("sector", t.sector)
              .put("baysLabel", t.baysLabel)
              .put("active", t.active)
          )
        }
      }
    )
    root.put(
      "approvals",
      org.json.JSONArray().apply {
        dao.getApprovalRequestsSnapshot().forEach { a ->
          put(
            org.json.JSONObject()
              .put("id", a.id)
              .put("workshopId", a.workshopId)
              .put("type", a.type)
              .put("title", a.title)
              .put("status", a.status)
              .put("requestedValue", a.requestedValue)
              .put("requestedByName", a.requestedByName)
              .put("reviewedByName", a.reviewedByName)
          )
        }
      }
    )
    root.put(
      "auditLogs",
      org.json.JSONArray().apply {
        dao.getAuditLogsSnapshot().forEach { log ->
          put(
            org.json.JSONObject()
              .put("timestamp", log.timestamp)
              .put("actorName", log.actorName)
              .put("actorRole", log.actorRole)
              .put("action", log.action)
              .put("module", log.module)
              .put("targetLabel", log.targetLabel)
              .put("details", log.details)
              .put("deviceInfo", log.deviceInfo)
          )
        }
      }
    )
    root.put("totalOrders", dao.getServiceOrdersSnapshot().size)
    root.put("totalCustomers", dao.getCustomersSnapshot().size)
    logAudit(
      actor = actor,
      workshopId = null,
      action = "BACKUP_GLOBAL",
      module = "SEGURANCA",
      targetLabel = "Backup JSON v6",
      details = "Exportação segura de backup multi-unidades sem hashes de senha."
    )
    return root.toString(2)
  }
}
