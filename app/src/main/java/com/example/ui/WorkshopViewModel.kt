package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthResult
import com.example.data.RecoveryChannel
import com.example.data.RecoveryDispatchPayload
import com.example.data.WorkshopRepository
import com.example.data.local.AppDatabase
import com.example.data.local.AppointmentEntity
import com.example.data.local.ApprovalRequestEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.FinancialTransactionEntity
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
import com.example.data.local.WorkshopEntity
import com.example.data.local.WorkshopSettingsEntity
import com.example.data.model.ApprovalStatus
import com.example.data.model.ApprovalType
import com.example.data.model.OsStatus
import com.example.data.model.RbacDefaults
import com.example.data.model.StockMoveType
import com.example.data.model.ThemeMode
import com.example.data.model.UserRole
import com.example.data.remote.AppUiConfig
import com.example.data.remote.DesktopServerSyncClient
import com.example.data.remote.DesktopSyncState
import com.example.data.remote.RemoteUiConfigRepository
import com.example.data.remote.RemoteUiSyncStatus
import com.example.server.DesktopServerState
import com.example.server.DesktopWebServer
import com.example.ui.components.TrialSignupRequest
import com.example.util.ServerTimeProvider
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val route: String, val label: String) {
  DASHBOARD("dashboard", "Início"),
  ORDERS("orders", "OS"),
  CUSTOMERS("customers", "Clientes"),
  MECHANICS("mechanics", "Equipe"),
  INVENTORY("inventory", "Estoque"),
  SEARCH("search", "Pesquisa"),
  FINANCE("finance", "Caixa"),
  MORE("more", "Mais")
}

fun allowedTabsForRole(role: UserRole): List<AppTab> = when (role) {
  UserRole.SUPER_ADMIN, UserRole.GERENTE -> AppTab.entries
  UserRole.CHEFE_OFICINA -> listOf(
    AppTab.DASHBOARD,
    AppTab.ORDERS,
    AppTab.MECHANICS,
    AppTab.INVENTORY,
    AppTab.SEARCH
  )
  UserRole.ATENDENTE -> listOf(
    AppTab.DASHBOARD,
    AppTab.ORDERS,
    AppTab.CUSTOMERS,
    AppTab.INVENTORY,
    AppTab.SEARCH,
    AppTab.FINANCE
  )
  UserRole.ESTOQUISTA -> listOf(
    AppTab.DASHBOARD,
    AppTab.INVENTORY,
    AppTab.SEARCH,
    AppTab.ORDERS
  )
  UserRole.FINANCEIRO -> listOf(
    AppTab.DASHBOARD,
    AppTab.FINANCE,
    AppTab.ORDERS,
    AppTab.CUSTOMERS,
    AppTab.MORE
  )
  UserRole.MECANICO -> listOf(
    AppTab.DASHBOARD,
    AppTab.ORDERS,
    AppTab.SEARCH
  )
}

