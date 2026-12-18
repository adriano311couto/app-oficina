package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CustomerEntity
import com.example.data.local.PartEntity
import com.example.data.local.RescueOrderEntity
import com.example.data.local.RescueOrderStatus
import com.example.data.local.RescuePartCodec
import com.example.data.local.RescuePartItem
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopSettingsEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.util.ExportHelper
import com.example.util.Formatters

private fun rescueStatusColor(status: RescueOrderStatus): Color = when (status) {
  RescueOrderStatus.ABERTA -> AmberWarn
  RescueOrderStatus.EM_ATENDIMENTO -> SteelBlue
  RescueOrderStatus.CONCLUIDA -> EmeraldOk
  RescueOrderStatus.CANCELADA -> RubyCrit
}

@Composable
fun RescueOrdersContent(
  rescueOrders: List<RescueOrderEntity>,
  settings: WorkshopSettingsEntity,
  onNewRescue: () -> Unit,
  onEditRescue: (RescueOrderEntity) -> Unit,
  onDeleteRescue: (RescueOrderEntity) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  var query by remember { mutableStateOf("") }
  var pendingDelete by remember { mutableStateOf<RescueOrderEntity?>(null) }

  val filtered = remember(rescueOrders, query) {
    val q = query.trim().lowercase()
    if (q.isBlank()) rescueOrders
    else rescueOrders.filter { r ->
      r.rescueNumber.toString().contains(q) ||
        r.customerName.lowercase().contains(q) ||
        r.reportedDefect.lowercase().contains(q) ||
        r.vehicleInfo.lowercase().contains(q) ||
        r.location.lowercase().contains(q)
    }
  }

  val nonCancelledTotal = remember(rescueOrders) {
    rescueOrders.filter { it.status != RescueOrderStatus.CANCELADA.name }.sumOf { it.grandTotal }
  }
  val totalKmAll = remember(rescueOrders) {
    rescueOrders.filter { it.status != RescueOrderStatus.CANCELADA.name }.sumOf { it.totalKm }
  }

  Column(modifier = modifier.fillMaxSize()) {
    Column(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = RubyCrit.copy(alpha = 0.08f),
          border = BorderStroke(1.dp, RubyCrit.copy(alpha = 0.25f)),
          modifier = Modifier.weight(1f)
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text("Socorros", style = MaterialTheme.typography.labelSmall, color = RubyCrit, fontWeight = FontWeight.Bold)
            Text(
              text = "${rescueOrders.size} • ${Formatters.qty(totalKmAll)} km",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = EmeraldOk.copy(alpha = 0.08f),
          border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.25f)),
          modifier = Modifier.weight(1f)
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text("Total Acumulado", style = MaterialTheme.typography.labelSmall, color = EmeraldOk, fontWeight = FontWeight.Bold)
            Text(
              text = Formatters.brl(nonCancelledTotal),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Buscar nº socorro, cliente, defeito ou veículo") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("rescue_search_input")
      )
    }

    if (filtered.isEmpty()) {
      EmptyStateCard(
        icon = Icons.Filled.LocalShipping,
        title = "Nenhuma OS de Socorro",
        description = "Registre atendimentos externos com cálculo automático de KM (ida e volta), peças gastas, mão de obra e PDF.",
        actionLabel = "+ Novo Socorro",
        onAction = onNewRescue,
        modifier = Modifier.padding(16.dp)
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(filtered, key = { it.id }) { item ->
          val status = runCatching { RescueOrderStatus.valueOf(item.status) }.getOrDefault(RescueOrderStatus.ABERTA)
          val stColor = rescueStatusColor(status)

          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onEditRescue(item) }
              .testTag("rescue_card_${item.rescueNumber}")
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.LocalShipping,
                    contentDescription = null,
                    tint = RubyCrit,
                    modifier = Modifier.size(18.dp)
                  )
                  Text(
                    text = "SOC #${item.rescueNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                  )
                }
                StatusPill(label = status.shortLabel, color = stColor)
              }

              Text(
                text = item.customerName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )

              if (item.vehicleInfo.isNotBlank() || item.location.isNotBlank()) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                  )
                  Text(
                    text = listOf(item.vehicleInfo, item.location).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }

              Text(
                text = "Defeito: ${item.reportedDefect}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )

              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Route,
                      contentDescription = null,
                      tint = SteelBlue,
                      modifier = Modifier.size(16.dp)
                    )
                    Text(
                      text = if (item.roundTrip) {
                        "Ida ${Formatters.qty(item.kmOneWay)} + Volta ${Formatters.qty(item.returnKm)} = ${Formatters.qty(item.totalKm)} km"
                      } else {
                        "Ida: ${Formatters.qty(item.kmOneWay)} km"
                      },
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold
                    )
                  }
                  Text(
                    text = "${Formatters.brl(item.kmRate)}/km",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }

              Text(
                text = "Desloc.: ${Formatters.brl(item.displacementTotal)} • Peças: ${Formatters.brl(item.partsTotal)} • M.O.: ${Formatters.brl(item.laborCost)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Text(
                    text = "Total Geral • ${Formatters.shortDate(item.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = Formatters.brl(item.grandTotal),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = RubyCrit
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(
                    onClick = { ExportHelper.exportRescueOrderPdf(context, item, settings) },
                    modifier = Modifier.testTag("rescue_pdf_btn_${item.rescueNumber}")
                  ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = "Gerar PDF", tint = RubyCrit)
                  }
                  IconButton(
                    onClick = {
                      val msg = ExportHelper.buildRescueOrderText(item, settings)
                      ExportHelper.shareViaWhatsApp(context, item.customerPhone.ifBlank { null }, msg)
                    },
                    modifier = Modifier.testTag("rescue_whatsapp_btn_${item.rescueNumber}")
                  ) {
                    Icon(Icons.Filled.Share, contentDescription = "Enviar WhatsApp", tint = EmeraldOk)
                  }
                  IconButton(
                    onClick = { onEditRescue(item) },
                    modifier = Modifier.testTag("rescue_edit_btn_${item.rescueNumber}")
                  ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar socorro", tint = MaterialTheme.colorScheme.secondary)
                  }
                  IconButton(
                    onClick = { pendingDelete = item },
                    modifier = Modifier.testTag("rescue_delete_btn_${item.rescueNumber}")
                  ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Excluir socorro", tint = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  pendingDelete?.let { target ->
    ConfirmDeleteDialog(
      title = "Excluir OS de Socorro #SOC-${target.rescueNumber}?",
      message = "Esta ação removerá o atendimento de ${target.customerName}.",
      onConfirm = {
        onDeleteRescue(target)
        pendingDelete = null
      },
      onDismiss = { pendingDelete = null }
    )
  }
}

