package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ApprovalRequestEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.FinancialTransactionEntity
import com.example.data.local.MechanicEntity
import com.example.data.local.PartEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.StockMovementEntity
import com.example.data.local.TeamEntity
import com.example.data.local.UserEntity
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopEntity
import com.example.data.model.ApprovalStatus
import com.example.data.model.ThemeMode
import com.example.data.model.WorkshopPlans
import com.example.data.remote.AppUiConfig
import com.example.data.remote.DesktopSyncState
import com.example.data.remote.RemoteUiSyncStatus
import com.example.server.DesktopServerState
import com.example.ui.components.DesktopAccessDialog
import com.example.ui.components.GlobalAnnouncementBanner
import com.example.ui.components.LiveUpdateNoticeBanner
import com.example.ui.components.WorkshopInvoiceDialog
import com.example.ui.screens.admin.AdminApprovalsTab
import com.example.ui.screens.admin.AdminAuditTab
import com.example.ui.screens.admin.AdminExecutiveTab
import com.example.ui.screens.admin.AdminSection
import com.example.ui.screens.admin.AdminSubscriptionsTab
import com.example.ui.screens.admin.AdminSupervisionTab
import com.example.ui.screens.admin.AdminTeamsTab
import com.example.ui.screens.admin.AdminUsersTab
import com.example.ui.screens.admin.CredentialDispatchData
import com.example.ui.screens.admin.CredentialDispatchDialog
import com.example.ui.screens.admin.StatusPill
import com.example.ui.screens.admin.UserOnboardingDialog
import com.example.ui.screens.admin.UserSaveRequest
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.ui.theme.VioletWait
import com.example.util.Formatters
import kotlinx.coroutines.launch

