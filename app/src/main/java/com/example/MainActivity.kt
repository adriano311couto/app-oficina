package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.UserEntity
import com.example.data.model.OsStatus
import com.example.data.model.ThemeMode
import com.example.data.model.UserRole
import com.example.ui.AppTab
import com.example.ui.WorkshopViewModel
import com.example.ui.components.DesktopAccessDialog
import com.example.ui.components.GlobalAnnouncementBanner
import com.example.ui.components.LiveUpdateNoticeBanner
import com.example.ui.components.MaintenanceModeScreen
import com.example.ui.components.SubscriptionBlockedScreen
import com.example.ui.components.TrialCountdownBanner
import com.example.ui.components.WorkshopInvoiceDialog
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CustomersVehiclesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceScheduleScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MechanicsScreen
import com.example.ui.screens.PartsSearchScreen
import com.example.ui.screens.ReportsSettingsScreen
import com.example.ui.screens.ServiceOrderEditorScreen
import com.example.ui.screens.ServiceOrdersScreen
import com.example.ui.screens.admin.ForcePasswordChangeScreen
import com.example.ui.screens.admin.roleColorFor
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.AutoGestTheme
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.Slate900
import com.example.ui.theme.SteelBlue
import com.example.ui.theme.VioletWait
import com.example.util.Formatters

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val vm: WorkshopViewModel = viewModel()
      val globalSettings by vm.globalSettings.collectAsStateWithLifecycle()
      val remoteUiConfig by vm.remoteUiConfig.collectAsStateWithLifecycle()
      val themeMode = runCatching { ThemeMode.valueOf(globalSettings.themeMode) }.getOrDefault(ThemeMode.SYSTEM)

      AutoGestTheme(
        themeMode = themeMode,
        primaryColorOverride = remoteUiConfig.primaryColor,
        secondaryColorOverride = remoteUiConfig.secondaryColor
      ) {
        AutoGestRoot(vm = vm, themeMode = themeMode)
      }
    }
  }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
  AppTab.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
  AppTab.ORDERS -> if (selected) Icons.Filled.Assignment else Icons.Outlined.Assignment
  AppTab.CUSTOMERS -> if (selected) Icons.Filled.People else Icons.Outlined.People
  AppTab.MECHANICS -> if (selected) Icons.Filled.Engineering else Icons.Outlined.Engineering
  AppTab.INVENTORY -> if (selected) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2
  AppTab.SEARCH -> if (selected) Icons.Filled.Search else Icons.Outlined.Search
  AppTab.FINANCE -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
  AppTab.MORE -> if (selected) Icons.Filled.MoreHoriz else Icons.Outlined.MoreHoriz
}