@Composable
fun RescueOrderEditorDialog(
  initial: RescueOrderEntity?,
  customers: List<CustomerEntity>,
  vehicles: List<VehicleEntity>,
  stockParts: List<PartEntity>,
  onSave: (RescueOrderEntity, Boolean) -> Unit,
  onDismiss: () -> Unit
) {
  var customerName by remember(initial) { mutableStateOf(initial?.customerName.orEmpty()) }
  var customerPhone by remember(initial) { mutableStateOf(initial?.customerPhone.orEmpty()) }
  var vehicleInfo by remember(initial) { mutableStateOf(initial?.vehicleInfo.orEmpty()) }
  var location by remember(initial) { mutableStateOf(initial?.location.orEmpty()) }
  var reportedDefect by remember(initial) { mutableStateOf(initial?.reportedDefect.orEmpty()) }
  var kmOneWayText by remember(initial) {
    mutableStateOf(if (initial != null && initial.kmOneWay > 0) Formatters.qty(initial.kmOneWay) else "")
  }
  var roundTrip by remember(initial) { mutableStateOf(initial?.roundTrip ?: true) }
  var kmRateText by remember(initial) {
    mutableStateOf(if (initial != null && initial.kmRate > 0) initial.kmRate.toString().replace(".", ",") else "")
  }
  var laborText by remember(initial) {
    mutableStateOf(if (initial != null && initial.laborCost > 0) initial.laborCost.toString().replace(".", ",") else "")
  }
  var status by remember(initial) {
    mutableStateOf(
      initial?.status?.let { runCatching { RescueOrderStatus.valueOf(it) }.getOrNull() }
        ?: RescueOrderStatus.ABERTA
    )
  }
  var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
  val usedParts = remember(initial) {
    mutableStateListOf<RescuePartItem>().apply {
      addAll(initial?.parts.orEmpty())
    }
  }

  var showAddPartDialog by remember { mutableStateOf(false) }
  var showStockPickerDialog by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val kmOneWay = Formatters.parseDouble(kmOneWayText).coerceAtLeast(0.0)
  val kmRate = Formatters.parseDouble(kmRateText).coerceAtLeast(0.0)
  val laborCost = Formatters.parseDouble(laborText).coerceAtLeast(0.0)
  val oneWayCost = kmOneWay * kmRate
  val returnKm = if (roundTrip) kmOneWay else 0.0
  val returnCost = if (roundTrip) oneWayCost else 0.0
  val totalKm = kmOneWay + returnKm
  val displacementTotal = totalKm * kmRate
  val partsTotal = usedParts.sumOf { it.subtotal }
  val grandTotal = displacementTotal + partsTotal + laborCost

  fun buildEntityAndSave(exportPdf: Boolean) {
    if (customerName.trim().isEmpty()) {
      errorMessage = "Informe o nome do cliente."
      return
    }
    if (reportedDefect.trim().isEmpty()) {
      errorMessage = "Informe o defeito mencionado."
      return
    }
    errorMessage = null
    val entity = RescueOrderEntity(
      id = initial?.id ?: 0L,
      workshopId = initial?.workshopId ?: 1L,
      rescueNumber = initial?.rescueNumber ?: 0,
      customerName = customerName.trim(),
      customerPhone = customerPhone.trim(),
      vehicleInfo = vehicleInfo.trim(),
      location = location.trim(),
      reportedDefect = reportedDefect.trim(),
      kmOneWay = kmOneWay,
      roundTrip = roundTrip,
      kmRate = kmRate,
      partsUsedJson = RescuePartCodec.encode(usedParts.toList()),
      laborCost = laborCost,
      status = status.name,
      notes = notes.trim(),
      createdAt = initial?.createdAt ?: System.currentTimeMillis(),
      updatedAt = System.currentTimeMillis()
    )
    onSave(entity, exportPdf)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .heightIn(max = 760.dp)
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Header
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = RubyCrit)
            Text(
              text = if (initial == null) "Nova OS de Socorro" else "Editar SOC #${initial.rescueNumber}",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold
            )
          }
          TextButton(onClick = onDismiss) { Text("Fechar") }
        }

        HorizontalDivider()

        // Scrollable form body
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          // Quick fill from registered customers
          if (customers.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Preencher com cliente cadastrado",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                customers.take(10).forEach { c ->
                  FilterChip(
                    selected = customerName.equals(c.name, ignoreCase = true),
                    onClick = {
                      customerName = c.name
                      customerPhone = c.phone
                      val v = vehicles.firstOrNull { it.customerId == c.id }
                      if (v != null) {
                        vehicleInfo = "${v.brand} ${v.model} (${v.year}) • ${Formatters.formatPlate(v.plate)}"
                      }
                      errorMessage = null
                    },
                    label = { Text(c.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                  )
                }
              }
            }
          }

          OutlinedTextField(
            value = customerName,
            onValueChange = { customerName = it; errorMessage = null },
            label = { Text("Nome do cliente *") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth().testTag("rescue_customer_input")
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            OutlinedTextField(
              value = customerPhone,
              onValueChange = { customerPhone = it },
              label = { Text("WhatsApp / Tel.") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = vehicleInfo,
              onValueChange = { vehicleInfo = it },
              label = { Text("Veículo / Placa") },
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
          }

          OutlinedTextField(
            value = location,
            onValueChange = { location = it },
            label = { Text("Local do atendimento / Referência") },
            leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          OutlinedTextField(
            value = reportedDefect,
            onValueChange = { reportedDefect = it; errorMessage = null },
            label = { Text("Defeito mencionado *") },
            placeholder = { Text("Ex: Carro não dá partida, pneu cortado, superaquecimento") },
            minLines = 2,
            maxLines = 3,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth().testTag("rescue_defect_input")
          )

          // Displacement Section
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = SteelBlue.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, SteelBlue.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(Icons.Filled.Route, contentDescription = null, tint = SteelBlue, modifier = Modifier.size(18.dp))
                Text(
                  text = "Deslocamento (KM rodado e valor)",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = SteelBlue
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                OutlinedTextField(
                  value = kmOneWayText,
                  onValueChange = { kmOneWayText = it },
                  label = { Text("KM rodado (ida)") },
                  placeholder = { Text("Ex: 15") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  modifier = Modifier.weight(1f).testTag("rescue_km_input")
                )
                OutlinedTextField(
                  value = kmRateText,
                  onValueChange = { kmRateText = it },
                  label = { Text("Valor do KM (R$)") },
                  placeholder = { Text("Ex: 4,50") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  modifier = Modifier.weight(1f).testTag("rescue_km_rate_input")
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Somar ida e volta", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                  Text(
                    text = if (roundTrip) {
                      "Ida ${Formatters.qty(kmOneWay)} km + Volta ${Formatters.qty(returnKm)} km = ${Formatters.qty(totalKm)} km"
                    } else {
                      "Somente ida: ${Formatters.qty(kmOneWay)} km"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Switch(
                  checked = roundTrip,
                  onCheckedChange = { roundTrip = it },
                  modifier = Modifier.testTag("rescue_round_trip_switch")
                )
              }
            }
          }

          // Parts Used Section
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Peças gastas (${usedParts.size})",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  if (stockParts.isNotEmpty()) {
                    TextButton(onClick = { showStockPickerDialog = true }) {
                      Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Estoque")
                    }
                  }
                  TextButton(
                    onClick = { showAddPartDialog = true },
                    modifier = Modifier.testTag("rescue_add_part_btn")
                  ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Peça")
                  }
                }
              }

              if (usedParts.isEmpty()) {
                Text(
                  text = "Nenhuma peça adicionada ainda.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              } else {
                usedParts.forEachIndexed { idx, part ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(part.description, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                      Text(
                        text = "${Formatters.qty(part.quantity)}x ${Formatters.brl(part.unitPrice)} = ${Formatters.brl(part.subtotal)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                    IconButton(onClick = { usedParts.removeAt(idx) }) {
                      Icon(Icons.Filled.DeleteOutline, contentDescription = "Remover peça", tint = RubyCrit)
                    }
                  }
                }
              }
            }
          }

          // Labor & Status
          OutlinedTextField(
            value = laborText,
            onValueChange = { laborText = it },
            label = { Text("Mão de obra (R$)") },
            placeholder = { Text("Ex: 120,00") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().testTag("rescue_labor_input")
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            RescueOrderStatus.entries.forEach { st ->
              FilterChip(
                selected = status == st,
                onClick = { status = st },
                label = { Text(st.shortLabel) }
              )
            }
          }

          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Observações do socorro") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
          )

          // Live Financial Summary Card
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = RubyCrit.copy(alpha = 0.08f)),
            border = BorderStroke(1.dp, RubyCrit.copy(alpha = 0.35f))
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text(
                text = "RESUMO DO SOCORRO",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = RubyCrit
              )
              SummaryLine("Ida (${Formatters.qty(kmOneWay)} km × ${Formatters.brl(kmRate)})", Formatters.brl(oneWayCost))
              if (roundTrip) {
                SummaryLine("Volta (${Formatters.qty(returnKm)} km × ${Formatters.brl(kmRate)})", Formatters.brl(returnCost))
              }
              SummaryLine("Subtotal Deslocamento (${Formatters.qty(totalKm)} km)", Formatters.brl(displacementTotal), bold = true)
              SummaryLine("Peças gastas", Formatters.brl(partsTotal))
              SummaryLine("Mão de obra", Formatters.brl(laborCost))
              HorizontalDivider(color = RubyCrit.copy(alpha = 0.25f))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("TOTAL GERAL", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text(
                  text = Formatters.brl(grandTotal),
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Black,
                  color = RubyCrit
                )
              }
            }
          }

          errorMessage?.let {
            Text(it, color = RubyCrit, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
          }
        }

        HorizontalDivider()

        // Action Bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedButton(
            onClick = { buildEntityAndSave(exportPdf = false) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("rescue_save_btn")
          ) {
            Text("Salvar", fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = { buildEntityAndSave(exportPdf = true) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1.3f)
              .height(48.dp)
              .testTag("rescue_save_pdf_btn")
          ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Salvar + PDF", fontWeight = FontWeight.Bold, maxLines = 1)
          }
        }
      }
    }
  }

  if (showAddPartDialog) {
    AddRescuePartDialog(
      onAdd = { item ->
        usedParts.add(item)
        showAddPartDialog = false
      },
      onDismiss = { showAddPartDialog = false }
    )
  }

  if (showStockPickerDialog) {
    AlertDialog(
      onDismissRequest = { showStockPickerDialog = false },
      title = { Text("Selecionar peça do estoque") },
      text = {
        Column(
          modifier = Modifier
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          stockParts.forEach { p ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  usedParts.add(
                    RescuePartItem(
                      description = p.name,
                      quantity = 1.0,
                      unitPrice = p.salePrice
                    )
                  )
                  showStockPickerDialog = false
                }
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(p.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text("Estoque: ${Formatters.qty(p.currentStock)} ${p.unit}", style = MaterialTheme.typography.labelSmall)
                }
                Text(Formatters.brl(p.salePrice), fontWeight = FontWeight.Bold, color = EmeraldOk)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showStockPickerDialog = false }) { Text("Fechar") }
      }
    )
  }
}