@Composable
fun AdminDashboardScreen(
  currentUser: UserEntity,
  workshops: List<WorkshopEntity>,
  users: List<UserEntity>,
  teams: List<TeamEntity>,
  approvals: List<ApprovalRequestEntity>,
  auditLogs: List<AuditLogEntity>,
  allOrdersFull: List<ServiceOrderFull>,
  allCustomers: List<CustomerEntity>,
  allVehicles: List<VehicleEntity>,
  allParts: List<PartEntity>,
  allStockMovements: List<StockMovementEntity>,
  allMechanics: List<MechanicEntity>,
  allTransactions: List<FinancialTransactionEntity>,
  themeMode: ThemeMode,
  snackbarMessage: String?,
  onConsumeMessage: () -> Unit,
  onToggleTheme: (ThemeMode) -> Unit,
  onEnterWorkshop: (Long) -> Unit,
  onSaveWorkshop: (WorkshopEntity) -> Unit,
  onToggleWorkshopActive: (WorkshopEntity) -> Unit,
  onRenewWorkshop: (WorkshopEntity, Int) -> Unit,
  onExpireWorkshop: (WorkshopEntity) -> Unit,
  onDeleteWorkshop: (WorkshopEntity) -> Unit,
  onSaveUser: (UserSaveRequest, onResult: (Result<Long>) -> Unit) -> Unit,
  onToggleUserActive: (UserEntity) -> Unit,
  onDisconnectUserDevices: (UserEntity) -> Unit,
  onResetUserTempPassword: (UserEntity, onGenerated: (UserEntity, String) -> Unit) -> Unit,
  onDeleteUser: (UserEntity) -> Unit,
  onSaveTeam: (TeamEntity) -> Unit,
  onAssignUserToTeam: (UserEntity, Long?) -> Unit,
  onDeleteTeam: (TeamEntity) -> Unit,
  onCreateApprovalRequest: (ApprovalRequestEntity) -> Unit,
  onReviewApprovalRequest: (ApprovalRequestEntity, Boolean, String) -> Unit,
  onRequestGlobalBackup: (onReady: (String) -> Unit) -> Unit,
  trustedNowMs: Long,
  platformAdminWhatsapp: String,
  onSavePlatformWhatsapp: (String) -> Unit,
  onActivateContract: (WorkshopEntity, Long, String) -> Unit,
  onExtendTrial: (WorkshopEntity, Int) -> Unit,
  onBlockWorkshopNow: (WorkshopEntity) -> Unit,
  onUnblockWorkshop: (WorkshopEntity) -> Unit,
  remoteUiConfig: AppUiConfig,
  remoteUiSyncStatus: RemoteUiSyncStatus,
  isPublishingUiUpdate: Boolean,
  liveUpdateBanner: String?,
  onDismissLiveUpdate: () -> Unit,
  onPublishUiConfig: (AppUiConfig) -> Unit,
  desktopServerState: DesktopServerState = DesktopServerState(),
  onStartDesktopServer: () -> Unit = {},
  onStopDesktopServer: () -> Unit = {},
  onRefreshDesktopIp: () -> Unit = {},
  onRevokeDesktopSessions: () -> Unit = {},
  desktopSyncState: DesktopSyncState = DesktopSyncState(),
  onUpdateSyncUrl: (String) -> Unit = {},
  onTestSyncConnection: (String) -> Unit = {},
  onLoginSyncServer: (String, String) -> Unit = { _, _ -> },
  onRunSyncNow: () -> Unit = {},
  onDisconnectSync: () -> Unit = {},
  onLogout: () -> Unit
) {
  var selectedSection by remember { mutableStateOf(AdminSection.EXEC_DASHBOARD) }
  var workshopDialogTarget by remember { mutableStateOf<WorkshopEntity?>(null) }
  var showWorkshopDialog by remember { mutableStateOf(false) }
  var workshopToDelete by remember { mutableStateOf<WorkshopEntity?>(null) }
  var invoiceWorkshopTarget by remember { mutableStateOf<WorkshopEntity?>(null) }
  var showDesktopDialog by remember { mutableStateOf(false) }

  var userDialogTarget by remember { mutableStateOf<UserEntity?>(null) }
  var showUserDialog by remember { mutableStateOf(false) }
  var userToDelete by remember { mutableStateOf<UserEntity?>(null) }
  var credentialDispatch by remember { mutableStateOf<CredentialDispatchData?>(null) }

  val pendingApprovals = remember(approvals) {
    approvals.count { it.status == ApprovalStatus.PENDENTE.name }
  }
  val subscriptionAlerts = remember(workshops, trustedNowMs) {
    workshops.count { it.isBlockedOrCanceled() || it.isExpiringWithin48h(trustedNowMs) }
  }
  val wsMap = remember(workshops) { workshops.associateBy { it.id } }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(snackbarMessage) {
    snackbarMessage?.let {
      snackbarHostState.showSnackbar(it)
      onConsumeMessage()
    }
  }

  val isDark = when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
  }

  val drawerState = rememberDrawerState(DrawerValue.Closed)
  val scope = rememberCoroutineScope()

  val primaryBottomSections = remember {
    listOf(
      AdminSection.EXEC_DASHBOARD,
      AdminSection.USERS,
      AdminSection.SUBSCRIPTIONS,
      AdminSection.APPROVALS,
      AdminSection.BRANCHES
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isDesktop = maxWidth >= 840.dp
    val isMedium = maxWidth in 600.dp..839.dp
    val isCompact = maxWidth < 600.dp

    val mainContent: @Composable (Modifier) -> Unit = { mod ->
      Scaffold(
        modifier = mod,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.statusBars,
        bottomBar = {
          if (isCompact) {
            NavigationBar(
              modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
              primaryBottomSections.forEach { section ->
                val badgeCount = when (section) {
                  AdminSection.APPROVALS -> pendingApprovals
                  AdminSection.SUBSCRIPTIONS -> subscriptionAlerts
                  else -> 0
                }
                NavigationBarItem(
                  selected = selectedSection == section,
                  onClick = { selectedSection = section },
                  icon = {
                    if (badgeCount > 0) {
                      BadgedBox(
                        badge = {
                          Badge(
                            containerColor = if (section == AdminSection.SUBSCRIPTIONS) RubyCrit else AmberWarn
                          ) { Text("$badgeCount") }
                        }
                      ) {
                        Icon(section.icon, contentDescription = section.shortLabel)
                      }
                    } else {
                      Icon(section.icon, contentDescription = section.shortLabel)
                    }
                  },
                  label = { Text(section.shortLabel, maxLines = 1, fontSize = 10.sp) },
                  modifier = Modifier.testTag("admin_nav_${section.route}")
                )
              }
            }
          }
        },
        floatingActionButton = {
          when (selectedSection) {
            AdminSection.BRANCHES -> FloatingActionButton(
              onClick = { workshopDialogTarget = null; showWorkshopDialog = true },
              containerColor = RacingOrange,
              contentColor = Color.White,
              modifier = Modifier
                .then(if (isCompact) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                .testTag("admin_add_workshop_fab")
            ) {
              Icon(Icons.Filled.Add, contentDescription = "Nova Unidade")
            }
            AdminSection.USERS -> FloatingActionButton(
              onClick = { userDialogTarget = null; showUserDialog = true },
              containerColor = RacingOrange,
              contentColor = Color.White,
              modifier = Modifier
                .then(if (isCompact) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                .testTag("admin_add_user_fab")
            ) {
              Icon(Icons.Filled.Add, contentDescription = "Novo Usuário")
            }
            else -> {}
          }
        }
      ) { innerPadding ->
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        ) {
          // Adaptive Top Header
          Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              if (!isDesktop) {
                IconButton(
                  onClick = { scope.launch { drawerState.open() } },
                  modifier = Modifier.testTag("admin_drawer_button")
                ) {
                  Icon(Icons.Filled.Menu, contentDescription = "Abrir menu administrativo")
                }
              } else {
                Spacer(Modifier.width(4.dp))
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = selectedSection.title,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Black,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${remoteUiConfig.appName} • ${currentUser.fullName} • Produção v6",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              IconButton(
                onClick = { showDesktopDialog = true },
                modifier = Modifier.testTag("admin_desktop_access_button")
              ) {
                Icon(
                  imageVector = Icons.Filled.Computer,
                  contentDescription = "Acesso Desktop (Navegador)",
                  tint = if (desktopServerState.isRunning) EmeraldOk else MaterialTheme.colorScheme.onSurface
                )
              }
              IconButton(
                onClick = { onToggleTheme(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK) },
                modifier = Modifier.testTag("admin_theme_toggle")
              ) {
                Icon(
                  imageVector = if (isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                  contentDescription = "Alternar tema"
                )
              }
              IconButton(
                onClick = onLogout,
                modifier = Modifier.testTag("admin_logout_button")
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Logout,
                  contentDescription = "Sair da conta",
                  tint = RubyCrit
                )
              }
            }
          }

          LiveUpdateNoticeBanner(message = liveUpdateBanner, onDismiss = onDismissLiveUpdate)
          GlobalAnnouncementBanner(config = remoteUiConfig)

          Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedSection) {
              AdminSection.EXEC_DASHBOARD -> AdminExecutiveTab(
                workshops = workshops,
                users = users,
                teams = teams,
                orders = allOrdersFull,
                transactions = allTransactions,
                parts = allParts,
                approvals = approvals,
                onOpenApprovals = { selectedSection = AdminSection.APPROVALS },
                onEnterWorkshop = onEnterWorkshop,
                onViewInvoice = { invoiceWorkshopTarget = it },
                onRenewWorkshop = { onRenewWorkshop(it, 30) },
                onNewWorkshop = { workshopDialogTarget = null; showWorkshopDialog = true },
                onNewUser = { userDialogTarget = null; showUserDialog = true }
              )
              AdminSection.USERS -> AdminUsersTab(
                users = users,
                workshops = workshops,
                teams = teams,
                currentUserId = currentUser.id,
                onEditUser = { userDialogTarget = it; showUserDialog = true },
                onToggleActive = onToggleUserActive,
                onDisconnectDevices = onDisconnectUserDevices,
                onResetTempPassword = { u ->
                  onResetUserTempPassword(u) { updated, tempPass ->
                    credentialDispatch = CredentialDispatchData(
                      fullName = updated.fullName,
                      username = updated.username,
                      email = updated.email,
                      phone = updated.phone,
                      roleLabel = com.example.data.model.UserRole.fromRaw(updated.role).label,
                      workshopName = updated.workshopId?.let { wsMap[it]?.tradeName } ?: "Plataforma Global",
                      tempPassword = tempPass,
                      mustChangePassword = true
                    )
                  }
                },
                onDeleteUser = { userToDelete = it }
              )
              AdminSection.TEAMS -> AdminTeamsTab(
                teams = teams,
                users = users,
                workshops = workshops,
                onSaveTeam = onSaveTeam,
                onAssignUserToTeam = onAssignUserToTeam,
                onDeleteTeam = onDeleteTeam
              )
              AdminSection.APPROVALS -> AdminApprovalsTab(
                requests = approvals,
                workshops = workshops,
                onReview = onReviewApprovalRequest,
                onCreateManual = onCreateApprovalRequest
              )
              AdminSection.SUPERVISION -> AdminSupervisionTab(
                workshops = workshops,
                orders = allOrdersFull,
                customers = allCustomers,
                vehicles = allVehicles,
                parts = allParts,
                movements = allStockMovements,
                mechanics = allMechanics,
                transactions = allTransactions
              )
              AdminSection.BRANCHES -> AdminWorkshopsTab(
                workshops = workshops,
                users = users,
                allOrders = allOrdersFull,
                onEnterWorkshop = onEnterWorkshop,
                onViewInvoice = { invoiceWorkshopTarget = it },
                onRenewWorkshop = { onRenewWorkshop(it, 30) },
                onEditWorkshop = { workshopDialogTarget = it; showWorkshopDialog = true },
                onToggleActive = onToggleWorkshopActive,
                onDeleteWorkshop = { workshopToDelete = it }
              )
              AdminSection.SUBSCRIPTIONS -> AdminSubscriptionsTab(
                workshops = workshops,
                trustedNowMs = trustedNowMs,
                platformAdminWhatsapp = platformAdminWhatsapp,
                onSavePlatformWhatsapp = onSavePlatformWhatsapp,
                onActivateContract = onActivateContract,
                onExtendTrial = onExtendTrial,
                onBlockNow = onBlockWorkshopNow,
                onUnblock = onUnblockWorkshop
              )
              AdminSection.AUDIT -> AdminAuditTab(
                appName = remoteUiConfig.appName,
                logs = auditLogs,
                workshops = workshops,
                users = users,
                orders = allOrdersFull,
                transactions = allTransactions,
                onRequestGlobalBackup = onRequestGlobalBackup
              )
              AdminSection.INTERFACE -> AdminInterfaceTab(
                currentConfig = remoteUiConfig,
                syncStatus = remoteUiSyncStatus,
                isPublishing = isPublishingUiUpdate,
                onPublishConfig = onPublishUiConfig
              )
            }
          }
        }
      }
    }

    if (isDesktop) {
      Row(modifier = Modifier.fillMaxSize()) {
        // Persistent Desktop / Tablet Sidebar
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          tonalElevation = 2.dp,
          modifier = Modifier
            .width(252.dp)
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
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
              Image(
                painter = painterResource(R.drawable.img_workshop_logo),
                contentDescription = remoteUiConfig.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
              )
              Spacer(Modifier.width(10.dp))
              Column {
                Text(remoteUiConfig.appName, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                StatusPill("Painel Diretoria", VioletWait)
              }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            Column(
              modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              AdminSection.entries.forEach { section ->
                val selected = selectedSection == section
                Surface(
                  color = if (selected) RacingOrange.copy(alpha = 0.14f) else Color.Transparent,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable { selectedSection = section }
                    .testTag("sidebar_${section.route}")
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                      Icon(
                        section.icon,
                        contentDescription = null,
                        tint = if (selected) RacingOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                      )
                      Text(
                        section.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
                        color = if (selected) RacingOrange else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                    if (section == AdminSection.APPROVALS && pendingApprovals > 0) {
                      Badge(containerColor = AmberWarn) { Text("$pendingApprovals") }
                    } else if (section == AdminSection.SUBSCRIPTIONS && subscriptionAlerts > 0) {
                      Badge(containerColor = RubyCrit) { Text("$subscriptionAlerts") }
                    }
                  }
                }
              }
            }
            HorizontalDivider()
            Text(
              "Dados em produção protegidos • v6",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )
          }
        }
        mainContent(Modifier.weight(1f).fillMaxHeight())
      }
    } else {
      ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
          ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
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
                Text("${remoteUiConfig.appName} Admin", fontWeight = FontWeight.Black)
                Text(currentUser.fullName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
            HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
              AdminSection.entries.forEach { section ->
                val badgeCount = when (section) {
                  AdminSection.APPROVALS -> pendingApprovals
                  AdminSection.SUBSCRIPTIONS -> subscriptionAlerts
                  else -> 0
                }
                NavigationDrawerItem(
                  label = { Text(section.title) },
                  selected = selectedSection == section,
                  onClick = {
                    selectedSection = section
                    scope.launch { drawerState.close() }
                  },
                  icon = { Icon(section.icon, contentDescription = null) },
                  badge = if (badgeCount > 0) {
                    {
                      Badge(
                        containerColor = if (section == AdminSection.SUBSCRIPTIONS) RubyCrit else AmberWarn
                      ) { Text("$badgeCount") }
                    }
                  } else null,
                  modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .testTag("drawer_${section.route}")
                )
              }
            }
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
                AdminSection.entries.forEach { section ->
                  val badgeCount = when (section) {
                    AdminSection.APPROVALS -> pendingApprovals
                    AdminSection.SUBSCRIPTIONS -> subscriptionAlerts
                    else -> 0
                  }
                  NavigationRailItem(
                    selected = selectedSection == section,
                    onClick = { selectedSection = section },
                    icon = {
                      if (badgeCount > 0) {
                        BadgedBox(
                          badge = {
                            Badge(
                              containerColor = if (section == AdminSection.SUBSCRIPTIONS) RubyCrit else AmberWarn
                            ) { Text("$badgeCount") }
                          }
                        ) {
                          Icon(section.icon, contentDescription = section.shortLabel)
                        }
                      } else {
                        Icon(section.icon, contentDescription = section.shortLabel)
                      }
                    },
                    label = { Text(section.shortLabel, maxLines = 1, fontSize = 10.sp) },
                    modifier = Modifier.testTag("rail_${section.route}")
                  )
                }
              }
            }
            mainContent(Modifier.weight(1f).fillMaxHeight())
          }
        } else {
          mainContent(Modifier.fillMaxSize())
        }
      }
    }
  }

  if (showWorkshopDialog) {
    WorkshopFormDialog(
      existing = workshopDialogTarget,
      onDismiss = { showWorkshopDialog = false },
      onSave = { ws ->
        onSaveWorkshop(ws)
        showWorkshopDialog = false
      }
    )
  }

  if (showUserDialog) {
    UserOnboardingDialog(
      existing = userDialogTarget,
      workshops = workshops,
      teams = teams,
      onDismiss = { showUserDialog = false },
      onSave = { req, onError ->
        onSaveUser(req) { res ->
          res.onSuccess {
            showUserDialog = false
            if (req.newPassword.isNotBlank()) {
              credentialDispatch = CredentialDispatchData(
                fullName = req.fullName,
                username = req.username,
                email = req.email,
                phone = req.phone,
                roleLabel = req.role.label,
                workshopName = req.workshopId?.let { wsMap[it]?.tradeName } ?: "Plataforma Global",
                tempPassword = req.newPassword,
                mustChangePassword = req.mustChangePassword
              )
            }
          }.onFailure { onError(it.message ?: "Erro ao salvar usuário.") }
        }
      }
    )
  }

  credentialDispatch?.let { data ->
    CredentialDispatchDialog(
      appName = remoteUiConfig.appName,
      data = data,
      onDismiss = { credentialDispatch = null }
    )
  }

  workshopToDelete?.let { ws ->
    AlertDialog(
      onDismissRequest = { workshopToDelete = null },
      title = { Text("Excluir Unidade?") },
      text = {
        Text("Todos os clientes, veículos, OS, estoque, financeiro e logins vinculados a \"${ws.tradeName}\" serão removidos.")
      },
      confirmButton = {
        Button(
          onClick = { onDeleteWorkshop(ws); workshopToDelete = null },
          colors = ButtonDefaults.buttonColors(containerColor = RubyCrit)
        ) { Text("Excluir Tudo") }
      },
      dismissButton = { TextButton(onClick = { workshopToDelete = null }) { Text("Cancelar") } }
    )
  }

  userToDelete?.let { u ->
    AlertDialog(
      onDismissRequest = { userToDelete = null },
      title = { Text("Excluir Usuário?") },
      text = { Text("Deseja remover o acesso de \"${u.fullName}\" (@${u.username})?") },
      confirmButton = {
        Button(
          onClick = { onDeleteUser(u); userToDelete = null },
          colors = ButtonDefaults.buttonColors(containerColor = RubyCrit)
        ) { Text("Excluir") }
      },
      dismissButton = { TextButton(onClick = { userToDelete = null }) { Text("Cancelar") } }
    )
  }

  if (showDesktopDialog) {
    DesktopAccessDialog(
      appName = remoteUiConfig.appName.ifBlank { "AutoGest" },
      state = desktopServerState,
      syncState = desktopSyncState,
      onStartServer = onStartDesktopServer,
      onStopServer = onStopDesktopServer,
      onRefreshIp = onRefreshDesktopIp,
      onRevokeSessions = onRevokeDesktopSessions,
      onUpdateSyncUrl = onUpdateSyncUrl,
      onTestSyncConnection = onTestSyncConnection,
      onLoginSyncServer = onLoginSyncServer,
      onRunSyncNow = onRunSyncNow,
      onDisconnectSync = onDisconnectSync,
      onDismiss = { showDesktopDialog = false }
    )
  }

  invoiceWorkshopTarget?.let { target ->
    val live = workshops.firstOrNull { it.id == target.id } ?: target
    WorkshopInvoiceDialog(
      workshop = live,
      isAdmin = true,
      onRenew30Days = { onRenewWorkshop(live, 30) },
      onExpireNow = { onExpireWorkshop(live) },
      onDismiss = { invoiceWorkshopTarget = null }
    )
  }
}