@Composable
private fun AutoGestRoot(vm: WorkshopViewModel, themeMode: ThemeMode) {
  val isAuthReady by vm.isAuthReady.collectAsStateWithLifecycle()
  val currentUser by vm.currentUser.collectAsStateWithLifecycle()
  val activeWorkshopId by vm.activeWorkshopId.collectAsStateWithLifecycle()
  val isAuthenticating by vm.isAuthenticating.collectAsStateWithLifecycle()
  val loginError by vm.loginError.collectAsStateWithLifecycle()
  val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()
  val remoteUiConfig by vm.remoteUiConfig.collectAsStateWithLifecycle()
  val remoteUiSyncStatus by vm.remoteUiSyncStatus.collectAsStateWithLifecycle()
  val isPublishingUiUpdate by vm.isPublishingUiUpdate.collectAsStateWithLifecycle()
  val liveUpdateBanner by vm.liveUpdateBanner.collectAsStateWithLifecycle()

  if (!isAuthReady) {
    Surface(modifier = Modifier.fillMaxSize(), color = Slate900) {
      Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Image(
          painter = painterResource(R.drawable.img_workshop_logo),
          contentDescription = "AutoGest",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(18.dp))
        )
        Spacer(Modifier.height(16.dp))
        CircularProgressIndicator(color = RacingOrange)
      }
    }
    return
  }

  val user = currentUser
  if (user == null) {
    LoginScreen(
      isLoading = isAuthenticating,
      errorMessage = loginError,
      onLogin = vm::login,
      onClearError = vm::clearLoginError,
      onRequestRecovery = vm::requestPasswordRecovery,
      onConfirmRecovery = vm::confirmPasswordRecovery,
      onCancelRecovery = vm::clearRecoveryChallenge,
      onRegisterTrial = vm::registerTrial,
      remoteUiConfig = remoteUiConfig,
      liveUpdateBanner = liveUpdateBanner,
      onDismissLiveUpdate = vm::dismissLiveUpdateBanner
    )
    return
  }

  if (user.mustChangePassword) {
    ForcePasswordChangeScreen(
      user = user,
      onChangePassword = vm::changeOwnPassword,
      onLogout = vm::logout
    )
    return
  }

  if (remoteUiConfig.maintenanceMode && user.role != UserRole.SUPER_ADMIN.name) {
    MaintenanceModeScreen(
      config = remoteUiConfig,
      onLogout = vm::logout
    )
    return
  }

  if (user.role == UserRole.SUPER_ADMIN.name && activeWorkshopId == null) {
    val workshops by vm.allWorkshops.collectAsStateWithLifecycle()
    val users by vm.allUsers.collectAsStateWithLifecycle()
    val teams by vm.allTeams.collectAsStateWithLifecycle()
    val approvals by vm.allApprovalRequests.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val allOrdersFull by vm.allOrdersFullGlobal.collectAsStateWithLifecycle()
    val allCustomers by vm.allCustomersGlobal.collectAsStateWithLifecycle()
    val allVehicles by vm.allVehiclesGlobal.collectAsStateWithLifecycle()
    val allParts by vm.allPartsGlobal.collectAsStateWithLifecycle()
    val allStockMovements by vm.allStockMovementsGlobal.collectAsStateWithLifecycle()
    val allMechanics by vm.allMechanicsGlobal.collectAsStateWithLifecycle()
    val allTransactions by vm.allTransactionsGlobal.collectAsStateWithLifecycle()
    val trustedNowMs by vm.trustedNowMs.collectAsStateWithLifecycle()
    val globalSettings by vm.globalSettings.collectAsStateWithLifecycle()
    val desktopServerState by vm.desktopServerState.collectAsStateWithLifecycle()
    val desktopSyncState by vm.desktopSyncState.collectAsStateWithLifecycle()

    AdminDashboardScreen(
      currentUser = user,
      workshops = workshops,
      users = users,
      teams = teams,
      approvals = approvals,
      auditLogs = auditLogs,
      allOrdersFull = allOrdersFull,
      allCustomers = allCustomers,
      allVehicles = allVehicles,
      allParts = allParts,
      allStockMovements = allStockMovements,
      allMechanics = allMechanics,
      allTransactions = allTransactions,
      themeMode = themeMode,
      snackbarMessage = snackbarMessage,
      onConsumeMessage = vm::clearMessage,
      onToggleTheme = vm::setThemeMode,
      onEnterWorkshop = vm::enterWorkshopAsAdmin,
      onSaveWorkshop = { vm.saveWorkshop(it) },
      onToggleWorkshopActive = vm::toggleWorkshopActive,
      onRenewWorkshop = vm::renewWorkshopSubscription,
      onExpireWorkshop = vm::expireWorkshopNow,
      onDeleteWorkshop = vm::deleteWorkshop,
      onSaveUser = { req, onResult ->
        vm.saveUser(
          existingId = req.existingId,
          workshopId = req.workshopId,
          fullName = req.fullName,
          username = req.username,
          email = req.email,
          phone = req.phone,
          role = req.role,
          active = req.active,
          newPassword = req.newPassword,
          cpf = req.cpf,
          employeeCode = req.employeeCode,
          jobTitle = req.jobTitle,
          teamId = req.teamId,
          mustChangePassword = req.mustChangePassword,
          maxDiscountPercent = req.maxDiscountPercent,
          canViewFinancials = req.canViewFinancials,
          permissionsJson = req.permissionsJson,
          onResult = onResult
        )
      },
      onToggleUserActive = vm::toggleUserActive,
      onDisconnectUserDevices = vm::disconnectUserDevices,
      onResetUserTempPassword = vm::resetUserToTempPassword,
      onDeleteUser = vm::deleteUser,
      onSaveTeam = { vm.saveTeam(it) },
      onAssignUserToTeam = vm::assignUserToTeam,
      onDeleteTeam = vm::deleteTeam,
      onCreateApprovalRequest = vm::createApprovalRequest,
      onReviewApprovalRequest = vm::reviewApprovalRequest,
      onRequestGlobalBackup = vm::generateGlobalBackupJson,
      trustedNowMs = trustedNowMs,
      platformAdminWhatsapp = globalSettings.platformAdminWhatsapp,
      onSavePlatformWhatsapp = vm::savePlatformAdminWhatsapp,
      onActivateContract = vm::activateContract,
      onExtendTrial = vm::extendTrial,
      onBlockWorkshopNow = vm::blockWorkshopNow,
      onUnblockWorkshop = vm::unblockWorkshop,
      remoteUiConfig = remoteUiConfig,
      remoteUiSyncStatus = remoteUiSyncStatus,
      isPublishingUiUpdate = isPublishingUiUpdate,
      liveUpdateBanner = liveUpdateBanner,
      onDismissLiveUpdate = vm::dismissLiveUpdateBanner,
      onPublishUiConfig = vm::publishRemoteUiConfig,
      desktopServerState = desktopServerState,
      onStartDesktopServer = vm::startDesktopServer,
      onStopDesktopServer = vm::stopDesktopServer,
      onRefreshDesktopIp = vm::refreshDesktopServerIp,
      onRevokeDesktopSessions = vm::revokeDesktopSessions,
      desktopSyncState = desktopSyncState,
      onUpdateSyncUrl = vm::updateDesktopSyncUrl,
      onTestSyncConnection = vm::testDesktopSyncConnection,
      onLoginSyncServer = vm::loginDesktopSyncServer,
      onRunSyncNow = vm::runDesktopSyncNow,
      onDisconnectSync = vm::disconnectDesktopSync,
      onLogout = vm::logout
    )
    return
  }

  AutoGestWorkshopWorkspace(vm = vm, currentUser = user)
}

