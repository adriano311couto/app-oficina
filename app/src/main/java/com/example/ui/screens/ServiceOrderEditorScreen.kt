package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CustomerEntity
import com.example.data.local.JsonCodec
import com.example.data.local.MechanicEntity
import com.example.data.local.PartEntity
import com.example.data.local.ServiceOrderEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.ServiceOrderItemEntity
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopSettingsEntity
import com.example.data.model.ChecklistState
import com.example.data.model.DamageMarker
import com.example.data.model.DamageType
import com.example.data.model.OsItemType
import com.example.data.model.OsStatus
import com.example.data.model.ThemeMode
import com.example.data.model.osStatusColor
import com.example.ui.components.FuelLevelGaugeSlider
import com.example.ui.components.MercosulPlateBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.VehicleDamageDiagram
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.util.ExportHelper
import com.example.util.Formatters
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceOrderEditorScreen(
  existingOrder: ServiceOrderFull?,
  initialStatus: OsStatus,
  suggestedOrderNumber: Int,
  customers: List<CustomerEntity>,
  vehicles: List<VehicleEntity>,
  mechanics: List<MechanicEntity>,
  parts: List<PartEntity>,
  settings: WorkshopSettingsEntity,
  onSave: (ServiceOrderEntity, List<ServiceOrderItemEntity>, Boolean, Boolean) -> Unit,
  onQuickCreateCustomerAndVehicle: (CustomerEntity, VehicleEntity, (Long, Long) -> Unit) -> Unit,
  onQuickCreateMechanic: (MechanicEntity, (Long) -> Unit) -> Unit,
  onPhotosChanged: (List<String>) -> Unit = {},
  onClose: () -> Unit
) {
  BackHandler { onClose() }
  val context = LocalContext.current
  val systemDark = isSystemInDarkTheme()
  val isDark = when (settings.themeMode) {
    ThemeMode.DARK.name -> true
    ThemeMode.LIGHT.name -> false
    else -> systemDark
  }

  var activeTab by remember { mutableIntStateOf(0) }
  var selectedCustomerId by remember { mutableStateOf(existingOrder?.order?.customerId ?: customers.firstOrNull()?.id ?: 0L) }
  val customerVehicles = remember(vehicles, selectedCustomerId) {
    vehicles.filter { it.customerId == selectedCustomerId }
  }
  var selectedVehicleId by remember {
    mutableStateOf(
      existingOrder?.order?.vehicleId ?: customerVehicles.firstOrNull()?.id ?: 0L
    )
  }
  var selectedMechanicId by remember {
    mutableStateOf<Long?>(existingOrder?.order?.mechanicId)
  }
  var showQuickMechanicDialog by remember { mutableStateOf(false) }
  var status by remember {
    mutableStateOf(
      existingOrder?.order?.status?.let { runCatching { OsStatus.valueOf(it) }.getOrNull() } ?: initialStatus
    )
  }
  var entryKm by remember { mutableStateOf((existingOrder?.order?.entryKm ?: customerVehicles.firstOrNull()?.currentKm ?: 0).toString()) }
  var fuelLevel by remember { mutableIntStateOf(existingOrder?.order?.fuelLevelPercent ?: 50) }
  var estimatedDaysOffset by remember { mutableIntStateOf(1) }
  var complaint by remember { mutableStateOf(existingOrder?.order?.customerComplaint.orEmpty()) }
  var diagnosis by remember { mutableStateOf(existingOrder?.order?.technicalDiagnosis.orEmpty()) }
  var notes by remember { mutableStateOf(existingOrder?.order?.notes.orEmpty()) }
  var generalDiscount by remember {
    val initialDiscount = existingOrder?.order?.generalDiscount ?: 0.0
    mutableStateOf(if (initialDiscount > 0.0) initialDiscount.toString() else "")
  }
  var warrantyDays by remember { mutableStateOf((existingOrder?.order?.warrantyDays ?: settings.defaultWarrantyDays).toString()) }
  var warrantyText by remember { mutableStateOf(existingOrder?.order?.warrantyText?.ifBlank { settings.defaultWarrantyText } ?: settings.defaultWarrantyText) }
  var excludeClientPartWarranty by remember { mutableStateOf(existingOrder?.order?.excludeClientPartWarranty ?: true) }
  var autoDeductStock by remember { mutableStateOf(true) }
  var launchRevenue by remember { mutableStateOf(true) }

  var checklist by remember { mutableStateOf(JsonCodec.decodeChecklist(existingOrder?.order?.checklistJson.orEmpty())) }
  var damages by remember { mutableStateOf(JsonCodec.decodeDamages(existingOrder?.order?.damagesJson.orEmpty())) }
  var photoUris by remember { mutableStateOf(JsonCodec.decodeStringList(existingOrder?.order?.photoUrisJson.orEmpty())) }
  var items by remember { mutableStateOf(existingOrder?.items.orEmpty()) }

  var selectedDamageType by remember { mutableStateOf(DamageType.RISCO) }
  var pendingDamagePoint by remember { mutableStateOf<Triple<Float, Float, String>?>(null) }
  var pendingDamageNote by remember { mutableStateOf("") }

  var showAddItemDialog by remember { mutableStateOf<OsItemType?>(null) }
  var showQuickClientDialog by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
  var pendingCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }
  var cameraFeedback by remember { mutableStateOf<String?>(null) }
  var cameraFeedbackIsError by remember { mutableStateOf(false) }
  var previewPhotoUri by remember { mutableStateOf<String?>(null) }

  val currentOrderNumber = existingOrder?.order?.orderNumber ?: suggestedOrderNumber

  val persistPhotosUpdate: (List<String>) -> Unit = { updated ->
    photoUris = updated
    if (existingOrder != null) {
      onPhotosChanged(updated)
    }
  }

  val removePhotoAndCleanup: (String) -> Unit = { uriStr ->
    val updated = photoUris.filterNot { it == uriStr }
    persistPhotosUpdate(updated)
    deleteLocalInspectionPhotoIfOwned(context, uriStr)
    if (previewPhotoUri == uriStr) previewPhotoUri = null
    cameraFeedback = if (existingOrder != null) {
      "Foto removida da OS #$currentOrderNumber."
    } else {
      "Foto removida do rascunho da OS."
    }
    cameraFeedbackIsError = false
  }

  val takePictureLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture()
  ) { success ->
    val savedUri = pendingCameraUriString
    val savedPath = pendingCameraFilePath
    pendingCameraUriString = null
    pendingCameraFilePath = null

    val file = savedPath?.let { File(it) }
    if (success && savedUri != null && file != null && file.exists() && file.length() > 0L) {
      val updated = photoUris + savedUri
      persistPhotosUpdate(updated)
      cameraFeedback = if (existingOrder != null) {
        "Foto capturada e salva diretamente na OS #$currentOrderNumber."
      } else {
        "Foto capturada e anexada à OS. Toque em \"Salvar OS\" para gravar."
      }
      cameraFeedbackIsError = false
    } else {
      if (file != null && file.exists() && file.length() == 0L) {
        runCatching { file.delete() }
      }
      if (success) {
        cameraFeedback = "Não foi possível gravar a foto capturada. Tente novamente."
        cameraFeedbackIsError = true
      }
    }
  }

  val launchDeviceCamera: () -> Unit = {
    runCatching {
      val (photoFile, photoUri) = createInspectionPhotoTarget(context, currentOrderNumber)
      pendingCameraFilePath = photoFile.absolutePath
      pendingCameraUriString = photoUri.toString()
      cameraFeedback = null
      takePictureLauncher.launch(photoUri)
    }.onFailure {
      pendingCameraFilePath?.let { path -> runCatching { File(path).delete() } }
      pendingCameraFilePath = null
      pendingCameraUriString = null
      cameraFeedback = "Não foi possível abrir a câmera neste dispositivo."
      cameraFeedbackIsError = true
    }
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      launchDeviceCamera()
    } else {
      cameraFeedback = "Permissão de câmera negada. Autorize o acesso nas configurações ou selecione uma foto da galeria."
      cameraFeedbackIsError = true
    }
  }

  val requestTakePhoto: () -> Unit = {
    val granted = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED
    if (granted) {
      launchDeviceCamera()
    } else {
      cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      val updated = photoUris + uri.toString()
      persistPhotosUpdate(updated)
      cameraFeedback = if (existingOrder != null) {
        "Foto da galeria salva na OS #$currentOrderNumber."
      } else {
        "Foto da galeria anexada à OS. Toque em \"Salvar OS\" para gravar."
      }
      cameraFeedbackIsError = false
    }
  }

  val itemsSubtotal = items.sumOf { it.subtotal }
  val discountVal = Formatters.parseDouble(generalDiscount)
  val total = (itemsSubtotal - discountVal).coerceAtLeast(0.0)

  val draftFullForExport: () -> ServiceOrderFull = {
    val entity = buildEntity(
      existingOrder = existingOrder,
      suggestedOrderNumber = suggestedOrderNumber,
      customerId = selectedCustomerId,
      vehicleId = selectedVehicleId,
      mechanicId = selectedMechanicId,
      status = status,
      entryKm = entryKm.toIntOrNull() ?: 0,
      fuelLevel = fuelLevel,
      estimatedDelivery = existingOrder?.order?.estimatedDelivery ?: (System.currentTimeMillis() + estimatedDaysOffset * 86_400_000L),
      complaint = complaint,
      diagnosis = diagnosis,
      checklistJson = JsonCodec.encodeChecklist(checklist),
      damagesJson = JsonCodec.encodeDamages(damages),
      photoUrisJson = JsonCodec.encodeStringList(photoUris),
      generalDiscount = discountVal,
      notes = notes,
      warrantyDays = warrantyDays.toIntOrNull() ?: settings.defaultWarrantyDays,
      warrantyText = warrantyText,
      excludeClientPartWarranty = excludeClientPartWarranty
    )
    ServiceOrderFull(
      order = entity,
      customer = customers.firstOrNull { it.id == selectedCustomerId },
      vehicle = vehicles.firstOrNull { it.id == selectedVehicleId },
      mechanic = mechanics.firstOrNull { it.id == selectedMechanicId },
      items = items
    )
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              if (existingOrder == null) "Nova OS #$suggestedOrderNumber" else "Editar OS #${existingOrder.order.orderNumber}",
              style = MaterialTheme.typography.titleMedium
            )
            Text("Total: ${Formatters.brl(total)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
          }
        },
        navigationIcon = {
          IconButton(onClick = onClose, modifier = Modifier.testTag("os_editor_back")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
          }
        },
        actions = {
          IconButton(onClick = {
            val full = draftFullForExport()
            val msg = ExportHelper.buildOsTextSummary(full, settings)
            ExportHelper.shareViaWhatsApp(context, full.customer?.phone, msg)
          }) {
            Icon(Icons.Filled.Share, contentDescription = "Enviar WhatsApp", tint = EmeraldOk)
          }
          IconButton(onClick = {
            ExportHelper.exportOsPdf(context, draftFullForExport(), settings)
          }) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = "Exportar PDF", tint = MaterialTheme.colorScheme.primary)
          }
        }
      )
    },
    bottomBar = {
      Surface(
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
          validationError?.let { errorText ->
            Text(
              errorText,
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.padding(bottom = 6.dp)
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Total Geral", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(Formatters.brl(total), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            }
            Button(
              onClick = {
                when {
                  selectedCustomerId == 0L -> validationError = "Selecione ou cadastre um cliente na aba Dados."
                  selectedVehicleId == 0L -> validationError = "Selecione ou cadastre um veículo na aba Dados."
                  else -> {
                    validationError = null
                    val entity = draftFullForExport().order
                    onSave(entity, items, autoDeductStock, launchRevenue)
                  }
                }
              },
              modifier = Modifier.height(50.dp).testTag("save_os_button")
            ) {
              Icon(Icons.Filled.Save, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text("Salvar OS")
            }
          }
        }
      }
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      val tabs = listOf("Dados", "Vistoria", "Itens", "Garantia")
      TabRow(selectedTabIndex = activeTab) {
        tabs.forEachIndexed { index, title ->
          Tab(
            selected = activeTab == index,
            onClick = { activeTab = index },
            text = { Text(title, maxLines = 1) }
          )
        }
      }

      when (activeTab) {
        0 -> DadosTab(
          customers = customers,
          vehicles = customerVehicles,
          mechanics = mechanics,
          selectedCustomerId = selectedCustomerId,
          selectedVehicleId = selectedVehicleId,
          selectedMechanicId = selectedMechanicId,
          status = status,
          isDark = isDark,
          entryKm = entryKm,
          fuelLevel = fuelLevel,
          estimatedDaysOffset = estimatedDaysOffset,
          complaint = complaint,
          diagnosis = diagnosis,
          onCustomerSelected = { cid ->
            selectedCustomerId = cid
            val firstV = vehicles.firstOrNull { it.customerId == cid }
            selectedVehicleId = firstV?.id ?: 0L
            if (firstV != null) entryKm = firstV.currentKm.toString()
          },
          onVehicleSelected = { vid ->
            selectedVehicleId = vid
            vehicles.firstOrNull { it.id == vid }?.let { entryKm = it.currentKm.toString() }
          },
          onMechanicSelected = { selectedMechanicId = it },
          onQuickNewMechanic = { showQuickMechanicDialog = true },
          onQuickNewCustomer = { showQuickClientDialog = true },
          onStatusChanged = { status = it },
          onEntryKmChanged = { entryKm = it.filter { c -> c.isDigit() } },
          onFuelChanged = { fuelLevel = it },
          onEstimatedDaysChanged = { estimatedDaysOffset = it },
          onComplaintChanged = { complaint = it },
          onDiagnosisChanged = { diagnosis = it }
        )
        1 -> VistoriaTab(
          checklist = checklist,
          onChecklistChange = { checklist = it },
          damages = damages,
          selectedDamageType = selectedDamageType,
          onSelectDamageType = { selectedDamageType = it },
          onRequestAddDamage = { x, y, zone ->
            pendingDamageNote = ""
            pendingDamagePoint = Triple(x, y, zone)
          },
          onRemoveDamage = { id -> damages = damages.filterNot { it.id == id } },
          photoUris = photoUris,
          cameraFeedback = cameraFeedback,
          cameraFeedbackIsError = cameraFeedbackIsError,
          isExistingOrder = existingOrder != null,
          onDismissCameraFeedback = { cameraFeedback = null },
          onTakePhoto = requestTakePhoto,
          onAddPhotoFromGallery = {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          onPreviewPhoto = { uri -> previewPhotoUri = uri },
          onRemovePhoto = removePhotoAndCleanup
        )
        2 -> ItensTab(
          items = items,
          assignedMechanic = mechanics.firstOrNull { it.id == selectedMechanicId },
          generalDiscount = generalDiscount,
          onGeneralDiscountChange = { generalDiscount = it },
          onAddLabor = { showAddItemDialog = OsItemType.SERVICO },
          onAddPart = { showAddItemDialog = OsItemType.PECA },
          onRemoveItem = { target -> items = items.filterNot { it === target } }
        )
        3 -> GarantiaTab(
          warrantyDays = warrantyDays,
          warrantyText = warrantyText,
          excludeClientPartWarranty = excludeClientPartWarranty,
          notes = notes,
          autoDeductStock = autoDeductStock,
          launchRevenue = launchRevenue,
          stockAlreadyDeducted = existingOrder?.order?.stockDeducted == true,
          onWarrantyDaysChange = { warrantyDays = it.filter { c -> c.isDigit() } },
          onWarrantyTextChange = { warrantyText = it },
          onExcludeToggle = { excludeClientPartWarranty = it },
          onNotesChange = { notes = it },
          onAutoDeductChange = { autoDeductStock = it },
          onLaunchRevenueChange = { launchRevenue = it }
        )
      }
    }
  }

  // Damage Note Dialog
  pendingDamagePoint?.let { (xf, yf, zone) ->
    AlertDialog(
      onDismissRequest = { pendingDamagePoint = null },
      title = { Text("Registrar Avaria • $zone") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Tipo selecionado: ${selectedDamageType.label}", style = MaterialTheme.typography.labelLarge)
          OutlinedTextField(
            value = pendingDamageNote,
            onValueChange = { pendingDamageNote = it },
            label = { Text("Descrição (ex.: risco 10cm, amassado leve)") },
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          damages = damages + DamageMarker(
            id = UUID.randomUUID().toString(),
            xFraction = xf,
            yFraction = yf,
            zoneLabel = zone,
            type = selectedDamageType,
            note = pendingDamageNote.trim()
          )
          pendingDamagePoint = null
        }) {
          Text("Marcar")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDamagePoint = null }) { Text("Cancelar") }
      }
    )
  }

  // Add Item (Service or Part) Dialog
  showAddItemDialog?.let { type ->
    AddOsItemDialog(
      type = type,
      parts = parts,
      defaultLaborRate = settings.defaultLaborRate,
      onAdd = { item ->
        items = items + item
        showAddItemDialog = null
      },
      onDismiss = { showAddItemDialog = null }
    )
  }

  // Quick Inline Customer + Vehicle Dialog
  if (showQuickClientDialog) {
    QuickCustomerVehicleDialog(
      onSave = { c, v ->
        onQuickCreateCustomerAndVehicle(c, v) { cid, vid ->
          selectedCustomerId = cid
          selectedVehicleId = vid
          entryKm = v.currentKm.toString()
          showQuickClientDialog = false
        }
      },
      onDismiss = { showQuickClientDialog = false }
    )
  }

  if (showQuickMechanicDialog) {
    MechanicFormDialog(
      existing = null,
      onSave = { mech ->
        onQuickCreateMechanic(mech) { newId ->
          selectedMechanicId = newId
          showQuickMechanicDialog = false
        }
      },
      onDismiss = { showQuickMechanicDialog = false }
    )
  }

  previewPhotoUri?.let { uriStr ->
    val idx = photoUris.indexOf(uriStr)
    AlertDialog(
      onDismissRequest = { previewPhotoUri = null },
      title = {
        Text(if (idx >= 0) "Foto ${idx + 1} de ${photoUris.size} • OS #$currentOrderNumber" else "Foto da Vistoria")
      },
      text = {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(Color.Black.copy(alpha = 0.9f)),
          contentAlignment = Alignment.Center
        ) {
          AsyncImage(
            model = uriStr,
            contentDescription = "Visualização da foto da vistoria",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { previewPhotoUri = null }) {
          Text("Fechar")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { removePhotoAndCleanup(uriStr) }
        ) {
          Icon(
            Icons.Filled.DeleteOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp)
          )
          Spacer(Modifier.width(4.dp))
          Text("Remover", color = MaterialTheme.colorScheme.error)
        }
      }
    )
  }
}