@OptIn(ExperimentalCoroutinesApi::class)
class WorkshopViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = WorkshopRepository(AppDatabase.getInstance(application).workshopDao())
  private val remoteUiRepository = RemoteUiConfigRepository(application)

  // Live Global UI Config synced via Firestore to ALL installed app instances
  private val _remoteUiConfig = MutableStateFlow(remoteUiRepository.loadCachedConfig())
  val remoteUiConfig: StateFlow<AppUiConfig> = _remoteUiConfig.asStateFlow()

  private val _remoteUiSyncStatus = MutableStateFlow<RemoteUiSyncStatus>(RemoteUiSyncStatus.Connecting)
  val remoteUiSyncStatus: StateFlow<RemoteUiSyncStatus> = _remoteUiSyncStatus.asStateFlow()

  private val _isPublishingUiUpdate = MutableStateFlow(false)
  val isPublishingUiUpdate: StateFlow<Boolean> = _isPublishingUiUpdate.asStateFlow()

  private val _liveUpdateBanner = MutableStateFlow<String?>(null)
  val liveUpdateBanner: StateFlow<String?> = _liveUpdateBanner.asStateFlow()

  // Authentication & Session state
  private val _isAuthReady = MutableStateFlow(false)
  val isAuthReady: StateFlow<Boolean> = _isAuthReady.asStateFlow()

  private val _currentUser = MutableStateFlow<UserEntity?>(null)
  val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

  private val _activeWorkshopId = MutableStateFlow<Long?>(null)
  val activeWorkshopId: StateFlow<Long?> = _activeWorkshopId.asStateFlow()

  private val _loginError = MutableStateFlow<String?>(null)
  val loginError: StateFlow<String?> = _loginError.asStateFlow()

  private val _isAuthenticating = MutableStateFlow(false)
  val isAuthenticating: StateFlow<Boolean> = _isAuthenticating.asStateFlow()

  private val _trustedNowMs = MutableStateFlow(ServerTimeProvider.estimateNowMs())
  val trustedNowMs: StateFlow<Long> = _trustedNowMs.asStateFlow()

  private val _isCheckingSubscription = MutableStateFlow(false)
  val isCheckingSubscription: StateFlow<Boolean> = _isCheckingSubscription.asStateFlow()

  val currentUserRole: StateFlow<UserRole?> = _currentUser
    .map { u -> u?.let { UserRole.fromRaw(it.role) } }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val isAdminViewingWorkshop: StateFlow<Boolean> = combine(_currentUser, _activeWorkshopId) { user, wid ->
    user != null && user.role == UserRole.SUPER_ADMIN.name && wid != null
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

  val allowedTabs: StateFlow<List<AppTab>> = currentUserRole
    .map { role -> role?.let { allowedTabsForRole(it) } ?: AppTab.entries }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppTab.entries)

  // Global Platform Flows (for Super Admin dashboard)
  val allWorkshops: StateFlow<List<WorkshopEntity>> = repository.allWorkshops
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allUsers: StateFlow<List<UserEntity>> = repository.allUsers
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allOrdersGlobal: StateFlow<List<ServiceOrderEntity>> = repository.allOrdersGlobal
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allOrdersFullGlobal: StateFlow<List<ServiceOrderFull>> = repository.allOrdersFullGlobal
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allOrderItemsGlobal: StateFlow<List<ServiceOrderItemEntity>> = repository.allOrderItemsGlobal
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allTransactionsGlobal: StateFlow<List<FinancialTransactionEntity>> = repository.allTransactionsGlobal
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allCustomersGlobal: StateFlow<List<CustomerEntity>> = repository.allCustomersGlobal
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allVehiclesGlobal: StateFlow<List<VehicleEntity>> = repository.allVehiclesGlobal
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allPartsGlobal: StateFlow<List<PartEntity>> = repository.allPartsGlobal
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allStockMovementsGlobal: StateFlow<List<StockMovementEntity>> = repository.allStockMovementsGlobal
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allMechanicsGlobal: StateFlow<List<MechanicEntity>> = repository.allMechanicsGlobal
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allTeams: StateFlow<List<TeamEntity>> = repository.allTeams
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allApprovalRequests: StateFlow<List<ApprovalRequestEntity>> = repository.allApprovalRequests
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogs
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val globalSettings: StateFlow<WorkshopSettingsEntity> = repository.globalSettings
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkshopSettingsEntity())

  // Active Workshop (strictly scoped)
  val activeWorkshop: StateFlow<WorkshopEntity?> = _activeWorkshopId
    .flatMapLatest { wid -> if (wid == null) flowOf(null) else repository.observeWorkshopById(wid) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val settings: StateFlow<WorkshopSettingsEntity> = combine(activeWorkshop, globalSettings) { ws, global ->
    ws?.toSettingsProjection(global.themeMode) ?: global
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkshopSettingsEntity())

  // Operational data streams strictly isolated by activeWorkshopId
  val customers: StateFlow<List<CustomerEntity>> = _activeWorkshopId
    .flatMapLatest { wid -> if (wid == null) flowOf(emptyList()) else repository.observeCustomers(wid) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val vehicles: StateFlow<List<VehicleEntity>> = _activeWorkshopId
    .flatMapLatest { wid -> if (wid == null) flowOf(emptyList()) else repository.observeVehicles(wid) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val mechanics: StateFlow<List<MechanicEntity>> = _activeWorkshopId
    .flatMapLatest { wid -> if (wid == null) flowOf(emptyList()) else repository.observeMechanics(wid) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val parts: StateFlow<List<PartEntity>> = _activeWorkshopId
    .flatMapLatest { wid -> if (wid == null) flowOf(emptyList()) else repository.observeParts(wid) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val stockMovements: StateFlow<List<StockMovementEntity>> = _activeWorkshopId
    .flatMapLatest { wid -> if (wid == null) flowOf(emptyList()) else repository.observeStockMovements(wid) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val serviceOrders: StateFlow<List<ServiceOrderFull>> = _activeWorkshopId
    .flatMapLatest { wid -> if (wid == null) flowOf(emptyList()) else repository.observeServiceOrdersFull(wid) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val transactions: StateFlow<List<FinancialTransactionEntity>> = _activeWorkshopId
    .flatMapLatest { wid -> if (wid == null) flowOf(emptyList()) else repository.observeTransactions(wid) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val appointments: StateFlow<List<AppointmentEntity>> = _activeWorkshopId
    .flatMapLatest { wid -> if (wid == null) flowOf(emptyList()) else repository.observeAppointments(wid) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val rescueOrders: StateFlow<List<RescueOrderEntity>> = _activeWorkshopId
    .flatMapLatest { wid -> if (wid == null) flowOf(emptyList()) else repository.observeRescueOrders(wid) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  // UI Navigation State
  private val _currentTab = MutableStateFlow(AppTab.DASHBOARD)
  val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private val _editingOrderId = MutableStateFlow<Long?>(null)
  val editingOrderId: StateFlow<Long?> = _editingOrderId.asStateFlow()

  private val _isCreatingOrder = MutableStateFlow(false)
  val isCreatingOrder: StateFlow<Boolean> = _isCreatingOrder.asStateFlow()

  private val _createOrderInitialStatus = MutableStateFlow(OsStatus.ORCAMENTO)
  val createOrderInitialStatus: StateFlow<OsStatus> = _createOrderInitialStatus.asStateFlow()

  private val _openNewCustomerDialog = MutableStateFlow(false)
  val openNewCustomerDialog: StateFlow<Boolean> = _openNewCustomerDialog.asStateFlow()

  private val _ordersStatusFilter = MutableStateFlow<OsStatus?>(null)
  val ordersStatusFilter: StateFlow<OsStatus?> = _ordersStatusFilter.asStateFlow()

  private val _ordersMechanicFilter = MutableStateFlow<Long?>(null)
  val ordersMechanicFilter: StateFlow<Long?> = _ordersMechanicFilter.asStateFlow()

  private val _inventoryLowStockOnly = MutableStateFlow(false)
  val inventoryLowStockOnly: StateFlow<Boolean> = _inventoryLowStockOnly.asStateFlow()

  private val _financeSubTab = MutableStateFlow(0)
  val financeSubTab: StateFlow<Int> = _financeSubTab.asStateFlow()

  private val _moreSubTab = MutableStateFlow(0)
  val moreSubTab: StateFlow<Int> = _moreSubTab.asStateFlow()

  private val desktopServer = DesktopWebServer(
    repository = repository,
    appNameProvider = { _remoteUiConfig.value.appName.ifBlank { "AutoGest" } }
  )
  val desktopServerState: StateFlow<DesktopServerState> = desktopServer.state

  fun startDesktopServer() {
    desktopServer.start()
    val s = desktopServer.state.value
    if (s.isRunning) {
      showMessage("Acesso Desktop ativo em ${s.url}")
    } else if (!s.errorMessage.isNullOrBlank()) {
      showMessage(s.errorMessage)
    }
  }

  fun stopDesktopServer() {
    desktopServer.stop()
    showMessage("Servidor Desktop desligado e sessões web encerradas.")
  }

  fun refreshDesktopServerIp() {
    desktopServer.refreshIp()
  }

  fun revokeDesktopSessions() {
    desktopServer.revokeAllSessions()
    showMessage("Todas as sessões abertas no navegador foram encerradas.")
  }

  private val desktopSyncClient = DesktopServerSyncClient(
    context = application,
    repository = repository
  )
  val desktopSyncState: StateFlow<DesktopSyncState> = desktopSyncClient.state

  fun updateDesktopSyncUrl(url: String) {
    desktopSyncClient.updateServerUrl(url)
  }

  fun testDesktopSyncConnection(url: String) {
    viewModelScope.launch {
      desktopSyncClient.testConnection(url)
    }
  }

  fun loginDesktopSyncServer(username: String, password: String) {
    viewModelScope.launch {
      desktopSyncClient.login(username, password)
    }
  }

  fun runDesktopSyncNow() {
    viewModelScope.launch {
      val user = _currentUser.value
      val isAdmin = user?.role == UserRole.SUPER_ADMIN.name
      val wid = _activeWorkshopId.value ?: user?.workshopId
      desktopSyncClient.syncNow(isSuperAdmin = isAdmin, activeWorkshopId = wid)
    }
  }

  fun disconnectDesktopSync() {
    desktopSyncClient.disconnect()
  }

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
      _trustedNowMs.value = repository.enforceAllSubscriptions(forceNetwork = true)
      val restored = repository.getLastLoggedUser()
      if (restored != null) {
        _currentUser.value = restored
        _activeWorkshopId.value = if (restored.role == UserRole.SUPER_ADMIN.name) null else restored.workshopId
      }
      _isAuthReady.value = true
    }

    // Real-time listener active across all installed apps (even before login)
    viewModelScope.launch {
      remoteUiRepository.observeGlobalConfig().collect { snapshot ->
        val previousTheme = _remoteUiConfig.value.defaultThemeMode
        _remoteUiConfig.value = snapshot.config
        _remoteUiSyncStatus.value = snapshot.status
        if (snapshot.isNewRemoteUpdate) {
          if (snapshot.config.defaultThemeMode != previousTheme) {
            repository.saveThemeMode(snapshot.config.defaultThemeMode)
          }
          _liveUpdateBanner.value =
            "Atualização v${snapshot.config.configVersion} aplicada: ${snapshot.config.lastChangeSummary}"
        }
      }
    }
  }

  fun dismissLiveUpdateBanner() {
    _liveUpdateBanner.value = null
  }

  fun publishRemoteUiConfig(draft: AppUiConfig) {
    val user = _currentUser.value
    if (user?.role != UserRole.SUPER_ADMIN.name) {
      showMessage("Somente o Administrador pode publicar atualizações globais.")
      return
    }
    viewModelScope.launch {
      _isPublishingUiUpdate.value = true
      val result = remoteUiRepository.publishGlobalConfig(draft, user.fullName)
      result.onSuccess { published ->
        _remoteUiConfig.value = published
        _remoteUiSyncStatus.value = RemoteUiSyncStatus.Synced(
          version = published.configVersion,
          fromCloud = true,
          lastUpdatedMillis = System.currentTimeMillis()
        )
        repository.saveThemeMode(published.defaultThemeMode)
        showMessage("Atualização v${published.configVersion} enviada para todos os apps!")
      }.onFailure { err ->
        showMessage(err.message ?: "Falha ao publicar atualização na nuvem.")
      }
      _isPublishingUiUpdate.value = false
    }
  }

  // Auth Actions
  fun login(username: String, password: String) {
    viewModelScope.launch {
      _isAuthenticating.value = true
      _loginError.value = null
      when (val result = repository.authenticate(username, password)) {
        is AuthResult.Success -> {
          val user = result.user
          _trustedNowMs.value = repository.resolveAndPersistTrustedNow(forceNetwork = false)
          _currentUser.value = user
          _activeWorkshopId.value = if (user.role == UserRole.SUPER_ADMIN.name) null else user.workshopId
          resetWorkspaceFilters()
          _currentTab.value = AppTab.DASHBOARD
          showMessage("Bem-vindo(a), ${user.fullName}!")
        }
        is AuthResult.Error -> _loginError.value = result.message
      }
      _isAuthenticating.value = false
    }
  }

  fun registerTrial(req: TrialSignupRequest, onResult: (Result<Unit>) -> Unit) {
    viewModelScope.launch {
      val res = repository.registerTrialWorkshop(
        companyNameRaw = req.companyName,
        documentRaw = req.document,
        phoneRaw = req.phone,
        emailRaw = req.email,
        password = req.password,
        confirmPassword = req.confirmPassword,
        termsAccepted = req.termsAccepted
      )
      res.onSuccess { user ->
        _trustedNowMs.value = repository.resolveAndPersistTrustedNow(forceNetwork = false)
        _currentUser.value = user
        _activeWorkshopId.value = user.workshopId
        resetWorkspaceFilters()
        _currentTab.value = AppTab.DASHBOARD
        showMessage("Teste grátis de 7 dias liberado! Aproveite o painel completo.")
        onResult(Result.success(Unit))
      }.onFailure { err ->
        onResult(Result.failure(err))
      }
    }
  }

  fun recheckActiveSubscription() {
    val wid = _activeWorkshopId.value ?: return
    viewModelScope.launch {
      _isCheckingSubscription.value = true
      val now = repository.enforceAllSubscriptions(forceNetwork = true)
      _trustedNowMs.value = now
      val ws = repository.enforceWorkshopSubscription(wid, forceNetwork = false)
      _isCheckingSubscription.value = false
      if (ws != null && !ws.isBlockedOrCanceled()) {
        showMessage("Acesso liberado! Bem-vindo(a) de volta.")
      } else {
        showMessage("Ainda consta como vencido/bloqueado. Conclua a renovação com o administrador.")
      }
    }
  }

  fun activateContract(workshop: WorkshopEntity, newDueDateMs: Long, label: String) {
    if (_currentUser.value?.role != UserRole.SUPER_ADMIN.name) return
    viewModelScope.launch {
      val updated = repository.activateContract(workshop, newDueDateMs, label, _currentUser.value)
      _trustedNowMs.value = repository.resolveAndPersistTrustedNow(forceNetwork = false)
      showMessage("${updated.tradeName} ativada até ${com.example.util.Formatters.date(updated.subscriptionDueDate)}.")
    }
  }

  fun extendTrial(workshop: WorkshopEntity, extraDays: Int) {
    if (_currentUser.value?.role != UserRole.SUPER_ADMIN.name) return
    viewModelScope.launch {
      val updated = repository.extendTrial(workshop, extraDays, _currentUser.value)
      _trustedNowMs.value = repository.resolveAndPersistTrustedNow(forceNetwork = false)
      showMessage("Teste de ${updated.tradeName} prorrogado por +$extraDays dia(s).")
    }
  }

  fun blockWorkshopNow(workshop: WorkshopEntity) {
    if (_currentUser.value?.role != UserRole.SUPER_ADMIN.name) return
    viewModelScope.launch {
      repository.blockWorkshopNow(workshop, _currentUser.value)
      showMessage("${workshop.tradeName} bloqueada e sessões encerradas.")
    }
  }

  fun unblockWorkshop(workshop: WorkshopEntity) {
    if (_currentUser.value?.role != UserRole.SUPER_ADMIN.name) return
    viewModelScope.launch {
      val updated = repository.unblockWorkshop(workshop, _currentUser.value)
      _trustedNowMs.value = repository.resolveAndPersistTrustedNow(forceNetwork = false)
      showMessage("${updated.tradeName} desbloqueada com todos os dados intactos.")
    }
  }

  fun savePlatformAdminWhatsapp(rawPhone: String) {
    if (_currentUser.value?.role != UserRole.SUPER_ADMIN.name) return
    viewModelScope.launch {
      repository.savePlatformAdminWhatsapp(rawPhone, _currentUser.value)
      showMessage("WhatsApp de renovação atualizado.")
    }
  }

  fun clearLoginError() {
    _loginError.value = null
  }

  fun requestPasswordRecovery(
    identifier: String,
    channel: RecoveryChannel,
    onResult: (Result<RecoveryDispatchPayload>) -> Unit
  ) {
    viewModelScope.launch {
      onResult(repository.createRecoveryChallenge(identifier, channel))
    }
  }

  fun confirmPasswordRecovery(
    code: String,
    newPassword: String,
    confirmPassword: String,
    onResult: (Result<String>) -> Unit
  ) {
    viewModelScope.launch {
      val result = repository.verifyCodeAndResetPassword(code, newPassword, confirmPassword)
      result.onSuccess {
        showMessage("Senha redefinida com sucesso! Faça login com a nova senha.")
      }
      onResult(result)
    }
  }

  fun clearRecoveryChallenge() {
    repository.clearRecoveryChallenge()
  }

  fun logout() {
    viewModelScope.launch {
      repository.saveLastLoggedUserId(null)
      _currentUser.value = null
      _activeWorkshopId.value = null
      closeOsEditor()
      resetWorkspaceFilters()
      _loginError.value = null
    }
  }

  fun enterWorkshopAsAdmin(workshopId: Long) {
    val user = _currentUser.value ?: return
    if (user.role != UserRole.SUPER_ADMIN.name) return
    _activeWorkshopId.value = workshopId
    closeOsEditor()
    resetWorkspaceFilters()
    _currentTab.value = AppTab.DASHBOARD
  }

  fun returnToAdminPanel() {
    val user = _currentUser.value ?: return
    if (user.role != UserRole.SUPER_ADMIN.name) return
    _activeWorkshopId.value = null
    closeOsEditor()
    resetWorkspaceFilters()
  }

  private fun resetWorkspaceFilters() {
    _ordersStatusFilter.value = null
    _ordersMechanicFilter.value = null
    _inventoryLowStockOnly.value = false
    _openNewCustomerDialog.value = false
    _financeSubTab.value = 0
    _moreSubTab.value = 0
  }

  fun changeOwnPassword(
    newPassword: String,
    confirmPassword: String,
    onResult: (Result<Unit>) -> Unit
  ) {
    val user = _currentUser.value ?: return
    viewModelScope.launch {
      val res = repository.changeOwnPassword(user.id, newPassword, confirmPassword)
      res.onSuccess { updated ->
        _currentUser.value = updated
        showMessage("Senha atualizada com sucesso! Bem-vindo(a), ${updated.fullName}.")
        onResult(Result.success(Unit))
      }.onFailure { err ->
        onResult(Result.failure(err))
      }
    }
  }

  // Admin Platform CRUD
  fun saveWorkshop(workshop: WorkshopEntity, onSaved: (Long) -> Unit = {}) {
    viewModelScope.launch {
      val id = repository.saveWorkshop(workshop)
      repository.logAudit(
        actor = _currentUser.value,
        workshopId = id,
        action = if (workshop.id == 0L) "CRIAR_UNIDADE" else "EDITAR_UNIDADE",
        module = "UNIDADES",
        targetLabel = workshop.tradeName,
        details = "${if (workshop.isHeadquarters) "Matriz" else "Filial"} • Plano ${workshop.plan} • Ativa: ${if (workshop.active) "Sim" else "Não"}"
      )
      showMessage(if (workshop.id == 0L) "Unidade cadastrada com sucesso!" else "Unidade atualizada.")
      onSaved(id)
    }
  }

  fun toggleWorkshopActive(workshop: WorkshopEntity) {
    if (_currentUser.value?.role != UserRole.SUPER_ADMIN.name) return
    viewModelScope.launch {
      val newActive = !workshop.active
      repository.saveWorkshop(workshop.copy(active = newActive))
      repository.logAudit(
        actor = _currentUser.value,
        workshopId = workshop.id,
        action = if (newActive) "REATIVAR_UNIDADE" else "SUSPENDER_UNIDADE",
        module = "UNIDADES",
        targetLabel = workshop.tradeName,
        details = if (newActive) "Unidade reativada." else "Unidade suspensa."
      )
      showMessage(if (workshop.active) "Unidade suspensa." else "Unidade reativada.")
    }
  }

  fun renewWorkshopSubscription(workshop: WorkshopEntity, days: Int = 30) {
    if (_currentUser.value?.role != UserRole.SUPER_ADMIN.name) {
      showMessage("Somente o Administrador pode renovar assinaturas.")
      return
    }
    viewModelScope.launch {
      val updated = repository.renewWorkshopSubscription(workshop, days)
      val dueFormatted = com.example.util.Formatters.date(updated.subscriptionDueDate)
      repository.logAudit(
        actor = _currentUser.value,
        workshopId = workshop.id,
        action = "RENOVAR_ASSINATURA",
        module = "UNIDADES",
        targetLabel = workshop.tradeName,
        details = "+$days dias adicionados. Novo vencimento: $dueFormatted."
      )
      showMessage("${workshop.tradeName} renovada por +$days dias (vence em $dueFormatted).")
    }
  }

  fun expireWorkshopNow(workshop: WorkshopEntity) {
    if (_currentUser.value?.role != UserRole.SUPER_ADMIN.name) return
    viewModelScope.launch {
      val expiredTs = System.currentTimeMillis() - 86_400_000L
      repository.saveWorkshop(workshop.copy(subscriptionDueDate = expiredTs))
      repository.logAudit(
        actor = _currentUser.value,
        workshopId = workshop.id,
        action = "VENCER_ASSINATURA",
        module = "UNIDADES",
        targetLabel = workshop.tradeName,
        details = "Mensalidade marcada como vencida manualmente."
      )
      showMessage("Mensalidade de \"${workshop.tradeName}\" marcada como vencida.")
    }
  }

  fun deleteWorkshop(workshop: WorkshopEntity) {
    viewModelScope.launch {
      if (_activeWorkshopId.value == workshop.id) {
        _activeWorkshopId.value = null
      }
      repository.logAudit(
        actor = _currentUser.value,
        workshopId = workshop.id,
        action = "EXCLUIR_UNIDADE",
        module = "UNIDADES",
        targetLabel = workshop.tradeName,
        details = "Unidade removida pelo administrador."
      )
      repository.deleteWorkshop(workshop)
      showMessage("Unidade \"${workshop.tradeName}\" removida.")
    }
  }

  fun saveUser(
    existingId: Long,
    workshopId: Long?,
    fullName: String,
    username: String,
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
    onResult: (Result<Long>) -> Unit = {}
  ) {
    viewModelScope.launch {
      val res = repository.saveUser(
        existingId = existingId,
        workshopId = workshopId,
        fullName = fullName,
        usernameRaw = username,
        email = email,
        phone = phone,
        role = role,
        active = active,
        newPassword = newPassword,
        cpf = cpf,
        employeeCode = employeeCode,
        jobTitle = jobTitle,
        teamId = teamId,
        mustChangePassword = mustChangePassword,
        maxDiscountPercent = maxDiscountPercent,
        canViewFinancials = canViewFinancials,
        permissionsJson = permissionsJson,
        actor = _currentUser.value
      )
      res.onSuccess {
        showMessage(if (existingId == 0L) "Funcionário cadastrado com sucesso." else "Funcionário atualizado.")
      }.onFailure { err ->
        showMessage(err.message ?: "Erro ao salvar usuário.")
      }
      onResult(res)
    }
  }

  fun toggleUserActive(user: UserEntity) {
    if (user.id == _currentUser.value?.id) {
      showMessage("Você não pode bloquear a própria conta em uso.")
      return
    }
    viewModelScope.launch {
      repository.saveUser(
        existingId = user.id,
        workshopId = user.workshopId,
        fullName = user.fullName,
        usernameRaw = user.username,
        email = user.email,
        phone = user.phone,
        role = UserRole.fromRaw(user.role),
        active = !user.active,
        newPassword = "",
        cpf = user.cpf,
        employeeCode = user.employeeCode,
        jobTitle = user.jobTitle,
        teamId = user.teamId,
        mustChangePassword = user.mustChangePassword,
        maxDiscountPercent = user.maxDiscountPercent,
        canViewFinancials = user.canViewFinancials,
        permissionsJson = user.permissionsJson,
        actor = _currentUser.value
      )
      showMessage(if (user.active) "Acesso de ${user.fullName} bloqueado." else "Acesso de ${user.fullName} liberado.")
    }
  }

  fun disconnectUserDevices(user: UserEntity) {
    viewModelScope.launch {
      repository.disconnectUserDevices(user, _currentUser.value)
      showMessage("Dispositivos ativos de ${user.fullName} foram desconectados.")
    }
  }

  fun resetUserToTempPassword(user: UserEntity, onGenerated: (UserEntity, String) -> Unit) {
    viewModelScope.launch {
      val (updated, tempPassword) = repository.resetUserToTempPassword(user, _currentUser.value)
      showMessage("Senha temporária gerada para ${user.fullName}.")
      onGenerated(updated, tempPassword)
    }
  }

  fun deleteUser(user: UserEntity) {
    if (user.id == _currentUser.value?.id) {
      showMessage("Você não pode excluir a própria conta logada.")
      return
    }
    viewModelScope.launch {
      repository.deleteUser(user, _currentUser.value)
      showMessage("Usuário removido.")
    }
  }

  // Teams & Sectors
  fun saveTeam(team: TeamEntity, onSaved: (Long) -> Unit = {}) {
    viewModelScope.launch {
      val id = repository.saveTeam(team, _currentUser.value)
      showMessage(if (team.id == 0L) "Equipe criada com sucesso." else "Equipe atualizada.")
      onSaved(id)
    }
  }

  fun assignUserToTeam(user: UserEntity, teamId: Long?) {
    viewModelScope.launch {
      repository.assignUserToTeam(user, teamId, _currentUser.value)
      showMessage(if (teamId == null) "${user.fullName} desvinculado(a) da equipe." else "${user.fullName} alocado(a) na equipe.")
    }
  }

  fun deleteTeam(team: TeamEntity) {
    viewModelScope.launch {
      repository.deleteTeam(team, _currentUser.value)
      showMessage("Equipe \"${team.name}\" removida.")
    }
  }

  // Approvals Hub
  fun createApprovalRequest(request: ApprovalRequestEntity) {
    viewModelScope.launch {
      val actor = _currentUser.value
      val filled = request.copy(
        requestedByUserId = request.requestedByUserId ?: actor?.id,
        requestedByName = request.requestedByName.ifBlank { actor?.fullName ?: "Administrador" },
        status = ApprovalStatus.PENDENTE.name,
        createdAt = System.currentTimeMillis()
      )
      repository.createApprovalRequest(filled)
      repository.logAudit(
        actor = actor,
        workshopId = filled.workshopId,
        action = "NOVA_SOLICITACAO",
        module = "APROVACOES",
        targetLabel = filled.title,
        details = "Tipo: ${filled.type} • Valor: R$ ${String.format(Locale.forLanguageTag("pt-BR"), "%.2f", filled.requestedValue)}"
      )
      showMessage("Solicitação enviada para a central de aprovações.")
    }
  }

  fun reviewApprovalRequest(request: ApprovalRequestEntity, approved: Boolean, note: String) {
    val actor = _currentUser.value ?: return
    viewModelScope.launch {
      repository.reviewApprovalRequest(request, approved, note, actor)
      showMessage(if (approved) "Solicitação aprovada!" else "Solicitação rejeitada.")
    }
  }

  fun generateGlobalBackupJson(onReady: (String) -> Unit) {
    viewModelScope.launch {
      onReady(repository.buildGlobalBackupJson(_currentUser.value))
    }
  }

  // Workspace Navigation
  fun selectTab(tab: AppTab) {
    val allowed = allowedTabs.value
    if (tab in allowed) _currentTab.value = tab
  }

  fun showMessage(message: String) {
    _snackbarMessage.value = message
  }

  fun clearMessage() {
    _snackbarMessage.value = null
  }

  fun openNewOs(initialStatus: OsStatus = OsStatus.EM_EXECUCAO) {
    _createOrderInitialStatus.value = initialStatus
    _editingOrderId.value = null
    _isCreatingOrder.value = true
  }

  fun openEditOs(orderId: Long) {
    _isCreatingOrder.value = false
    _editingOrderId.value = orderId
  }

  fun closeOsEditor() {
    _isCreatingOrder.value = false
    _editingOrderId.value = null
  }

  fun triggerNewCustomer() {
    if (AppTab.CUSTOMERS in allowedTabs.value) {
      _currentTab.value = AppTab.CUSTOMERS
      _openNewCustomerDialog.value = true
    } else {
      openNewOs(OsStatus.EM_EXECUCAO)
    }
  }

  fun consumeNewCustomerTrigger() {
    _openNewCustomerDialog.value = false
  }

  fun jumpToOrdersWithFilter(status: OsStatus?) {
    _ordersStatusFilter.value = status
    _ordersMechanicFilter.value = null
    _currentTab.value = AppTab.ORDERS
  }

  fun jumpToOrdersForMechanic(mechanicId: Long) {
    _ordersStatusFilter.value = null
    _ordersMechanicFilter.value = mechanicId
    _currentTab.value = AppTab.ORDERS
  }

  fun setOrdersStatusFilter(status: OsStatus?) {
    _ordersStatusFilter.value = status
  }

  fun setOrdersMechanicFilter(mechanicId: Long?) {
    _ordersMechanicFilter.value = mechanicId
  }

  fun jumpToLowStockParts() {
    if (AppTab.INVENTORY in allowedTabs.value) {
      _inventoryLowStockOnly.value = true
      _currentTab.value = AppTab.INVENTORY
    }
  }

  fun setInventoryLowStockOnly(lowOnly: Boolean) {
    _inventoryLowStockOnly.value = lowOnly
  }

  fun setFinanceSubTab(index: Int) {
    _financeSubTab.value = index
  }

  fun jumpToSchedule() {
    if (AppTab.FINANCE in allowedTabs.value) {
      _financeSubTab.value = 1
      _currentTab.value = AppTab.FINANCE
    }
  }

  fun setMoreSubTab(index: Int) {
    _moreSubTab.value = index
  }

  // Scoped Mutations (strictly tied to activeWorkshopId)
  private inline fun withWorkshop(block: (Long) -> Unit) {
    val wid = _activeWorkshopId.value ?: return
    block(wid)
  }

  fun saveMechanic(mechanic: MechanicEntity, onSaved: (Long) -> Unit = {}) = withWorkshop { wid ->
    viewModelScope.launch {
      val id = repository.saveMechanic(wid, mechanic)
      showMessage(if (mechanic.id == 0L) "Mecânico cadastrado com sucesso." else "Mecânico atualizado.")
      onSaved(id)
    }
  }

  fun deleteMechanic(mechanic: MechanicEntity) = withWorkshop { wid ->
    viewModelScope.launch {
      repository.deleteMechanic(wid, mechanic)
      if (_ordersMechanicFilter.value == mechanic.id) _ordersMechanicFilter.value = null
      showMessage("Mecânico removido.")
    }
  }

  fun saveCustomer(customer: CustomerEntity, onSaved: (Long) -> Unit = {}) = withWorkshop { wid ->
    viewModelScope.launch {
      val id = repository.saveCustomer(wid, customer)
      repository.logAudit(
        actor = _currentUser.value,
        workshopId = wid,
        action = if (customer.id == 0L) "CADASTRAR_CLIENTE" else "EDITAR_CLIENTE",
        module = "CLIENTES",
        targetLabel = customer.name,
        details = "${if (customer.isCompany) "PJ" else "PF"} • Doc: ${customer.document.ifBlank { "-" }}"
      )
      showMessage(if (customer.id == 0L) "Cliente cadastrado com sucesso." else "Cliente atualizado.")
      onSaved(id)
    }
  }

  fun deleteCustomer(customer: CustomerEntity) {
    viewModelScope.launch {
      repository.logAudit(
        actor = _currentUser.value,
        workshopId = customer.workshopId,
        action = "EXCLUIR_CLIENTE",
        module = "CLIENTES",
        targetLabel = customer.name,
        details = "Cliente e veículos vinculados removidos."
      )
      repository.deleteCustomer(customer)
      showMessage("Cliente removido.")
    }
  }

  fun saveVehicle(vehicle: VehicleEntity, onSaved: (Long) -> Unit = {}) = withWorkshop { wid ->
    viewModelScope.launch {
      val id = repository.saveVehicle(wid, vehicle)
      showMessage(if (vehicle.id == 0L) "Veículo vinculado com sucesso." else "Veículo atualizado.")
      onSaved(id)
    }
  }

  fun deleteVehicle(vehicle: VehicleEntity) {
    viewModelScope.launch {
      repository.deleteVehicle(vehicle)
      showMessage("Veículo excluído.")
    }
  }

  fun savePart(part: PartEntity) = withWorkshop { wid ->
    viewModelScope.launch {
      repository.savePart(wid, part)
      repository.logAudit(
        actor = _currentUser.value,
        workshopId = wid,
        action = if (part.id == 0L) "CADASTRAR_PECA" else "EDITAR_PECA",
        module = "ESTOQUE",
        targetLabel = "${part.name} (${part.sku})",
        details = "Estoque: ${part.currentStock} • Venda: R$ ${String.format(Locale.forLanguageTag("pt-BR"), "%.2f", part.salePrice)}"
      )
      showMessage(if (part.id == 0L) "Peça cadastrada no estoque." else "Peça atualizada.")
    }
  }

  fun deletePart(part: PartEntity) {
    viewModelScope.launch {
      repository.logAudit(
        actor = _currentUser.value,
        workshopId = part.workshopId,
        action = "EXCLUIR_PECA",
        module = "ESTOQUE",
        targetLabel = "${part.name} (${part.sku})",
        details = "Item removido do catálogo de estoque."
      )
      repository.deletePart(part)
      showMessage("Peça removida do estoque.")
    }
  }

  fun moveStock(partId: Long, type: StockMoveType, qty: Double, note: String) = withWorkshop { wid ->
    viewModelScope.launch {
      val actor = _currentUser.value
      repository.recordStockMovement(
        workshopId = wid,
        partId = partId,
        type = type,
        quantity = qty,
        note = note,
        performedByName = actor?.fullName.orEmpty()
      )
      repository.logAudit(
        actor = actor,
        workshopId = wid,
        action = "MOVIMENTACAO_ESTOQUE",
        module = "ESTOQUE",
        targetLabel = "Peça #$partId",
        details = "${type.name} • Qtd: $qty • Obs.: ${note.ifBlank { "-" }}"
      )
      showMessage("Movimentação registrada.")
    }
  }

  fun saveServiceOrder(
    order: ServiceOrderEntity,
    items: List<ServiceOrderItemEntity>,
    autoDeductStock: Boolean,
    launchRevenue: Boolean,
    onSaved: () -> Unit = {}
  ) = withWorkshop { wid ->
    viewModelScope.launch {
      val actor = _currentUser.value
      val savedId = repository.saveServiceOrder(wid, order, items, autoDeductStock, launchRevenue)
      val subtotal = items.sumOf { it.subtotal }
      val discountPct = if (subtotal > 0.0) (order.generalDiscount / subtotal) * 100.0 else 0.0

      if (actor != null && actor.role != UserRole.SUPER_ADMIN.name && discountPct > actor.maxDiscountPercent) {
        repository.createApprovalRequest(
          ApprovalRequestEntity(
            workshopId = wid,
            type = ApprovalType.DESCONTO.name,
            title = "Desconto de ${discountPct.toInt()}% na OS #${if (order.orderNumber > 0) order.orderNumber else savedId}",
            description = "Solicitado acima da alçada de ${actor.maxDiscountPercent.toInt()}% permitida para ${actor.fullName}.",
            requestedByUserId = actor.id,
            requestedByName = actor.fullName,
            relatedOrderId = savedId,
            requestedValue = order.generalDiscount,
            status = ApprovalStatus.PENDENTE.name
          )
        )
        showMessage("OS salva e desconto enviado para aprovação do administrador.")
      } else {
        showMessage(if (order.id == 0L) "Ordem de Serviço criada." else "Ordem de Serviço salva.")
      }

      repository.logAudit(
        actor = actor,
        workshopId = wid,
        action = if (order.id == 0L) "CRIAR_OS" else "EDITAR_OS",
        module = "ORDENS_SERVICO",
        targetLabel = "OS #${if (order.orderNumber > 0) order.orderNumber else savedId}",
        details = "Status: ${order.status} • Itens: ${items.size} • Total: R$ ${String.format(Locale.forLanguageTag("pt-BR"), "%.2f", (subtotal - order.generalDiscount).coerceAtLeast(0.0))} • Desc.: R$ ${String.format(Locale.forLanguageTag("pt-BR"), "%.2f", order.generalDiscount)}"
      )
      onSaved()
    }
  }

  fun updateOrderStatus(order: ServiceOrderEntity, status: OsStatus) = withWorkshop { wid ->
    viewModelScope.launch {
      repository.quickUpdateOrderStatus(wid, order, status)
      repository.logAudit(
        actor = _currentUser.value,
        workshopId = wid,
        action = "ALTERAR_STATUS_OS",
        module = "ORDENS_SERVICO",
        targetLabel = "OS #${order.orderNumber}",
        details = "${order.status} → ${status.name}"
      )
      showMessage("OS #${order.orderNumber} → ${status.shortLabel}")
    }
  }

  fun saveOrderPhotos(orderId: Long, photoUris: List<String>) {
    viewModelScope.launch {
      repository.updateOrderPhotos(orderId, photoUris)
    }
  }

  fun deleteServiceOrder(order: ServiceOrderEntity) {
    viewModelScope.launch {
      repository.logAudit(
        actor = _currentUser.value,
        workshopId = order.workshopId,
        action = "EXCLUIR_OS",
        module = "ORDENS_SERVICO",
        targetLabel = "OS #${order.orderNumber}",
        details = "Ordem de serviço excluída."
      )
      repository.deleteServiceOrder(order)
      showMessage("OS #${order.orderNumber} excluída.")
    }
  }

  fun saveTransaction(tx: FinancialTransactionEntity) = withWorkshop { wid ->
    viewModelScope.launch {
      repository.saveTransaction(wid, tx)
      repository.logAudit(
        actor = _currentUser.value,
        workshopId = wid,
        action = if (tx.id == 0L) "LANCAR_FINANCEIRO" else "EDITAR_FINANCEIRO",
        module = "FINANCEIRO",
        targetLabel = tx.description,
        details = "${tx.type} • ${tx.status} • R$ ${String.format(Locale.forLanguageTag("pt-BR"), "%.2f", tx.amount)}"
      )
      showMessage(if (tx.id == 0L) "Lançamento salvo." else "Lançamento atualizado.")
    }
  }

  fun deleteTransaction(tx: FinancialTransactionEntity) {
    viewModelScope.launch {
      repository.logAudit(
        actor = _currentUser.value,
        workshopId = tx.workshopId,
        action = "EXCLUIR_FINANCEIRO",
        module = "FINANCEIRO",
        targetLabel = tx.description,
        details = "${tx.type} • R$ ${String.format(Locale.forLanguageTag("pt-BR"), "%.2f", tx.amount)}"
      )
      repository.deleteTransaction(tx)
      showMessage("Lançamento removido.")
    }
  }

  fun saveAppointment(appointment: AppointmentEntity) = withWorkshop { wid ->
    viewModelScope.launch {
      repository.saveAppointment(wid, appointment)
      showMessage(if (appointment.id == 0L) "Agendamento criado." else "Agendamento atualizado.")
    }
  }

  fun deleteAppointment(appointment: AppointmentEntity) {
    viewModelScope.launch {
      repository.deleteAppointment(appointment)
      showMessage("Agendamento removido.")
    }
  }

  fun saveRescueOrder(
    order: RescueOrderEntity,
    onSaved: (RescueOrderEntity) -> Unit = {}
  ) = withWorkshop { wid ->
    viewModelScope.launch {
      val saved = repository.saveRescueOrder(wid, order)
      showMessage(if (order.id == 0L) "OS de Socorro #SOC-${saved.rescueNumber} criada." else "OS de Socorro #SOC-${saved.rescueNumber} atualizada.")
      onSaved(saved)
    }
  }

  fun deleteRescueOrder(order: RescueOrderEntity) {
    viewModelScope.launch {
      repository.deleteRescueOrder(order)
      showMessage("OS de Socorro #SOC-${order.rescueNumber} excluída.")
    }
  }

  fun saveSettings(newSettings: WorkshopSettingsEntity) {
    val wid = _activeWorkshopId.value
    viewModelScope.launch {
      if (wid != null) {
        repository.saveWorkshopSettings(wid, newSettings)
      } else {
        repository.saveThemeMode(newSettings.themeMode)
      }
      showMessage("Configurações salvas.")
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch {
      repository.saveThemeMode(mode.name)
    }
  }

  fun resetSeedData() = withWorkshop { wid ->
    viewModelScope.launch {
      repository.resetWorkshopWithSeedData(wid)
      showMessage("Dados de exemplo desta oficina restaurados.")
    }
  }

  fun clearAllData() = withWorkshop { wid ->
    viewModelScope.launch {
      repository.clearAllDataForWorkshop(wid)
      showMessage("Todos os registros desta oficina foram limpos.")
    }
  }

  fun generateBackupJson(onReady: (String) -> Unit) = withWorkshop { wid ->
    viewModelScope.launch {
      onReady(repository.buildBackupJson(wid))
    }
  }

  suspend fun getNextOrderNumber(): Int {
    val wid = _activeWorkshopId.value ?: return 1001
    return repository.nextOrderNumber(wid)
  }

  override fun onCleared() {
    desktopServer.stop()
    super.onCleared()
  }
}