@Composable
private fun AdminWorkshopsTab(
  workshops: List<WorkshopEntity>,
  users: List<UserEntity>,
  allOrders: List<ServiceOrderFull>,
  onEnterWorkshop: (Long) -> Unit,
  onViewInvoice: (WorkshopEntity) -> Unit,
  onRenewWorkshop: (WorkshopEntity) -> Unit,
  onEditWorkshop: (WorkshopEntity) -> Unit,
  onToggleActive: (WorkshopEntity) -> Unit,
  onDeleteWorkshop: (WorkshopEntity) -> Unit
) {
  var query by remember { mutableStateOf("") }
  var filterMode by remember { mutableIntStateOf(0) }

  val filtered = workshops.filter { ws ->
    val matchesFilter = when (filterMode) {
      1 -> ws.active && !ws.isSubscriptionExpired()
      2 -> !ws.active || ws.isSubscriptionExpired()
      else -> true
    }
    val q = query.trim().lowercase()
    val matchesQuery = q.isEmpty() ||
      ws.tradeName.lowercase().contains(q) ||
      ws.cnpj.lowercase().contains(q) ||
      ws.address.lowercase().contains(q)
    matchesFilter && matchesQuery
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Buscar por nome, CNPJ ou cidade...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = filterMode == 0, onClick = { filterMode = 0 }, label = { Text("Todas (${workshops.size})") })
        FilterChip(selected = filterMode == 1, onClick = { filterMode = 1 }, label = { Text("Em dia") })
        FilterChip(selected = filterMode == 2, onClick = { filterMode = 2 }, label = { Text("Vencidas/Susp.") })
      }
    }

    LazyColumn(
      contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize()
    ) {
      items(filtered, key = { it.id }) { ws ->
        val empCount = users.count { it.workshopId == ws.id }
        val osCount = allOrders.count { it.order.workshopId == ws.id }
        val expired = ws.isSubscriptionExpired()
        val dueColor = when {
          expired -> RubyCrit
          ws.daysUntilDue() <= 7L -> AmberWarn
          else -> EmeraldOk
        }

        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, if (expired) RubyCrit.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(ws.tradeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  StatusPill(if (ws.isHeadquarters) "Matriz" else "Filial", if (ws.isHeadquarters) VioletWait else SteelBlue)
                }
                if (ws.cnpj.isNotBlank()) {
                  Text("CNPJ: ${ws.cnpj}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
              StatusPill(
                if (!ws.active) "Suspensa" else if (expired) "Vencida" else "Ativa",
                if (!ws.active || expired) RubyCrit else EmeraldOk
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              StatusPill("${ws.invoiceCode()} • ${Formatters.brl(ws.monthlyFee)}", VioletWait)
              StatusPill(ws.subscriptionStatusLabel(), dueColor)
            }
            Text(
              "Vence: ${Formatters.date(ws.subscriptionDueDate)} • Plano ${ws.plan} • $empCount usuários • $osCount OS",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider()
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row {
                TextButton(onClick = { onViewInvoice(ws) }) {
                  Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Nota")
                }
                TextButton(onClick = { onRenewWorkshop(ws) }) {
                  Icon(Icons.Filled.Autorenew, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("+30d", color = EmeraldOk, fontWeight = FontWeight.Bold)
                }
              }
              Row {
                IconButton(onClick = { onEnterWorkshop(ws.id) }) {
                  Icon(Icons.AutoMirrored.Filled.Login, contentDescription = "Entrar na unidade", tint = SteelBlue)
                }
                IconButton(onClick = { onToggleActive(ws) }) {
                  Icon(
                    if (ws.active) Icons.Filled.Block else Icons.Filled.CheckCircle,
                    contentDescription = if (ws.active) "Suspender unidade" else "Reativar unidade",
                    tint = if (ws.active) AmberWarn else EmeraldOk
                  )
                }
                IconButton(onClick = { onEditWorkshop(ws) }) {
                  Icon(Icons.Filled.Edit, contentDescription = "Editar unidade")
                }
                IconButton(onClick = { onDeleteWorkshop(ws) }) {
                  Icon(Icons.Filled.Delete, contentDescription = "Excluir unidade", tint = RubyCrit)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WorkshopFormDialog(
  existing: WorkshopEntity?,
  onDismiss: () -> Unit,
  onSave: (WorkshopEntity) -> Unit
) {
  var tradeName by remember { mutableStateOf(existing?.tradeName.orEmpty()) }
  var legalName by remember { mutableStateOf(existing?.legalName.orEmpty()) }
  var cnpj by remember { mutableStateOf(existing?.cnpj.orEmpty()) }
  var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
  var email by remember { mutableStateOf(existing?.email.orEmpty()) }
  var address by remember { mutableStateOf(existing?.address.orEmpty()) }
  var plan by remember { mutableStateOf(existing?.plan ?: "Profissional") }
  var laborRate by remember { mutableStateOf((existing?.defaultLaborRate ?: 160.0).toString()) }
  var warrantyDays by remember { mutableStateOf((existing?.defaultWarrantyDays ?: 90).toString()) }
  var monthlyFee by remember { mutableStateOf((existing?.monthlyFee ?: 80.0).toString()) }
  var isHeadquarters by remember { mutableStateOf(existing?.isHeadquarters ?: false) }
  var active by remember { mutableStateOf(existing?.active ?: true) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Cadastrar Nova Unidade" else "Editar Unidade / Filial") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedTextField(value = tradeName, onValueChange = { tradeName = it; error = null }, label = { Text("Nome Fantasia *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = legalName, onValueChange = { legalName = it }, label = { Text("Razão Social") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = cnpj, onValueChange = { cnpj = it }, label = { Text("CNPJ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefone / WhatsApp") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("E-mail") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Endereço / Cidade") }, modifier = Modifier.fillMaxWidth())
        Text("Plano", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          WorkshopPlans.ALL.forEach { p ->
            FilterChip(selected = plan == p, onClick = { plan = p }, label = { Text(p) })
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = laborRate, onValueChange = { laborRate = it }, label = { Text("Hora MO (R$)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
          OutlinedTextField(value = warrantyDays, onValueChange = { warrantyDays = it.filter(Char::isDigit) }, label = { Text("Garantia (dias)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = monthlyFee, onValueChange = { monthlyFee = it }, label = { Text("Mensalidade do App (R$ / mês)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Unidade Matriz")
          Switch(checked = isHeadquarters, onCheckedChange = { isHeadquarters = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Unidade Ativa")
          Switch(checked = active, onCheckedChange = { active = it })
        }
        error?.let { Text(it, color = RubyCrit, style = MaterialTheme.typography.bodySmall) }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (tradeName.isBlank()) {
            error = "Informe o nome fantasia da unidade."
            return@Button
          }
          onSave(
            (existing ?: WorkshopEntity(tradeName = "")).copy(
              tradeName = tradeName.trim(),
              legalName = legalName.trim(),
              cnpj = cnpj.trim(),
              phone = phone.trim(),
              email = email.trim(),
              address = address.trim(),
              plan = plan,
              isHeadquarters = isHeadquarters,
              active = active,
              monthlyFee = Formatters.parseDouble(monthlyFee).takeIf { it > 0 } ?: 80.0,
              defaultLaborRate = Formatters.parseDouble(laborRate).takeIf { it > 0 } ?: 160.0,
              defaultWarrantyDays = warrantyDays.toIntOrNull() ?: 90
            )
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = RacingOrange)
      ) { Text("Salvar") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
  )
}