private fun createInspectionPhotoTarget(context: Context, orderNumber: Int): Pair<File, Uri> {
  val photosDir = File(context.filesDir, "photos").apply {
    if (!exists()) mkdirs()
  }
  val fileName = "os_${orderNumber}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
  val photoFile = File(photosDir, fileName)
  val contentUri = FileProvider.getUriForFile(
    context,
    "${context.packageName}.fileprovider",
    photoFile
  )
  return photoFile to contentUri
}

private fun deleteLocalInspectionPhotoIfOwned(context: Context, uriString: String) {
  runCatching {
    val parsed = uriString.toUri()
    val expectedAuthority = "${context.packageName}.fileprovider"
    if (parsed.authority == expectedAuthority) {
      val fileName = parsed.lastPathSegment ?: return@runCatching
      val photosDir = File(context.filesDir, "photos").canonicalFile
      val candidate = File(photosDir, fileName).canonicalFile
      if (candidate.parentFile == photosDir && candidate.exists() && candidate.isFile) {
        candidate.delete()
      }
    }
  }
}

private fun buildEntity(
  existingOrder: ServiceOrderFull?,
  suggestedOrderNumber: Int,
  customerId: Long,
  vehicleId: Long,
  mechanicId: Long?,
  status: OsStatus,
  entryKm: Int,
  fuelLevel: Int,
  estimatedDelivery: Long,
  complaint: String,
  diagnosis: String,
  checklistJson: String,
  damagesJson: String,
  photoUrisJson: String,
  generalDiscount: Double,
  notes: String,
  warrantyDays: Int,
  warrantyText: String,
  excludeClientPartWarranty: Boolean
): ServiceOrderEntity = (existingOrder?.order ?: ServiceOrderEntity(
  orderNumber = suggestedOrderNumber,
  customerId = customerId,
  vehicleId = vehicleId,
  mechanicId = mechanicId,
  status = status.name
)).copy(
  customerId = customerId,
  vehicleId = vehicleId,
  mechanicId = mechanicId,
  status = status.name,
  entryKm = entryKm,
  fuelLevelPercent = fuelLevel,
  estimatedDelivery = estimatedDelivery,
  customerComplaint = complaint.trim(),
  technicalDiagnosis = diagnosis.trim(),
  checklistJson = checklistJson,
  damagesJson = damagesJson,
  photoUrisJson = photoUrisJson,
  generalDiscount = generalDiscount,
  notes = notes.trim(),
  warrantyDays = warrantyDays,
  warrantyText = warrantyText.trim(),
  excludeClientPartWarranty = excludeClientPartWarranty
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DadosTab(
  customers: List<CustomerEntity>,
  vehicles: List<VehicleEntity>,
  mechanics: List<MechanicEntity>,
  selectedCustomerId: Long,
  selectedVehicleId: Long,
  selectedMechanicId: Long?,
  status: OsStatus,
  isDark: Boolean,
  entryKm: String,
  fuelLevel: Int,
  estimatedDaysOffset: Int,
  complaint: String,
  diagnosis: String,
  onCustomerSelected: (Long) -> Unit,
  onVehicleSelected: (Long) -> Unit,
  onMechanicSelected: (Long?) -> Unit,
  onQuickNewMechanic: () -> Unit,
  onQuickNewCustomer: () -> Unit,
  onStatusChanged: (OsStatus) -> Unit,
  onEntryKmChanged: (String) -> Unit,
  onFuelChanged: (Int) -> Unit,
  onEstimatedDaysChanged: (Int) -> Unit,
  onComplaintChanged: (String) -> Unit,
  onDiagnosisChanged: (String) -> Unit
) {
  var customerExpanded by remember { mutableStateOf(false) }
  var vehicleExpanded by remember { mutableStateOf(false) }
  var mechanicExpanded by remember { mutableStateOf(false) }
  val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId }
  val selectedVehicle = vehicles.firstOrNull { it.id == selectedVehicleId }
  val selectedMechanic = mechanics.firstOrNull { it.id == selectedMechanicId }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text("Cliente e Veículo", style = MaterialTheme.typography.titleMedium)
      TextButton(onClick = onQuickNewCustomer) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Cadastro rápido")
      }
    }

    ExposedDropdownMenuBox(
      expanded = customerExpanded,
      onExpandedChange = { customerExpanded = !customerExpanded }
    ) {
      OutlinedTextField(
        value = selectedCustomer?.name ?: "Selecione um cliente",
        onValueChange = {},
        readOnly = true,
        label = { Text("Cliente") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerExpanded) },
        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
      )
      ExposedDropdownMenu(
        expanded = customerExpanded,
        onDismissRequest = { customerExpanded = false }
      ) {
        customers.forEach { c ->
          DropdownMenuItem(
            text = { Text("${c.name} (${Formatters.formatPhone(c.phone)})") },
            onClick = {
              onCustomerSelected(c.id)
              customerExpanded = false
            }
          )
        }
      }
    }

    ExposedDropdownMenuBox(
      expanded = vehicleExpanded,
      onExpandedChange = { vehicleExpanded = !vehicleExpanded }
    ) {
      OutlinedTextField(
        value = selectedVehicle?.let { "${it.brand} ${it.model} • ${Formatters.formatPlate(it.plate)}" } ?: "Selecione um veículo",
        onValueChange = {},
        readOnly = true,
        label = { Text("Veículo") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = vehicleExpanded) },
        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
      )
      ExposedDropdownMenu(
        expanded = vehicleExpanded,
        onDismissRequest = { vehicleExpanded = false }
      ) {
        vehicles.forEach { v ->
          DropdownMenuItem(
            text = { Text("${v.brand} ${v.model} (${v.year}) • ${Formatters.formatPlate(v.plate)}") },
            onClick = {
              onVehicleSelected(v.id)
              vehicleExpanded = false
            }
          )
        }
      }
    }

    selectedVehicle?.let {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MercosulPlateBadge(plate = it.plate)
        Text("${it.color} • ${it.fuelType}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text("Mecânico Responsável", style = MaterialTheme.typography.titleSmall)
      TextButton(onClick = onQuickNewMechanic) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Novo Mecânico")
      }
    }

    ExposedDropdownMenuBox(
      expanded = mechanicExpanded,
      onExpandedChange = { mechanicExpanded = !mechanicExpanded }
    ) {
      OutlinedTextField(
        value = selectedMechanic?.let { "${it.name} • ${it.specialty} (${Formatters.qty(it.commissionPercent)}%)" }
          ?: "Não atribuído",
        onValueChange = {},
        readOnly = true,
        label = { Text("Mecânico") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = mechanicExpanded) },
        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable).testTag("os_mechanic_dropdown")
      )
      ExposedDropdownMenu(
        expanded = mechanicExpanded,
        onDismissRequest = { mechanicExpanded = false }
      ) {
        DropdownMenuItem(
          text = { Text("Não atribuído") },
          onClick = {
            onMechanicSelected(null)
            mechanicExpanded = false
          }
        )
        mechanics.filter { it.active || it.id == selectedMechanicId }.forEach { m ->
          DropdownMenuItem(
            text = {
              Text("${m.name} • ${m.specialty} (${Formatters.qty(m.commissionPercent)}% MO)")
            },
            onClick = {
              onMechanicSelected(m.id)
              mechanicExpanded = false
            }
          )
        }
      }
    }

    Text("Status da Ordem", style = MaterialTheme.typography.titleSmall)
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      OsStatus.entries.forEach { st ->
        val col = osStatusColor(st, isDark)
        FilterChip(
          selected = status == st,
          onClick = { onStatusChanged(st) },
          label = { Text(st.shortLabel) },
          leadingIcon = if (status == st) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = col) }
          } else null
        )
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedTextField(
        value = entryKm,
        onValueChange = onEntryKmChanged,
        label = { Text("KM Atual") },
        suffix = { Text("km") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = estimatedDaysOffset.toString(),
        onValueChange = { onEstimatedDaysChanged(it.filter { ch -> ch.isDigit() }.toIntOrNull()?.coerceIn(0, 60) ?: 1) },
        label = { Text("Prazo entrega") },
        suffix = { Text("dia(s)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
    }

    FuelLevelGaugeSlider(percent = fuelLevel, onChange = onFuelChanged)

    OutlinedTextField(
      value = complaint,
      onValueChange = onComplaintChanged,
      label = { Text("Relato do Cliente (Sintomas / Problemas)") },
      minLines = 3,
      modifier = Modifier.fillMaxWidth().testTag("os_complaint_input")
    )

    OutlinedTextField(
      value = diagnosis,
      onValueChange = onDiagnosisChanged,
      label = { Text("Diagnóstico Técnico") },
      minLines = 3,
      modifier = Modifier.fillMaxWidth().testTag("os_diagnosis_input")
    )
    Spacer(Modifier.height(16.dp))
  }
}

@Composable
private fun VistoriaTab(
  checklist: List<com.example.data.model.ChecklistItem>,
  onChecklistChange: (List<com.example.data.model.ChecklistItem>) -> Unit,
  damages: List<DamageMarker>,
  selectedDamageType: DamageType,
  onSelectDamageType: (DamageType) -> Unit,
  onRequestAddDamage: (Float, Float, String) -> Unit,
  onRemoveDamage: (String) -> Unit,
  photoUris: List<String>,
  cameraFeedback: String?,
  cameraFeedbackIsError: Boolean,
  isExistingOrder: Boolean,
  onDismissCameraFeedback: () -> Unit,
  onTakePhoto: () -> Unit,
  onAddPhotoFromGallery: () -> Unit,
  onPreviewPhoto: (String) -> Unit,
  onRemovePhoto: (String) -> Unit
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Text("Checklist de Entrada e Saída", style = MaterialTheme.typography.titleMedium)
      Text("Toque no status de cada item inspecionado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    items(checklist, key = { it.id }) { item ->
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(item.label, style = MaterialTheme.typography.titleSmall)
            Text(item.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ChecklistState.entries.forEach { st ->
              val color = when (st) {
                ChecklistState.OK -> EmeraldOk
                ChecklistState.ATENCAO -> AmberWarn
                ChecklistState.CRITICO -> RubyCrit
                ChecklistState.NA -> MaterialTheme.colorScheme.onSurfaceVariant
              }
              val selected = item.state == st
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (selected) color else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, if (selected) color else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                  .weight(1f)
                  .height(38.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .clickable {
                    onChecklistChange(checklist.map { if (it.id == item.id) it.copy(state = st) else it })
                  }
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    st.shortLabel,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelMedium
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      Spacer(Modifier.height(6.dp))
      Text("Mapa de Avarias Pré-Existentes", style = MaterialTheme.typography.titleMedium)
      Text("Escolha o tipo e toque no desenho do veículo para marcar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        DamageType.entries.forEach { dt ->
          FilterChip(
            selected = selectedDamageType == dt,
            onClick = { onSelectDamageType(dt) },
            label = { Text("${dt.symbol} • ${dt.label}") }
          )
        }
      }
      Spacer(Modifier.height(8.dp))
      VehicleDamageDiagram(
        markers = damages,
        selectedType = selectedDamageType,
        onAddMarker = onRequestAddDamage,
        onRemoveMarker = onRemoveDamage
      )
    }

    item {
      Spacer(Modifier.height(8.dp))
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              Icons.Filled.PhotoCamera,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
              Text("Fotos da Vistoria", style = MaterialTheme.typography.titleMedium)
              Text(
                when {
                  photoUris.isEmpty() -> "Tire fotos com a câmera ou anexe da galeria."
                  isExistingOrder -> "${photoUris.size} foto(s) salva(s) diretamente na OS."
                  else -> "${photoUris.size} foto(s) anexada(s) ao rascunho da OS."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Button(
              onClick = onTakePhoto,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("take_photo_button")
            ) {
              Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Tirar Foto", maxLines = 1)
            }
            OutlinedButton(
              onClick = onAddPhotoFromGallery,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("pick_photo_button")
            ) {
              Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Galeria", maxLines = 1)
            }
          }

          cameraFeedback?.let { msg ->
            val tint = if (cameraFeedbackIsError) RubyCrit else EmeraldOk
            Surface(
              shape = MaterialTheme.shapes.small,
              color = tint.copy(alpha = 0.12f),
              border = BorderStroke(1.dp, tint.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  if (cameraFeedbackIsError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                  contentDescription = null,
                  tint = tint,
                  modifier = Modifier.size(18.dp)
                )
                Text(
                  msg,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.weight(1f)
                )
                IconButton(
                  onClick = onDismissCameraFeedback,
                  modifier = Modifier.size(32.dp)
                ) {
                  Icon(Icons.Filled.Close, contentDescription = "Fechar aviso", modifier = Modifier.size(16.dp))
                }
              }
            }
          }

          if (photoUris.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              items(photoUris, key = { it }) { uri ->
                Box(
                  modifier = Modifier
                    .size(96.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onPreviewPhoto(uri) }
                    .testTag("inspection_photo_thumbnail")
                ) {
                  AsyncImage(
                    model = uri,
                    contentDescription = "Foto da vistoria",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                  )
                  IconButton(
                    onClick = { onRemovePhoto(uri) },
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .padding(4.dp)
                      .size(28.dp)
                      .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(99.dp))
                  ) {
                    Icon(
                      Icons.Filled.Close,
                      contentDescription = "Remover foto",
                      tint = Color.White,
                      modifier = Modifier.size(14.dp)
                    )
                  }
                }
              }
            }
          }
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun ItensTab(
  items: List<ServiceOrderItemEntity>,
  assignedMechanic: MechanicEntity?,
  generalDiscount: String,
  onGeneralDiscountChange: (String) -> Unit,
  onAddLabor: () -> Unit,
  onAddPart: () -> Unit,
  onRemoveItem: (ServiceOrderItemEntity) -> Unit
) {
  val laborTotal = items.filter { it.itemType == OsItemType.SERVICO.name }.sumOf { it.subtotal }
  val partsTotal = items.filter { it.itemType == OsItemType.PECA.name }.sumOf { it.subtotal }
  val generalDiscountVal = Formatters.parseDouble(generalDiscount)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onAddLabor,
          modifier = Modifier.weight(1f).height(48.dp).testTag("add_labor_button")
        ) {
          Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("+ Serviço")
        }
        OutlinedButton(
          onClick = onAddPart,
          modifier = Modifier.weight(1f).height(48.dp).testTag("add_part_button")
        ) {
          Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("+ Peça")
        }
      }
    }

    if (items.isEmpty()) {
      item {
        Text(
          "Adicione mão de obra ou peças para calcular o total da OS automaticamente.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 24.dp)
        )
      }
    }

    items(items) { item ->
      val isService = item.itemType == OsItemType.SERVICO.name
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              StatusPill(
                label = if (isService) "Mão de Obra" else if (item.suppliedByCustomer) "Peça Cliente" else "Peça",
                color = if (isService) MaterialTheme.colorScheme.secondary else if (item.suppliedByCustomer) AmberWarn else MaterialTheme.colorScheme.primary
              )
            }
            Text(item.description, style = MaterialTheme.typography.titleSmall)
            Text(
              "${Formatters.qty(item.quantity)} x ${Formatters.brl(item.unitPrice)}" +
                if (item.discount > 0) " • Desc.: -${Formatters.brl(item.discount)}" else "",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text(Formatters.brl(item.subtotal), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            IconButton(onClick = { onRemoveItem(item) }) {
              Icon(Icons.Filled.DeleteOutline, contentDescription = "Remover item", tint = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Mão de Obra", style = MaterialTheme.typography.bodyMedium)
            Text(Formatters.brl(laborTotal), style = MaterialTheme.typography.bodyMedium)
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Peças / Insumos", style = MaterialTheme.typography.bodyMedium)
            Text(Formatters.brl(partsTotal), style = MaterialTheme.typography.bodyMedium)
          }
          OutlinedTextField(
            value = generalDiscount,
            onValueChange = onGeneralDiscountChange,
            label = { Text("Desconto Geral (R$)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          HorizontalDivider()
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Total Geral", style = MaterialTheme.typography.titleMedium)
            Text(
              Formatters.brl((laborTotal + partsTotal - generalDiscountVal).coerceAtLeast(0.0)),
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.primary
            )
          }
          assignedMechanic?.let { mech ->
            val comm = laborTotal * (mech.commissionPercent.coerceIn(0.0, 100.0) / 100.0)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                "Comissão • ${mech.name} (${Formatters.qty(mech.commissionPercent)}% MO)",
                style = MaterialTheme.typography.bodySmall,
                color = SteelBlue
              )
              Text(
                Formatters.brl(comm),
                style = MaterialTheme.typography.labelLarge,
                color = SteelBlue
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun GarantiaTab(
  warrantyDays: String,
  warrantyText: String,
  excludeClientPartWarranty: Boolean,
  notes: String,
  autoDeductStock: Boolean,
  launchRevenue: Boolean,
  stockAlreadyDeducted: Boolean,
  onWarrantyDaysChange: (String) -> Unit,
  onWarrantyTextChange: (String) -> Unit,
  onExcludeToggle: (Boolean) -> Unit,
  onNotesChange: (String) -> Unit,
  onAutoDeductChange: (Boolean) -> Unit,
  onLaunchRevenueChange: (Boolean) -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Text("Termos e Garantia", style = MaterialTheme.typography.titleMedium)
    }

    OutlinedTextField(
      value = warrantyDays,
      onValueChange = onWarrantyDaysChange,
      label = { Text("Prazo de Garantia (dias)") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
      value = warrantyText,
      onValueChange = onWarrantyTextChange,
      label = { Text("Condições de Garantia") },
      minLines = 3,
      modifier = Modifier.fillMaxWidth()
    )

    Surface(
      shape = MaterialTheme.shapes.medium,
      color = AmberWarn.copy(alpha = 0.10f),
      border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.35f))
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
          Text("Excluir garantia de peças do cliente", style = MaterialTheme.typography.titleSmall)
          Text(
            "Exibe cláusula clara isentando a oficina sobre peças trazidas pelo próprio cliente.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Switch(checked = excludeClientPartWarranty, onCheckedChange = onExcludeToggle)
      }
    }

    OutlinedTextField(
      value = notes,
      onValueChange = onNotesChange,
      label = { Text("Observações Gerais / Recomendações") },
      minLines = 3,
      modifier = Modifier.fillMaxWidth()
    )

    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(modifier = Modifier.padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = autoDeductStock, onCheckedChange = onAutoDeductChange, enabled = !stockAlreadyDeducted)
          Text(
            if (stockAlreadyDeducted) "Baixa automática de estoque já realizada" else "Baixar peças do estoque ao executar/entregar",
            style = MaterialTheme.typography.bodyMedium
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = launchRevenue, onCheckedChange = onLaunchRevenueChange)
          Text("Lançar receita no Caixa ao marcar como Entregue", style = MaterialTheme.typography.bodyMedium)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddOsItemDialog(
  type: OsItemType,
  parts: List<PartEntity>,
  defaultLaborRate: Double,
  onAdd: (ServiceOrderItemEntity) -> Unit,
  onDismiss: () -> Unit
) {
  var selectedPart by remember { mutableStateOf<PartEntity?>(null) }
  var partDropdown by remember { mutableStateOf(false) }
  var suppliedByClient by remember { mutableStateOf(false) }
  var desc by remember { mutableStateOf("") }
  var qty by remember { mutableStateOf("1") }
  var unitPrice by remember { mutableStateOf(if (type == OsItemType.SERVICO) defaultLaborRate.toString() else "") }
  var discount by remember { mutableStateOf("0") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (type == OsItemType.SERVICO) "Adicionar Serviço (Mão de Obra)" else "Adicionar Peça / Insumo") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        if (type == OsItemType.PECA) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = suppliedByClient, onCheckedChange = {
              suppliedByClient = it
              if (it) {
                selectedPart = null
                unitPrice = "0"
              }
            })
            Text("Fornecida pelo próprio cliente (sem garantia)", style = MaterialTheme.typography.bodySmall)
          }
          if (!suppliedByClient && parts.isNotEmpty()) {
            ExposedDropdownMenuBox(
              expanded = partDropdown,
              onExpandedChange = { partDropdown = !partDropdown }
            ) {
              OutlinedTextField(
                value = selectedPart?.let { "${it.name} (Est.: ${Formatters.qty(it.currentStock)})" } ?: "Selecionar do estoque (opcional)",
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partDropdown) },
                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
              )
              ExposedDropdownMenu(expanded = partDropdown, onDismissRequest = { partDropdown = false }) {
                parts.forEach { p ->
                  DropdownMenuItem(
                    text = { Text("${p.name} • ${Formatters.brl(p.salePrice)} (Est.: ${Formatters.qty(p.currentStock)})") },
                    onClick = {
                      selectedPart = p
                      desc = p.name
                      unitPrice = p.salePrice.toString()
                      partDropdown = false
                    }
                  )
                }
              }
            }
          }
        }
        OutlinedTextField(
          value = desc,
          onValueChange = { desc = it },
          label = { Text("Descrição") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = qty,
            onValueChange = { qty = it },
            label = { Text("Qtd") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = unitPrice,
            onValueChange = { unitPrice = it },
            label = { Text("Unit. (R$)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }
        OutlinedTextField(
          value = discount,
          onValueChange = { discount = it },
          label = { Text("Desconto do item (R$)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
      }
    },
    confirmButton = {
      Button(onClick = {
        val q = Formatters.parseDouble(qty)
        val u = Formatters.parseDouble(unitPrice)
        if (desc.isBlank() || q <= 0) {
          error = "Informe a descrição e uma quantidade válida."
        } else {
          onAdd(
            ServiceOrderItemEntity(
              orderId = 0,
              itemType = type.name,
              partId = if (suppliedByClient) null else selectedPart?.id,
              suppliedByCustomer = suppliedByClient,
              description = desc.trim(),
              quantity = q,
              unitPrice = u,
              discount = Formatters.parseDouble(discount)
            )
          )
        }
      }) {
        Text("Adicionar")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar") }
    }
  )
}

@Composable
private fun QuickCustomerVehicleDialog(
  onSave: (CustomerEntity, VehicleEntity) -> Unit,
  onDismiss: () -> Unit
) {
  var name by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var doc by remember { mutableStateOf("") }
  var plate by remember { mutableStateOf("") }
  var brand by remember { mutableStateOf("") }
  var model by remember { mutableStateOf("") }
  var year by remember { mutableStateOf("2022") }
  var km by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Cadastro Rápido • Cliente & Veículo") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome / Razão Social *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefone / WhatsApp *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = doc, onValueChange = { doc = it }, label = { Text("CPF / CNPJ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        HorizontalDivider()
        OutlinedTextField(value = plate, onValueChange = { plate = it.uppercase() }, label = { Text("Placa (Mercosul/Antiga) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Marca *") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Modelo *") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = year, onValueChange = { year = it.filter { c -> c.isDigit() }.take(4) }, label = { Text("Ano") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = km, onValueChange = { km = it.filter { c -> c.isDigit() } }, label = { Text("KM") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
      }
    },
    confirmButton = {
      Button(onClick = {
        if (name.isBlank() || phone.isBlank() || plate.isBlank() || brand.isBlank() || model.isBlank()) {
          error = "Preencha todos os campos obrigatórios (*)."
        } else {
          onSave(
            CustomerEntity(name = name.trim(), phone = phone.trim(), document = doc.trim()),
            VehicleEntity(
              customerId = 0,
              plate = plate.trim().uppercase(),
              brand = brand.trim(),
              model = model.trim(),
              year = year.trim(),
              color = "Prata",
              fuelType = "Flex",
              currentKm = km.toIntOrNull() ?: 0
            )
          )
        }
      }) {
        Text("Salvar")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar") }
    }
  )
}