@Composable
private fun AutoGestWorkshopWorkspace(
  vm: WorkshopViewModel,
  currentUser: UserEntity
) {
  val isAdminViewingWorkshop by vm.isAdminViewingWorkshop.collectAsStateWithLifecycle()
  val activeWorkshop by vm.activeWorkshop.collectAsStateWithLifecycle()
  val globalSettings by vm.globalSettings.collectAsStateWithLifecycle()
  val trustedNowMs by vm.trustedNowMs.collectAsStateWithLifecycle()
  val isCheckingSubscription by vm.isCheckingSubscription.collectAsStateWithLifecycle()
  val remoteUiConfigForGate by vm.remoteUiConfig.collectAsStateWithLifecycle()
  val desktopServerState by vm.desktopServerState.collectAsStateWithLifecycle()
  val desktopSyncState by vm.desktopSyncState.collectAsStateWithLifecycle()
  var showDesktopDialog by remember { mutableStateOf(false) }

  // Real-time blocked / expired subscription gate (never deletes client data)
  val currentWs = activeWorkshop
  if (!isAdminViewingWorkshop && currentWs != null && currentWs.isBlockedOrCanceled()) {
    SubscriptionBlockedScreen(
      workshop = currentWs,
      userEmail = currentUser.email.ifBlank { currentUser.username },
      platformAdminWhatsapp = globalSettings.platformAdminWhatsapp,
      appName = remoteUiConfigForGate.appName.ifBlank { "AutoGest" },
      isChecking = isCheckingSubscription,
      onRecheckStatus = vm::recheckActiveSubscription,
      onLogout = vm::logout
    )
    return
  }
  val allowedTabs by vm.allowedTabs.collectAsStateWithLifecycle()
  val currentTab by vm.currentTab.collectAsStateWithLifecycle()
  val customers by vm.customers.collectAsStateWithLifecycle()
  val vehicles by vm.vehicles.collectAsStateWithLifecycle()
  val mechanics by vm.mechanics.collectAsStateWithLifecycle()
  val parts by vm.parts.collectAsStateWithLifecycle()
  val stockMovements by vm.stockMovements.collectAsStateWithLifecycle()
  val orders by vm.serviceOrders.collectAsStateWithLifecycle()
  val rescueOrders by vm.rescueOrders.collectAsStateWithLifecycle()
  val transactions by vm.transactions.collectAsStateWithLifecycle()
  val appointments by vm.appointments.collectAsStateWithLifecycle()
  val settings by vm.settings.collectAsStateWithLifecycle()
  val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()
  val remoteUiConfig by vm.remoteUiConfig.collectAsStateWithLifecycle()
  val liveUpdateBanner by vm.liveUpdateBanner.collectAsStateWithLifecycle()

  val isCreatingOrder by vm.isCreatingOrder.collectAsStateWithLifecycle()
  val editingOrderId by vm.editingOrderId.collectAsStateWithLifecycle()
  val createOrderInitialStatus by vm.createOrderInitialStatus.collectAsStateWithLifecycle()
  val openNewCustomerDialog by vm.openNewCustomerDialog.collectAsStateWithLifecycle()
  val ordersStatusFilter by vm.ordersStatusFilter.collectAsStateWithLifecycle()
  val ordersMechanicFilter by vm.ordersMechanicFilter.collectAsStateWithLifecycle()
  val inventoryLowStockOnly by vm.inventoryLowStockOnly.collectAsStateWithLifecycle()
  val financeSubTab by vm.financeSubTab.collectAsStateWithLifecycle()
  val moreSubTab by vm.moreSubTab.collectAsStateWithLifecycle()

  // Ensure Back button returns Super Admin from workshop view to Admin Panel
  if (isAdminViewingWorkshop && !isCreatingOrder && editingOrderId == null) {
    BackHandler { vm.returnToAdminPanel() }
  }

  var showInvoiceDialog by remember { mutableStateOf(false) }
  var nextOsNumber by remember { mutableIntStateOf(1001) }
  LaunchedEffect(isCreatingOrder, editingOrderId, activeWorkshop?.id) {
    if (isCreatingOrder) {
      nextOsNumber = vm.getNextOrderNumber()
    }
  }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(snackbarMessage) {
    snackbarMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      vm.clearMessage()
    }
  }

  if (isCreatingOrder || editingOrderId != null) {
    val existing = editingOrderId?.let { id -> orders.firstOrNull { it.order.id == id } }
    ServiceOrderEditorScreen(
      existingOrder = existing,
      initialStatus = createOrderInitialStatus,
      suggestedOrderNumber = existing?.order?.orderNumber ?: nextOsNumber,
      customers = customers,
      vehicles = vehicles,
      mechanics = mechanics,
      parts = parts,
      settings = settings,
      onSave = { entity, items, autoDeduct, launchRev ->
        vm.saveServiceOrder(entity, items, autoDeduct, launchRev) {
          vm.closeOsEditor()
        }
      },
      onQuickCreateCustomerAndVehicle = { c, v, done ->
        vm.saveCustomer(c) { cid ->
          vm.saveVehicle(v.copy(customerId = cid)) { vid ->
            done(cid, vid)
          }
        }
      },
      onQuickCreateMechanic = { mech, done ->
        vm.saveMechanic(mech) { mid -> done(mid) }
      },
      onPhotosChanged = { uris ->
        existing?.let { vm.saveOrderPhotos(it.order.id, uris) }
      },
      onClose = { vm.closeOsEditor() }
    )
    return
  }

  val effectiveTab = if (currentTab in allowedTabs) currentTab else allowedTabs.firstOrNull() ?: AppTab.DASHBOARD
  val roleEnum = UserRole.fromRaw(currentUser.role)
  val roleColor = roleColorFor(roleEnum)
  val drawerState = rememberDrawerState(DrawerValue.Closed)
  val scope = rememberCoroutineScope()

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 840.dp
    val isMedium = maxWidth in 600.dp..839.dp
    val isCompact = maxWidth < 600.dp

    val workspaceContent: @Composable (Modifier) -> Unit = { mod ->
      Scaffold(
        modifier = mod,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.statusBars,
        bottomBar = {
          if (isCompact) {
            CompactDynamicBottomBar(
              tabs = allowedTabs,
              currentTab = effectiveTab,
              onSelectTab = vm::selectTab
            )
          }
        }
      ) { innerPadding ->
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        ) {
          // Multi-tenant Session Header Bar
          Surface(
            color = if (isAdminViewingWorkshop) VioletWait.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            tonalElevation = 1.dp
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              if (!isExpanded) {
                IconButton(
                  onClick = { scope.launch { drawerState.open() } },
                  modifier = Modifier.testTag("workspace_drawer_button")
                ) {
                  Icon(
                    Icons.Filled.Menu,
                    contentDescription = "Abrir menu de navegação",
                    tint = MaterialTheme.colorScheme.onSurface
                  )
                }
              }
              if (isAdminViewingWorkshop) {
                TextButton(
                  onClick = vm::returnToAdminPanel,
                  modifier = Modifier.testTag("back_to_admin_button")
                ) {
                  Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar ao Painel Admin",
                    tint = VioletWait,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(Modifier.width(4.dp))
                  Text("Admin", color = VioletWait, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
              } else {
                Icon(
                  Icons.Filled.Store,
                  contentDescription = null,
                  tint = RacingOrange,
                  modifier = Modifier.padding(start = 4.dp, end = 6.dp).size(16.dp)
                )
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = activeWorkshop?.tradeName ?: settings.tradeName,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(
                    text = currentUser.fullName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Surface(color = roleColor.copy(alpha = 0.16f), shape = RoundedCornerShape(4.dp)) {
                    Text(
                      text = if (isAdminViewingWorkshop) "Modo Admin" else roleEnum.shortLabel,
                      color = roleColor,
                      fontSize = 9.5.sp,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                  }
                }
              }

              IconButton(
                onClick = { showDesktopDialog = true },
                modifier = Modifier.testTag("workspace_desktop_access_button")
              ) {
                Icon(
                  imageVector = Icons.Filled.Computer,
                  contentDescription = "Acesso Desktop (Navegador)",
                  tint = if (desktopServerState.isRunning) EmeraldOk else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(20.dp)
                )
              }

              IconButton(
                onClick = vm::logout,
                modifier = Modifier.testTag("workspace_logout_button")
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Logout,
                  contentDescription = "Sair da conta",
                  tint = RubyCrit,
                  modifier = Modifier.size(20.dp)
                )
              }
            }
          }

          LiveUpdateNoticeBanner(
            message = liveUpdateBanner,
            onDismiss = vm::dismissLiveUpdateBanner
          )
          GlobalAnnouncementBanner(config = remoteUiConfig)

          // 7-day Trial Countdown Banner (clients only; Admin manages trials in dedicated tab)
          activeWorkshop?.let { ws ->
            if (!isAdminViewingWorkshop && ws.isTrial()) {
              TrialCountdownBanner(
                workshop = ws,
                trustedNowMs = trustedNowMs,
                platformAdminWhatsapp = globalSettings.platformAdminWhatsapp,
                appName = remoteUiConfig.appName.ifBlank { "AutoGest" }
              )
            }
          }

          // Subscription Countdown Banner (R$ 80/month, renewal strictly by Admin)
          if ((remoteUiConfig.showWorkshopBadge || isAdminViewingWorkshop) && activeWorkshop?.isTrial() != true) {
            activeWorkshop?.let { ws ->
              val expired = ws.isSubscriptionExpired()
              val days = ws.daysUntilDue()
              val barColor = when {
                expired -> RubyCrit
                days <= 7L -> AmberWarn
                else -> EmeraldOk
              }
              Surface(
                color = barColor.copy(alpha = 0.12f),
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { showInvoiceDialog = true }
                  .testTag("workspace_invoice_banner")
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                  ) {
                    Icon(
                      Icons.Filled.ReceiptLong,
                      contentDescription = null,
                      tint = barColor,
                      modifier = Modifier.size(15.dp)
                    )
                    Text(
                      text = "${Formatters.brl(ws.monthlyFee)}/mês • ${ws.subscriptionStatusLabel()}",
                      color = barColor,
                      fontSize = 11.5.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                  Text(
                    text = if (isAdminViewingWorkshop) "Nota / Renovar" else "Ver Nota",
                    color = barColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black
                  )
                }
              }
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Crossfade(targetState = effectiveTab, label = "main_tab_crossfade") { tab ->
              when (tab) {
                AppTab.DASHBOARD -> DashboardScreen(
                  settings = settings,
                  serviceOrders = orders,
                  parts = parts,
                  appointments = appointments,
                  onNewOs = { vm.openNewOs(OsStatus.EM_EXECUCAO) },
                  onNewCustomer = { vm.triggerNewCustomer() },
                  onNewQuickQuote = { vm.openNewOs(OsStatus.ORCAMENTO) },
                  onOpenOrdersWithFilter = { vm.jumpToOrdersWithFilter(it) },
                  onOpenOrder = { vm.openEditOs(it) },
                  onOpenLowStock = { vm.jumpToLowStockParts() },
                  onOpenSchedule = { vm.jumpToSchedule() },
                  onToggleTheme = { vm.setThemeMode(it) }
                )
                AppTab.ORDERS -> ServiceOrdersScreen(
                  orders = orders,
                  rescueOrders = rescueOrders,
                  customers = customers,
                  vehicles = vehicles,
                  parts = parts,
                  mechanics = mechanics,
                  settings = settings,
                  selectedStatus = ordersStatusFilter,
                  selectedMechanicId = ordersMechanicFilter,
                  onSelectStatus = vm::setOrdersStatusFilter,
                  onSelectMechanic = vm::setOrdersMechanicFilter,
                  onNewOs = { vm.openNewOs(OsStatus.ORCAMENTO) },
                  onEditOs = vm::openEditOs,
                  onQuickStatusChange = vm::updateOrderStatus,
                  onDeleteOs = vm::deleteServiceOrder,
                  onSaveRescueOrder = vm::saveRescueOrder,
                  onDeleteRescueOrder = vm::deleteRescueOrder
                )
                AppTab.CUSTOMERS -> CustomersVehiclesScreen(
                  customers = customers,
                  vehicles = vehicles,
                  serviceOrders = orders,
                  settings = settings,
                  autoOpenNewCustomer = openNewCustomerDialog,
                  onConsumeNewCustomer = vm::consumeNewCustomerTrigger,
                  onSaveCustomer = { vm.saveCustomer(it) },
                  onDeleteCustomer = vm::deleteCustomer,
                  onSaveVehicle = { vm.saveVehicle(it) },
                  onDeleteVehicle = vm::deleteVehicle,
                  onOpenOrder = vm::openEditOs
                )
                AppTab.MECHANICS -> MechanicsScreen(
                  mechanics = mechanics,
                  serviceOrders = orders,
                  settings = settings,
                  onSaveMechanic = { vm.saveMechanic(it) },
                  onDeleteMechanic = vm::deleteMechanic,
                  onViewMechanicOrders = vm::jumpToOrdersForMechanic,
                  onOpenOrder = vm::openEditOs
                )
                AppTab.INVENTORY -> InventoryScreen(
                  parts = parts,
                  movements = stockMovements,
                  lowStockOnly = inventoryLowStockOnly,
                  onToggleLowStock = vm::setInventoryLowStockOnly,
                  onSavePart = vm::savePart,
                  onDeletePart = vm::deletePart,
                  onMoveStock = vm::moveStock
                )
                AppTab.SEARCH -> PartsSearchScreen(
                  vehicles = vehicles,
                  canImportToInventory = AppTab.INVENTORY in allowedTabs,
                  onImportPart = vm::savePart
                )
                AppTab.FINANCE -> FinanceScheduleScreen(
                  subTab = financeSubTab,
                  onSelectSubTab = vm::setFinanceSubTab,
                  transactions = transactions,
                  appointments = appointments,
                  customers = customers,
                  vehicles = vehicles,
                  onSaveTransaction = vm::saveTransaction,
                  onDeleteTransaction = vm::deleteTransaction,
                  onSaveAppointment = vm::saveAppointment,
                  onDeleteAppointment = vm::deleteAppointment
                )
                AppTab.MORE -> ReportsSettingsScreen(
                  subTab = moreSubTab,
                  onSelectSubTab = vm::setMoreSubTab,
                  orders = orders,
                  customers = customers,
                  vehicles = vehicles,
                  settings = settings,
                  onSaveSettings = vm::saveSettings,
                  onExportBackup = vm::generateBackupJson,
                  onResetSeed = vm::resetSeedData,
                  onClearAll = vm::clearAllData
                )
              }
            }
          }
        }
      }
    }

    if (isExpanded) {
      // Persistent Sidebar Navigation (Desktop / Tablet landscape >= 840.dp)
      Row(modifier = Modifier.fillMaxSize()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          tonalElevation = 2.dp,
          modifier = Modifier
            .width(244.dp)
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
              Image(
                painter = painterResource(R.drawable.img_workshop_logo),
                contentDescription = remoteUiConfig.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(38.dp)
                  .clip(RoundedCornerShape(10.dp))
              )
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = activeWorkshop?.tradeName ?: settings.tradeName,
                  fontWeight = FontWeight.Black,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  style = MaterialTheme.typography.titleSmall
                )
                Surface(color = roleColor.copy(alpha = 0.16f), shape = RoundedCornerShape(4.dp)) {
                  Text(
                    text = if (isAdminViewingWorkshop) "Modo Admin" else roleEnum.shortLabel,
                    color = roleColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
                }
              }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            Column(
              modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              allowedTabs.forEach { tab ->
                val selected = effectiveTab == tab
                Surface(
                  color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable { vm.selectTab(tab) }
                    .testTag("workspace_sidebar_${tab.route}")
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Icon(
                      imageVector = tabIcon(tab, selected),
                      contentDescription = tab.label,
                      tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(20.dp)
                    )
                    Text(
                      text = tab.label,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
                      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
              }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            if (isAdminViewingWorkshop) {
              TextButton(
                onClick = vm::returnToAdminPanel,
                modifier = Modifier.fillMaxWidth().height(48.dp)
              ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = VioletWait, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Voltar ao Admin", color = VioletWait, fontWeight = FontWeight.Bold)
              }
            }
            TextButton(
              onClick = vm::logout,
              modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
              Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = RubyCrit, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Sair da conta", color = RubyCrit, fontWeight = FontWeight.Bold)
            }
          }
        }
        workspaceContent(Modifier.weight(1f).fillMaxHeight())
      }
    } else {
      // Adaptive Drawer + BottomBar (Compact <600dp) or scrollable NavigationRail (Medium 600–839dp)
      ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
          ModalDrawerSheet(modifier = Modifier.width(276.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(16.dp)
            ) {
              Image(
                painter = painterResource(R.drawable.img_workshop_logo),
                contentDescription = remoteUiConfig.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
              )
              Spacer(Modifier.width(10.dp))
              Column {
                Text(
                  text = activeWorkshop?.tradeName ?: settings.tradeName,
                  fontWeight = FontWeight.Black,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${currentUser.fullName} • ${if (isAdminViewingWorkshop) "Modo Admin" else roleEnum.shortLabel}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))
            Column(
              modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
            ) {
              allowedTabs.forEach { tab ->
                val selected = effectiveTab == tab
                NavigationDrawerItem(
                  label = { Text(tab.label) },
                  selected = selected,
                  onClick = {
                    vm.selectTab(tab)
                    scope.launch { drawerState.close() }
                  },
                  icon = { Icon(tabIcon(tab, selected), contentDescription = null) },
                  modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .testTag("workspace_drawer_${tab.route}")
                )
              }
            }
            HorizontalDivider()
            NavigationDrawerItem(
              label = { Text("Sair da conta", color = RubyCrit) },
              selected = false,
              onClick = {
                scope.launch { drawerState.close() }
                vm.logout()
              },
              icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = RubyCrit) },
              modifier = Modifier.padding(12.dp)
            )
          }
        }
      ) {
        if (isMedium) {
          Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail(
              modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
              Column(
                modifier = Modifier
                  .fillMaxHeight()
                  .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                allowedTabs.forEach { tab ->
                  val selected = effectiveTab == tab
                  NavigationRailItem(
                    selected = selected,
                    onClick = { vm.selectTab(tab) },
                    icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                    label = { Text(tab.label, maxLines = 1, fontSize = 10.sp) },
                    modifier = Modifier.testTag("workspace_rail_${tab.route}")
                  )
                }
              }
            }
            workspaceContent(Modifier.weight(1f).fillMaxHeight())
          }
        } else {
          workspaceContent(Modifier.fillMaxSize())
        }
      }
    }
  }

  if (showDesktopDialog) {
    DesktopAccessDialog(
      appName = remoteUiConfig.appName.ifBlank { "AutoGest" },
      state = desktopServerState,
      syncState = desktopSyncState,
      onStartServer = vm::startDesktopServer,
      onStopServer = vm::stopDesktopServer,
      onRefreshIp = vm::refreshDesktopServerIp,
      onRevokeSessions = vm::revokeDesktopSessions,
      onUpdateSyncUrl = vm::updateDesktopSyncUrl,
      onTestSyncConnection = vm::testDesktopSyncConnection,
      onLoginSyncServer = vm::loginDesktopSyncServer,
      onRunSyncNow = vm::runDesktopSyncNow,
      onDisconnectSync = vm::disconnectDesktopSync,
      onDismiss = { showDesktopDialog = false }
    )
  }

  if (showInvoiceDialog) {
    activeWorkshop?.let { ws ->
      WorkshopInvoiceDialog(
        workshop = ws,
        isAdmin = isAdminViewingWorkshop,
        onRenew30Days = if (isAdminViewingWorkshop) { { vm.renewWorkshopSubscription(ws, 30) } } else null,
        onExpireNow = if (isAdminViewingWorkshop) { { vm.expireWorkshopNow(ws) } } else null,
        onDismiss = { showInvoiceDialog = false }
      )
    }
  }
}

