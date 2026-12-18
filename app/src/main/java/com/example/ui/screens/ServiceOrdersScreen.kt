package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerEntity
import com.example.data.local.MechanicEntity
import com.example.data.local.PartEntity
import com.example.data.local.RescueOrderEntity
import com.example.data.local.ServiceOrderEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopSettingsEntity
import com.example.data.model.OsStatus
import com.example.data.model.ThemeMode
import com.example.data.model.osStatusColor
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MercosulPlateBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.SteelBlue
import com.example.util.ExportHelper
import com.example.util.Formatters

@Composable
fun ServiceOrdersScreen(
  orders: List<ServiceOrderFull>,
  rescueOrders: List<RescueOrderEntity>,
  customers: List<CustomerEntity>,
  vehicles: List<VehicleEntity>,
  parts: List<PartEntity>,
  mechanics: List<MechanicEntity>,
  settings: WorkshopSettingsEntity,
  selectedStatus: OsStatus?,
  selectedMechanicId: Long?,
  onSelectStatus: (OsStatus?) -> Unit,
  onSelectMechanic: (Long?) -> Unit,
  onNewOs: () -> Unit,
  onEditOs: (Long) -> Unit,
  onQuickStatusChange: (ServiceOrderEntity, OsStatus) -> Unit,
  onDeleteOs: (ServiceOrderEntity) -> Unit,
  onSaveRescueOrder: (RescueOrderEntity, (RescueOrderEntity) -> Unit) -> Unit,
  onDeleteRescueOrder: (RescueOrderEntity) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val systemDark = isSystemInDarkTheme()
  val isDark = when (settings.themeMode) {
    ThemeMode.DARK.name -> true
    ThemeMode.LIGHT.name -> false
    else -> systemDark
  }

  var activeSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = OS normal, 1 = OS de Socorro
  var query by remember { mutableStateOf("") }
  var previewOrder by remember { mutableStateOf<ServiceOrderFull?>(null) }
  var pendingDelete by remember { mutableStateOf<ServiceOrderFull?>(null) }
  var statusPickerOrder by remember { mutableStateOf<ServiceOrderFull?>(null) }
  var showRescueEditor by remember { mutableStateOf(false) }
  var editingRescueOrder by remember { mutableStateOf<RescueOrderEntity?>(null) }

  val filtered = remember(orders, selectedStatus, selectedMechanicId, query) {
    val q = query.trim().lowercase()
    orders.filter { full ->
      val statusMatch = selectedStatus == null || full.order.status == selectedStatus.name
      val mechMatch = selectedMechanicId == null || full.order.mechanicId == selectedMechanicId
      val queryMatch = q.isBlank() ||
        full.order.orderNumber.toString().contains(q) ||
        full.customer?.name?.lowercase()?.contains(q) == true ||
        full.vehicle?.plate?.lowercase()?.contains(q) == true ||
        full.vehicle?.model?.lowercase()?.contains(q) == true ||
        full.mechanic?.name?.lowercase()?.contains(q) == true ||
        full.order.customerComplaint.lowercase().contains(q)
      statusMatch && mechMatch && queryMatch
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          if (activeSubTab == 0) {
            onNewOs()
          } else {
            editingRescueOrder = null
            showRescueEditor = true
          }
        },
        containerColor = if (activeSubTab == 0) MaterialTheme.colorScheme.primary else com.example.ui.theme.RubyCrit,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag(if (activeSubTab == 0) "fab_new_os" else "fab_new_rescue")
      ) {
        Icon(
          imageVector = if (activeSubTab == 0) Icons.Filled.Add else Icons.Filled.LocalShipping,
          contentDescription = if (activeSubTab == 0) "Nova OS" else "Nova OS de Socorro"
        )
      }
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = if (activeSubTab == 0) "Ordens de Serviço" else "OS de Socorro",
              style = MaterialTheme.typography.headlineMedium
            )
            Text(
              text = if (activeSubTab == 0) {
                "${filtered.size} registro(s) exibido(s)"
              } else {
                "${rescueOrders.size} socorro(s) • ida e volta + PDF"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        // Sub-tab switcher: Ordens de Serviço | OS de Socorro
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            listOf(
              Triple(0, "OS Oficina (${orders.size})", Icons.Filled.Assignment),
              Triple(1, "OS Socorro (${rescueOrders.size})", Icons.Filled.LocalShipping)
            ).forEach { (idx, label, icon) ->
              val selected = activeSubTab == idx
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                shadowElevation = if (selected) 2.dp else 0.dp,
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { activeSubTab = idx }
                  .testTag(if (idx == 0) "os_subtab_workshop" else "os_subtab_rescue")
              ) {
                Row(
                  modifier = Modifier
                    .height(48.dp)
                    .padding(horizontal = 8.dp),
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) {
                      if (idx == 0) MaterialTheme.colorScheme.primary else com.example.ui.theme.RubyCrit
                    } else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) {
                      if (idx == 0) MaterialTheme.colorScheme.primary else com.example.ui.theme.RubyCrit
                    } else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }
        }

        if (activeSubTab == 0) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Buscar nº OS, cliente, placa, modelo ou mecânico") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("os_search_input"),
          shape = MaterialTheme.shapes.medium
        )
        if (selectedMechanicId != null) {
          val mechName = mechanics.firstOrNull { it.id == selectedMechanicId }?.name ?: "Mecânico"
          FilterChip(
            selected = true,
            onClick = { onSelectMechanic(null) },
            leadingIcon = { Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp)) },
            trailingIcon = { Icon(Icons.Filled.Close, contentDescription = "Limpar filtro", modifier = Modifier.size(16.dp)) },
            label = { Text("Mecânico: $mechName") }
          )
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          FilterChip(
            selected = selectedStatus == null,
            onClick = { onSelectStatus(null) },
            label = { Text("Todas (${orders.size})") }
          )
          OsStatus.entries.forEach { st ->
            val count = orders.count { it.order.status == st.name }
            FilterChip(
              selected = selectedStatus == st,
              onClick = { onSelectStatus(if (selectedStatus == st) null else st) },
              label = { Text("${st.shortLabel} ($count)") }
            )
          }
        }
        }
      }

      if (activeSubTab == 1) {
        RescueOrdersContent(
          rescueOrders = rescueOrders,
          settings = settings,
          onNewRescue = {
            editingRescueOrder = null
            showRescueEditor = true
          },
          onEditRescue = { target ->
            editingRescueOrder = target
            showRescueEditor = true
          },
          onDeleteRescue = onDeleteRescueOrder
        )
      } else if (filtered.isEmpty()) {
        EmptyStateCard(
          icon = Icons.Filled.Assignment,
          title = "Nenhuma OS encontrada",
          description = "Ajuste o filtro ou crie uma nova Ordem de Serviço / Orçamento.",
          actionLabel = "+ Nova OS",
          onAction = onNewOs,
          modifier = Modifier.padding(16.dp)
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          items(filtered, key = { it.order.id }) { full ->
            val st = runCatching { OsStatus.valueOf(full.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
            val stColor = osStatusColor(st, isDark)
            val overdue = st == OsStatus.ORCAMENTO && (System.currentTimeMillis() - full.order.createdAt) >= 86_400_000L

            Card(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onEditOs(full.order.id) }
                .testTag("os_card_${full.order.orderNumber}"),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, if (overdue) stColor.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant)
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                      text = "OS #${full.order.orderNumber}",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold
                    )
                    if (overdue) {
                      StatusPill(label = "+24h", color = MaterialTheme.colorScheme.error)
                    }
                  }
                  StatusPill(
                    label = st.shortLabel,
                    color = stColor,
                    modifier = Modifier.clickable { statusPickerOrder = full }
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  full.vehicle?.let { MercosulPlateBadge(plate = it.plate) }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = full.vehicle?.let { "${it.brand} ${it.model} (${it.year})" } ?: "Veículo não vinculado",
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = full.customer?.name ?: "Cliente não informado",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = "${Formatters.km(full.order.entryKm)} • Entrada: ${Formatters.shortDate(full.order.entryDate)} ${Formatters.time(full.order.entryDate)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    full.mechanic?.let { mech ->
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                      ) {
                        Icon(
                          Icons.Filled.Build,
                          contentDescription = null,
                          tint = SteelBlue,
                          modifier = Modifier.size(12.dp)
                        )
                        Text(
                          text = "Mecânico: ${mech.name}",
                          style = MaterialTheme.typography.labelSmall,
                          color = SteelBlue,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                    }
                  }
                }

                if (full.order.customerComplaint.isNotBlank()) {
                  Text(
                    text = full.order.customerComplaint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column {
                    Text("Total Geral", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                      text = Formatters.brl(full.total),
                      style = MaterialTheme.typography.headlineSmall,
                      color = MaterialTheme.colorScheme.primary
                    )
                  }
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { previewOrder = full }) {
                      Icon(Icons.Filled.Visibility, contentDescription = "Visualizar resumo", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                      val msg = ExportHelper.buildOsTextSummary(full, settings)
                      ExportHelper.shareViaWhatsApp(context, full.customer?.phone, msg)
                    }) {
                      Icon(Icons.Filled.Share, contentDescription = "Enviar via WhatsApp", tint = EmeraldOk)
                    }
                    IconButton(onClick = { ExportHelper.exportOsPdf(context, full, settings) }) {
                      Icon(Icons.Filled.PictureAsPdf, contentDescription = "Exportar PDF", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onEditOs(full.order.id) }) {
                      Icon(Icons.Filled.Edit, contentDescription = "Editar OS", tint = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(onClick = { pendingDelete = full }) {
                      Icon(Icons.Filled.DeleteOutline, contentDescription = "Excluir OS", tint = MaterialTheme.colorScheme.error)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  // Quick Status Change Dialog
  statusPickerOrder?.let { target ->
    AlertDialog(
      onDismissRequest = { statusPickerOrder = null },
      title = { Text("Alterar status • OS #${target.order.orderNumber}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OsStatus.entries.forEach { st ->
            val col = osStatusColor(st, isDark)
            OutlinedButton(
              onClick = {
                onQuickStatusChange(target.order, st)
                statusPickerOrder = null
              },
              modifier = Modifier.fillMaxWidth(),
              border = BorderStroke(1.dp, col.copy(alpha = 0.6f))
            ) {
              Text(st.label, color = col)
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { statusPickerOrder = null }) { Text("Fechar") }
      }
    )
  }

  // Formatted Summary Preview Dialog
  previewOrder?.let { target ->
    val summary = remember(target, settings) { ExportHelper.buildOsTextSummary(target, settings) }
    AlertDialog(
      onDismissRequest = { previewOrder = null },
      title = { Text("Resumo da OS #${target.order.orderNumber}") },
      text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          Text(summary.replace("*", ""), style = MaterialTheme.typography.bodySmall)
        }
      },
      confirmButton = {
        Button(onClick = {
          ExportHelper.shareViaWhatsApp(context, target.customer?.phone, summary)
        }) {
          Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("WhatsApp")
        }
      },
      dismissButton = {
        Row {
          TextButton(onClick = { ExportHelper.exportOsPdf(context, target, settings) }) {
            Text("PDF")
          }
          TextButton(onClick = { previewOrder = null }) {
            Text("Fechar")
          }
        }
      }
    )
  }

  // Delete Confirmation
  pendingDelete?.let { target ->
    ConfirmDeleteDialog(
      title = "Excluir OS #${target.order.orderNumber}?",
      message = "Esta ação removerá a Ordem de Serviço e todos os seus itens cadastrados.",
      onConfirm = {
        onDeleteOs(target.order)
        pendingDelete = null
      },
      onDismiss = { pendingDelete = null }
    )
  }

  // OS de Socorro Editor Dialog
  if (showRescueEditor) {
    RescueOrderEditorDialog(
      initial = editingRescueOrder,
      customers = customers,
      vehicles = vehicles,
      stockParts = parts,
      onSave = { entity, exportPdf ->
        onSaveRescueOrder(entity) { saved ->
          showRescueEditor = false
          editingRescueOrder = null
          if (exportPdf) {
            ExportHelper.exportRescueOrderPdf(context, saved, settings)
          }
        }
      },
      onDismiss = {
        showRescueEditor = false
        editingRescueOrder = null
      }
    )
  }
}
