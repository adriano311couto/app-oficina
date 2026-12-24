package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MechanicEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.WorkshopSettingsEntity
import com.example.data.model.OsStatus
import com.example.data.model.ThemeMode
import com.example.data.model.osStatusColor
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.util.ExportHelper
import com.example.util.Formatters

private val SPECIALTY_PRESETS = listOf(
  "Motor & Câmbio",
  "Freios & Suspensão",
  "Elétrica & Injeção",
  "Revisão Geral",
  "Alinhamento & Pneus",
  "Ar-Condicionado"
)

@Composable
fun MechanicsScreen(
  mechanics: List<MechanicEntity>,
  serviceOrders: List<ServiceOrderFull>,
  settings: WorkshopSettingsEntity,
  onSaveMechanic: (MechanicEntity) -> Unit,
  onDeleteMechanic: (MechanicEntity) -> Unit,
  onViewMechanicOrders: (Long) -> Unit,
  onOpenOrder: (Long) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val systemDark = isSystemInDarkTheme()
  val isDark = when (settings.themeMode) {
    ThemeMode.DARK.name -> true
    ThemeMode.LIGHT.name -> false
    else -> systemDark
  }

  var query by remember { mutableStateOf("") }
  var statusFilter by remember { mutableIntStateOf(0) } // 0=Todos, 1=Ativos, 2=Inativos
  var showFormDialog by remember { mutableStateOf(false) }
  var editingMechanic by remember { mutableStateOf<MechanicEntity?>(null) }
  var historyMechanic by remember { mutableStateOf<MechanicEntity?>(null) }
  var pendingDelete by remember { mutableStateOf<MechanicEntity?>(null) }

  val activeCount = remember(mechanics) { mechanics.count { it.active } }
  val totalAssignedOpen = remember(serviceOrders) {
    serviceOrders.count { full ->
      val st = runCatching { OsStatus.valueOf(full.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
      full.order.mechanicId != null && st.isOpen
    }
  }
  val totalCommissions = remember(serviceOrders) {
    serviceOrders
      .filter { it.order.status != OsStatus.CANCELADO.name }
      .sumOf { it.mechanicCommission }
  }

  val filtered = remember(mechanics, query, statusFilter) {
    val q = query.trim().lowercase()
    mechanics.filter { m ->
      val statusOk = when (statusFilter) {
        1 -> m.active
        2 -> !m.active
        else -> true
      }
      val qOk = q.isBlank() ||
        m.name.lowercase().contains(q) ||
        m.specialty.lowercase().contains(q) ||
        m.phone.contains(q) ||
        m.cpf.lowercase().contains(q)
      statusOk && qOk
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          editingMechanic = null
          showFormDialog = true
        },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("fab_new_mechanic")
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Novo mecânico")
      }
    }
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Column {
          Text("Mecânicos e Equipe", style = MaterialTheme.typography.headlineMedium)
          Text(
            "Cadastre a equipe e acompanhe OS atribuídas e comissões",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        // KPI Summary Strip
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          MechanicSummaryChip("Ativos", activeCount.toString(), EmeraldOk, Modifier.weight(1f))
          MechanicSummaryChip("OS Abertas", totalAssignedOpen.toString(), RacingOrange, Modifier.weight(1f))
          MechanicSummaryChip("Comissões", Formatters.brl(totalCommissions), SteelBlue, Modifier.weight(1.3f))
        }

        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Buscar nome, especialidade ou telefone") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("mechanic_search_input"),
          shape = MaterialTheme.shapes.medium
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(
            "Todos (${mechanics.size})",
            "Ativos ($activeCount)",
            "Inativos (${mechanics.size - activeCount})"
          ).forEachIndexed { idx, label ->
            FilterChip(selected = statusFilter == idx, onClick = { statusFilter = idx }, label = { Text(label) })
          }
        }
      }

      if (filtered.isEmpty()) {
        EmptyStateCard(
          icon = Icons.Filled.Engineering,
          title = "Nenhum mecânico encontrado",
          description = "Cadastre os mecânicos da oficina para vincular às Ordens de Serviço e calcular comissões automaticamente.",
          actionLabel = "+ Cadastrar Mecânico",
          onAction = {
            editingMechanic = null
            showFormDialog = true
          },
          modifier = Modifier.padding(16.dp)
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          items(filtered, key = { it.id }) { mech ->
            val mechOrders = serviceOrders.filter { it.order.mechanicId == mech.id }
            val openCount = mechOrders.count {
              val st = runCatching { OsStatus.valueOf(it.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
              st.isOpen
            }
            val deliveredCount = mechOrders.count { it.order.status == OsStatus.PRONTO_ENTREGUE.name }
            val commissionTotal = mechOrders
              .filter { it.order.status != OsStatus.CANCELADO.name }
              .sumOf { it.mechanicCommission }
            val initials = mech.name.split(" ")
              .filter { it.isNotBlank() }
              .take(2)
              .joinToString("") { it.first().uppercaseChar().toString() }
              .ifBlank { "M" }

            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(
                1.dp,
                if (mech.active) MaterialTheme.colorScheme.outlineVariant else RubyCrit.copy(alpha = 0.35f)
              ),
              modifier = Modifier.fillMaxWidth().testTag("mechanic_card_${mech.id}")
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  Surface(
                    shape = CircleShape,
                    color = if (mech.active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.size(46.dp)
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        initials,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (mech.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Text(
                        mech.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                      )
                      StatusPill(
                        label = if (mech.active) "Ativo" else "Inativo",
                        color = if (mech.active) EmeraldOk else RubyCrit
                      )
                    }
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(13.dp), tint = SteelBlue)
                      Text(mech.specialty, style = MaterialTheme.typography.bodySmall, color = SteelBlue)
                    }
                    Text(
                      "${Formatters.formatPhone(mech.phone)} • Comissão: ${Formatters.qty(mech.commissionPercent)}% MO",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }

                // Live OS & Commission Metrics
                Surface(
                  shape = MaterialTheme.shapes.small,
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Column {
                      Text("OS Abertas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text(openCount.toString(), style = MaterialTheme.typography.titleSmall, color = RacingOrange)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                      Text("Entregues", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text(deliveredCount.toString(), style = MaterialTheme.typography.titleSmall, color = EmeraldOk)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                      Text("Comissão Total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text(Formatters.brl(commissionTotal), style = MaterialTheme.typography.titleSmall, color = SteelBlue)
                    }
                  }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  OutlinedButton(
                    onClick = { onViewMechanicOrders(mech.id) },
                    modifier = Modifier.testTag("view_mechanic_os_${mech.id}")
                  ) {
                    Icon(Icons.Filled.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ver OS (${mechOrders.size})")
                  }
                  Row {
                    IconButton(onClick = { historyMechanic = mech }) {
                      Icon(Icons.Filled.History, contentDescription = "Resumo de comissões", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = {
                      ExportHelper.shareViaWhatsApp(
                        context,
                        mech.phone,
                        "Olá ${mech.name}, você possui $openCount OS em aberto na ${settings.tradeName}."
                      )
                    }) {
                      Icon(Icons.Filled.Phone, contentDescription = "Contato WhatsApp", tint = EmeraldOk)
                    }
                    IconButton(onClick = {
                      editingMechanic = mech
                      showFormDialog = true
                    }) {
                      Icon(Icons.Filled.Edit, contentDescription = "Editar mecânico", tint = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(onClick = { pendingDelete = mech }) {
                      Icon(Icons.Filled.DeleteOutline, contentDescription = "Excluir mecânico", tint = MaterialTheme.colorScheme.error)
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

  if (showFormDialog) {
    MechanicFormDialog(
      existing = editingMechanic,
      onSave = {
        onSaveMechanic(it)
        showFormDialog = false
      },
      onDismiss = { showFormDialog = false }
    )
  }

  historyMechanic?.let { mech ->
    val mechOrders = serviceOrders.filter { it.order.mechanicId == mech.id }
      .sortedByDescending { it.order.updatedAt }
    val deliveredComm = mechOrders
      .filter { it.order.status == OsStatus.PRONTO_ENTREGUE.name }
      .sumOf { it.mechanicCommission }
    val openComm = mechOrders
      .filter {
        val st = runCatching { OsStatus.valueOf(it.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
        st.isOpen
      }
      .sumOf { it.mechanicCommission }

    AlertDialog(
      onDismissRequest = { historyMechanic = null },
      title = { Text("OS & Comissões • ${mech.name}") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            "Taxa: ${Formatters.qty(mech.commissionPercent)}% sobre Mão de Obra",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MechanicSummaryChip("Realizada", Formatters.brl(deliveredComm), EmeraldOk, Modifier.weight(1f))
            MechanicSummaryChip("Prevista", Formatters.brl(openComm), SteelBlue, Modifier.weight(1f))
          }
          Spacer(Modifier.height(4.dp))
          if (mechOrders.isEmpty()) {
            Text("Nenhuma OS atribuída a este mecânico ainda.", style = MaterialTheme.typography.bodyMedium)
          } else {
            mechOrders.forEach { full ->
              val st = runCatching { OsStatus.valueOf(full.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
              Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().clickable {
                  historyMechanic = null
                  onOpenOrder(full.order.id)
                }
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("OS #${full.order.orderNumber}", style = MaterialTheme.typography.labelLarge)
                    StatusPill(label = st.shortLabel, color = osStatusColor(st, isDark))
                  }
                  Text(
                    full.vehicle?.let { "${it.brand} ${it.model} • ${Formatters.formatPlate(it.plate)}" } ?: "Veículo",
                    style = MaterialTheme.typography.bodySmall
                  )
                  Text(
                    "Mão de obra: ${Formatters.brl(full.laborTotal)}  •  Comissão: ${Formatters.brl(full.mechanicCommission)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelBlue,
                    fontWeight = FontWeight.SemiBold
                  )
                }
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { historyMechanic = null }) { Text("Fechar") } }
    )
  }

  pendingDelete?.let { mech ->
    ConfirmDeleteDialog(
      title = "Excluir mecânico?",
      message = "Deseja remover ${mech.name}? As Ordens de Serviço existentes serão mantidas sem mecânico atribuído.",
      onConfirm = {
        onDeleteMechanic(mech)
        pendingDelete = null
      },
      onDismiss = { pendingDelete = null }
    )
  }
}

@Composable
private fun MechanicSummaryChip(
  label: String,
  value: String,
  color: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.small,
    color = color.copy(alpha = 0.10f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.30f))
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
      Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
      Text(value, style = MaterialTheme.typography.titleSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
fun MechanicFormDialog(
  existing: MechanicEntity?,
  onSave: (MechanicEntity) -> Unit,
  onDismiss: () -> Unit
) {
  var name by remember { mutableStateOf(existing?.name.orEmpty()) }
  var cpf by remember { mutableStateOf(existing?.cpf.orEmpty()) }
  var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
  var specialty by remember { mutableStateOf(existing?.specialty ?: "Revisão Geral") }
  var commission by remember { mutableStateOf((existing?.commissionPercent ?: 30.0).toString()) }
  var hourlyRate by remember {
    val initialRate = existing?.hourlyRate ?: 0.0
    mutableStateOf(if (initialRate > 0.0) initialRate.toString() else "")
  }
  var active by remember { mutableStateOf(existing?.active ?: true) }
  var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Novo Mecânico" else "Editar Mecânico") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Nome Completo *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("mechanic_name_input")
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Telefone / WhatsApp *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("mechanic_phone_input")
        )
        OutlinedTextField(
          value = cpf,
          onValueChange = { cpf = it },
          label = { Text("CPF") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = specialty,
          onValueChange = { specialty = it },
          label = { Text("Especialidade") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          SPECIALTY_PRESETS.forEach { preset ->
            FilterChip(
              selected = specialty == preset,
              onClick = { specialty = preset },
              label = { Text(preset) }
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = commission,
            onValueChange = { commission = it },
            label = { Text("Comissão MO (%)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = hourlyRate,
            onValueChange = { hourlyRate = it },
            label = { Text("Valor/Hora (R$)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Mecânico ativo para novas OS", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = active, onCheckedChange = { active = it })
        }
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Observações / Baia") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth()
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.isBlank() || phone.isBlank()) {
            error = "Preencha nome completo e telefone/WhatsApp."
          } else {
            onSave(
              (existing ?: MechanicEntity(name = "", phone = "")).copy(
                name = name.trim(),
                cpf = cpf.trim(),
                phone = phone.trim(),
                specialty = specialty.trim().ifBlank { "Revisão Geral" },
                commissionPercent = Formatters.parseDouble(commission).coerceIn(0.0, 100.0),
                hourlyRate = Formatters.parseDouble(hourlyRate),
                active = active,
                notes = notes.trim()
              )
            )
          }
        },
        modifier = Modifier.testTag("save_mechanic_button")
      ) { Text("Salvar") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
  )
}