@Composable
private fun SummaryLine(label: String, value: String, bold: Boolean = false) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
      color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
      fontSize = 12.5.sp
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
      fontSize = 12.5.sp
    )
  }
}

@Composable
private fun AddRescuePartDialog(
  onAdd: (RescuePartItem) -> Unit,
  onDismiss: () -> Unit
) {
  var desc by remember { mutableStateOf("") }
  var qtyText by remember { mutableStateOf("1") }
  var priceText by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Adicionar peça gasta") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = desc,
          onValueChange = { desc = it },
          label = { Text("Descrição da peça *") },
          placeholder = { Text("Ex: Bateria 60Ah, Correia, Mangueira") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("rescue_part_desc_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = qtyText,
            onValueChange = { qtyText = it },
            label = { Text("Qtd") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = priceText,
            onValueChange = { priceText = it },
            label = { Text("Valor Unit. (R$)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1.4f).testTag("rescue_part_price_input")
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (desc.isNotBlank()) {
            onAdd(
              RescuePartItem(
                description = desc.trim(),
                quantity = Formatters.parseDouble(qtyText).coerceAtLeast(1.0),
                unitPrice = Formatters.parseDouble(priceText).coerceAtLeast(0.0)
              )
            )
          }
        }
      ) {
        Text("Adicionar")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar") }
    }
  )
}