@Composable
private fun CompactDynamicBottomBar(
  tabs: List<AppTab>,
  currentTab: AppTab,
  onSelectTab: (AppTab) -> Unit
) {
  Surface(
    tonalElevation = 3.dp,
    shadowElevation = 8.dp,
    color = MaterialTheme.colorScheme.surface
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
      val minTabWidth = 58.dp
      val needsScroll = tabs.size > 6 && maxWidth < (minTabWidth * tabs.size)
      val scrollState = rememberScrollState()
      Row(
        modifier = Modifier
          .then(if (needsScroll) Modifier.horizontalScroll(scrollState) else Modifier.fillMaxWidth())
          .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = if (needsScroll) Arrangement.spacedBy(2.dp) else Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
      ) {
        tabs.forEach { tab ->
          val selected = currentTab == tab
          Column(
            modifier = Modifier
              .then(if (needsScroll) Modifier.width(minTabWidth) else Modifier.weight(1f))
              .height(56.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { onSelectTab(tab) }
              .testTag("nav_${tab.route}"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
          ) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(
                  if (selected) MaterialTheme.colorScheme.primaryContainer
                  else Color.Transparent
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = tabIcon(tab, selected),
                contentDescription = tab.label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
              )
            }
            Text(
              text = tab.label,
              fontSize = if (tabs.size <= 5) 11.sp else 9.5.sp,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Clip
            )
          }
        }
      }
    }
  }
}
