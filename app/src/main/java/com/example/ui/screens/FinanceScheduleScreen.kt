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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppointmentEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.FinancialTransactionEntity
import com.example.data.local.VehicleEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.util.Formatters
import java.util.Calendar

@Composable
fun FinanceScheduleScreen(
  subTab: Int,
  onSelectSubTab: (Int) -> Unit,
  transactions: List<FinancialTransactionEntity>,
  appointments: List<AppointmentEntity>,
  customers: List<CustomerEntity>,
  vehicles: List<VehicleEntity>,
  onSaveTransaction: (FinancialTransactionEntity) -> Unit,
  onDeleteTransaction: (FinancialTransactionEntity) -> Unit,
  onSaveAppointment: (AppointmentEntity) -> Unit,
  onDeleteAppointment: (AppointmentEntity) -> Unit,
  modifier: Modifier = Modifier
) {
  var showTxDialog by remember { mutableStateOf(false) }
  var editingTx by remember { mutableStateOf<FinancialTransactionEntity?>(null) }
  var deletingTx by remember { mutableStateOf<FinancialTransactionEntity?>(null) }

  var showApptDialog by remember { mutableStateOf(false) }
  var editingAppt by remember { mutableStateOf<AppointmentEntity?>(null) }
  var deletingAppt by remember { mutableStateOf<AppointmentEntity?>(null) }
  var financeInnerView by remember { mutableIntStateOf(0) } // 0 = Dashboard, 1 = Lançamentos

  Scaffold(
    modifier = modifier.fillMaxSize(),
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          if (subTab == 0) {
            editingTx = null
            showTxDialog = true
          } else {
            editingAppt = null
            showApptDialog = true
          }
        },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag(if (subTab == 0) "fab_new_transaction" else "fab_new_appointment")
      ) {
        Icon(Icons.Filled.Add, contentDescription = if (subTab == 0) "Novo lançamento" else "Novo agendamento")
      }
    }
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(
          if (subTab == 0) "Financeiro" else "Agenda e Serviços",
          style = MaterialTheme.typography.headlineMedium
        )
      }
      TabRow(selectedTabIndex = subTab) {
        Tab(
          selected = subTab == 0,
          onClick = { onSelectSubTab(0) },
          text = { Text("Financeiro") },
          icon = { Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp)) }
        )
        Tab(
          selected = subTab == 1,
          onClick = { onSelectSubTab(1) },
          text = { Text("Agenda (${appointments.size})") },
          icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) }
        )
      }

      if (subTab == 0) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          FilterChip(
            selected = financeInnerView == 0,
            onClick = { financeInnerView = 0 },
            leadingIcon = { Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(18.dp)) },
            label = { Text("Dashboard") },
            modifier = Modifier.weight(1f).testTag("finance_view_dashboard")
          )
          FilterChip(
            selected = financeInnerView == 1,
            onClick = { financeInnerView = 1 },
            leadingIcon = { Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp)) },
            label = { Text("Lançamentos (${transactions.size})") },
            modifier = Modifier.weight(1f).testTag("finance_view_ledger")
          )
        }

        if (financeInnerView == 0) {
          FinancialDashboardView(
            transactions = transactions,
            onViewAllTransactions = { financeInnerView = 1 }
          )
        } else {
          FinanceContent(
            transactions = transactions,
            onToggleStatus = { tx ->
              val next = if (tx.status == TransactionStatus.PAGO.name) TransactionStatus.PENDENTE else TransactionStatus.PAGO
              onSaveTransaction(
                tx.copy(
                  status = next.name,
                  paidDate = if (next == TransactionStatus.PAGO) System.currentTimeMillis() else null
                )
              )
            },
            onEdit = {
              editingTx = it
              showTxDialog = true
            },
            onDelete = { deletingTx = it }
          )
        }
      } else {
        ScheduleContent(
          appointments = appointments,
          customers = customers,
          vehicles = vehicles,
          onCycleStatus = { appt ->
            val cur = runCatching { AppointmentStatus.valueOf(appt.status) }.getOrDefault(AppointmentStatus.PENDENTE)
            val next = when (cur) {
              AppointmentStatus.PENDENTE -> AppointmentStatus.CONFIRMADO
              AppointmentStatus.CONFIRMADO -> AppointmentStatus.CONCLUIDO
              AppointmentStatus.CONCLUIDO -> AppointmentStatus.CANCELADO
              AppointmentStatus.CANCELADO -> AppointmentStatus.PENDENTE
            }
            onSaveAppointment(appt.copy(status = next.name))
          },
          onEdit = {
            editingAppt = it
            showApptDialog = true
          },
          onDelete = { deletingAppt = it }
        )
      }
    }
  }

  if (showTxDialog) {
    TransactionFormDialog(
      existing = editingTx,
      onSave = {
        onSaveTransaction(it)
        showTxDialog = false
      },
      onDismiss = { showTxDialog = false }
    )
  }

  deletingTx?.let { tx ->
    ConfirmDeleteDialog(
      title = "Excluir lançamento?",
      message = "Deseja remover \"${tx.description}\" (${Formatters.brl(tx.amount)})?",
      onConfirm = {
        onDeleteTransaction(tx)
        deletingTx = null
      },
      onDismiss = { deletingTx = null }
    )
  }

  if (showApptDialog) {
    AppointmentFormDialog(
      existing = editingAppt,
      customers = customers,
      vehicles = vehicles,
      onSave = {
        onSaveAppointment(it)
        showApptDialog = false
      },
      onDismiss = { showApptDialog = false }
    )
  }

  deletingAppt?.let { appt ->
    ConfirmDeleteDialog(
      title = "Excluir agendamento?",
      message = "Deseja remover \"${appt.serviceType}\" agendado para ${Formatters.dateTime(appt.dateTime)}?",
      onConfirm = {
        onDeleteAppointment(appt)
        deletingAppt = null
      },
      onDismiss = { deletingAppt = null }
    )
  }
}

@Composable
private fun FinanceContent(
  transactions: List<FinancialTransactionEntity>,
  onToggleStatus: (FinancialTransactionEntity) -> Unit,
  onEdit: (FinancialTransactionEntity) -> Unit,
  onDelete: (FinancialTransactionEntity) -> Unit
) {
  var period by remember { mutableIntStateOf(0) } // 0=Todos, 1=Mês, 2=Hoje
  var filter by remember { mutableIntStateOf(0) } // 0=Todos, 1=Receitas, 2=Despesas, 3=Pendentes

  val periodFiltered = remember(transactions, period) {
    val cal = Calendar.getInstance()
    val startOfToday = cal.apply {
      set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val startOfMonth = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    when (period) {
      1 -> transactions.filter { it.dueDate >= startOfMonth }
      2 -> transactions.filter { it.dueDate >= startOfToday }
      else -> transactions
    }
  }

  val paidIn = periodFiltered.filter { it.type == TransactionType.RECEITA.name && it.status == TransactionStatus.PAGO.name }.sumOf { it.amount }
  val paidOut = periodFiltered.filter { it.type == TransactionType.DESPESA.name && it.status == TransactionStatus.PAGO.name }.sumOf { it.amount }
  val pendingIn = periodFiltered.filter { it.type == TransactionType.RECEITA.name && it.status == TransactionStatus.PENDENTE.name }.sumOf { it.amount }
  val balance = paidIn - paidOut

  val displayed = remember(periodFiltered, filter) {
    when (filter) {
      1 -> periodFiltered.filter { it.type == TransactionType.RECEITA.name }
      2 -> periodFiltered.filter { it.type == TransactionType.DESPESA.name }
      3 -> periodFiltered.filter { it.status == TransactionStatus.PENDENTE.name }
      else -> periodFiltered
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Todos", "Este Mês", "Hoje").forEachIndexed { idx, label ->
          FilterChip(selected = period == idx, onClick = { period = idx }, label = { Text(label) })
        }
      }
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Saldo Realizado no Período", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            Formatters.brl(balance),
            style = MaterialTheme.typography.displayMedium,
            color = if (balance >= 0) EmeraldOk else RubyCrit
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
              Text("Receitas Pagas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(Formatters.brl(paidIn), style = MaterialTheme.typography.titleSmall, color = EmeraldOk)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Despesas Pagas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(Formatters.brl(paidOut), style = MaterialTheme.typography.titleSmall, color = RubyCrit)
            }
            Column(horizontalAlignment = Alignment.End) {
              Text("A Receber", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(Formatters.brl(pendingIn), style = MaterialTheme.typography.titleSmall, color = AmberWarn)
            }
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        listOf("Todos", "Receitas", "Despesas", "Pendentes").forEachIndexed { idx, lbl ->
          FilterChip(selected = filter == idx, onClick = { filter = idx }, label = { Text(lbl) })
        }
      }
    }

    if (displayed.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Filled.AccountBalanceWallet,
          title = "Sem lançamentos neste filtro",
          description = "Registre receitas de OS ou despesas da oficina pelo botão +."
        )
      }
    } else {
      items(displayed, key = { it.id }) { tx ->
        val isIncome = tx.type == TransactionType.RECEITA.name
        val isPaid = tx.status == TransactionStatus.PAGO.name
        val method = runCatching { PaymentMethod.valueOf(tx.paymentMethod).label }.getOrDefault(tx.paymentMethod)
        val accent = if (isIncome) EmeraldOk else RubyCrit

        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Surface(
              shape = MaterialTheme.shapes.small,
              color = accent.copy(alpha = 0.14f),
              modifier = Modifier.size(40.dp)
            ) {
              Icon(
                imageVector = if (isIncome) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.padding(10.dp)
              )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(tx.description, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text("${tx.category} • $method • ${Formatters.shortDate(tx.dueDate)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(
                  label = if (isPaid) "Pago" else "Pendente",
                  color = if (isPaid) EmeraldOk else AmberWarn,
                  modifier = Modifier.clickable { onToggleStatus(tx) }
                )
              }
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                "${if (isIncome) "+" else "-"}${Formatters.brl(tx.amount)}",
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Bold
              )
              Row {
                IconButton(onClick = { onEdit(tx) }) {
                  Icon(Icons.Filled.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { onDelete(tx) }) {
                  Icon(Icons.Filled.DeleteOutline, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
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
private fun ScheduleContent(
  appointments: List<AppointmentEntity>,
  customers: List<CustomerEntity>,
  vehicles: List<VehicleEntity>,
  onCycleStatus: (AppointmentEntity) -> Unit,
  onEdit: (AppointmentEntity) -> Unit,
  onDelete: (AppointmentEntity) -> Unit
) {
  val customerMap = remember(customers) { customers.associateBy { it.id } }
  val vehicleMap = remember(vehicles) { vehicles.associateBy { it.id } }

  if (appointments.isEmpty()) {
    EmptyStateCard(
      icon = Icons.Filled.CalendarMonth,
      title = "Agenda livre",
      description = "Agende revisões, alinhamentos, trocas de óleo e previsões de entrega.",
      modifier = Modifier.padding(16.dp)
    )
  } else {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      items(appointments, key = { it.id }) { appt ->
        val st = runCatching { AppointmentStatus.valueOf(appt.status) }.getOrDefault(AppointmentStatus.PENDENTE)
        val stColor = when (st) {
          AppointmentStatus.CONFIRMADO -> SteelBlue
          AppointmentStatus.PENDENTE -> AmberWarn
          AppointmentStatus.CONCLUIDO -> EmeraldOk
          AppointmentStatus.CANCELADO -> RubyCrit
        }
        val customerName = appt.customerId?.let { customerMap[it]?.name } ?: appt.customerNameFallback.ifBlank { "Cliente" }
        val vehicleDesc = appt.vehicleId?.let { vehicleMap[it]?.let { v -> "${v.brand} ${v.model} • ${Formatters.formatPlate(v.plate)}" } }
          ?: appt.vehicleDescFallback.ifBlank { "Veículo não especificado" }

        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = stColor, modifier = Modifier.size(18.dp))
                Text(Formatters.dateTime(appt.dateTime), style = MaterialTheme.typography.labelLarge, color = stColor)
              }
              StatusPill(label = st.label, color = stColor, modifier = Modifier.clickable { onCycleStatus(appt) })
            }
            Text(appt.serviceType, style = MaterialTheme.typography.titleMedium)
            Text("$customerName • $vehicleDesc", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (appt.notes.isNotBlank()) {
              Text(appt.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
              TextButton(onClick = { onCycleStatus(appt) }) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Avançar Status")
              }
              IconButton(onClick = { onEdit(appt) }) {
                Icon(Icons.Filled.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.secondary)
              }
              IconButton(onClick = { onDelete(appt) }) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TransactionFormDialog(
  existing: FinancialTransactionEntity?,
  onSave: (FinancialTransactionEntity) -> Unit,
  onDismiss: () -> Unit
) {
  var type by remember { mutableStateOf(existing?.type?.let { runCatching { TransactionType.valueOf(it) }.getOrNull() } ?: TransactionType.RECEITA) }
  var category by remember { mutableStateOf(existing?.category ?: "Ordem de Serviço") }
  var description by remember { mutableStateOf(existing?.description.orEmpty()) }
  var amount by remember { mutableStateOf(existing?.amount?.toString().orEmpty()) }
  var method by remember { mutableStateOf(existing?.paymentMethod?.let { runCatching { PaymentMethod.valueOf(it) }.getOrNull() } ?: PaymentMethod.PIX) }
  var status by remember { mutableStateOf(existing?.status?.let { runCatching { TransactionStatus.valueOf(it) }.getOrNull() } ?: TransactionStatus.PAGO) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Novo Lançamento" else "Editar Lançamento") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TransactionType.entries.forEach { t ->
            FilterChip(selected = type == t, onClick = {
              type = t
              if (existing == null) category = if (t == TransactionType.RECEITA) "Ordem de Serviço" else "Compra de Peças"
            }, label = { Text(t.label) })
          }
        }
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descrição *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoria") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Valor (R$) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Forma de Pagamento", style = MaterialTheme.typography.labelLarge)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          PaymentMethod.entries.forEach { m ->
            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.label) })
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TransactionStatus.entries.forEach { s ->
            FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) })
          }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
      }
    },
    confirmButton = {
      Button(onClick = {
        val v = Formatters.parseDouble(amount)
        if (description.isBlank() || v <= 0.0) {
          error = "Informe descrição e valor maior que zero."
        } else {
          val now = System.currentTimeMillis()
          onSave(
            (existing ?: FinancialTransactionEntity(type = type.name, category = category, description = description, amount = v, paymentMethod = method.name, status = status.name)).copy(
              type = type.name,
              category = category.trim().ifBlank { "Geral" },
              description = description.trim(),
              amount = v,
              paymentMethod = method.name,
              status = status.name,
              paidDate = if (status == TransactionStatus.PAGO) (existing?.paidDate ?: now) else null
            )
          )
        }
      }) { Text("Salvar") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppointmentFormDialog(
  existing: AppointmentEntity?,
  customers: List<CustomerEntity>,
  vehicles: List<VehicleEntity>,
  onSave: (AppointmentEntity) -> Unit,
  onDismiss: () -> Unit
) {
  var serviceType by remember { mutableStateOf(existing?.serviceType ?: "Revisão Preventiva") }
  var selectedCustomerId by remember { mutableStateOf(existing?.customerId) }
  var customerDropdown by remember { mutableStateOf(false) }
  var fallbackName by remember { mutableStateOf(existing?.customerNameFallback.orEmpty()) }
  var fallbackVehicle by remember { mutableStateOf(existing?.vehicleDescFallback.orEmpty()) }
  var daysAhead by remember { mutableStateOf("1") }
  var hourStr by remember { mutableStateOf("09") }
  var status by remember { mutableStateOf(existing?.status?.let { runCatching { AppointmentStatus.valueOf(it) }.getOrNull() } ?: AppointmentStatus.CONFIRMADO) }
  var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Novo Agendamento" else "Editar Agendamento") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = serviceType, onValueChange = { serviceType = it }, label = { Text("Serviço *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("Revisão", "Troca de Óleo", "Alinhamento", "Entrega OS").forEach { preset ->
            FilterChip(selected = serviceType == preset, onClick = { serviceType = preset }, label = { Text(preset) })
          }
        }
        if (customers.isNotEmpty()) {
          ExposedDropdownMenuBox(expanded = customerDropdown, onExpandedChange = { customerDropdown = !customerDropdown }) {
            OutlinedTextField(
              value = customers.firstOrNull { it.id == selectedCustomerId }?.name ?: "Cliente avulso",
              onValueChange = {},
              readOnly = true,
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerDropdown) },
              modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
            )
            ExposedDropdownMenu(expanded = customerDropdown, onDismissRequest = { customerDropdown = false }) {
              DropdownMenuItem(text = { Text("Cliente avulso") }, onClick = { selectedCustomerId = null; customerDropdown = false })
              customers.forEach { c ->
                DropdownMenuItem(text = { Text(c.name) }, onClick = { selectedCustomerId = c.id; customerDropdown = false })
              }
            }
          }
        }
        if (selectedCustomerId == null) {
          OutlinedTextField(value = fallbackName, onValueChange = { fallbackName = it }, label = { Text("Nome do cliente") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = fallbackVehicle, onValueChange = { fallbackVehicle = it }, label = { Text("Veículo / Placa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = daysAhead, onValueChange = { daysAhead = it.filter { c -> c.isDigit() } }, label = { Text("Daqui a (dias)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = hourStr, onValueChange = { hourStr = it.filter { c -> c.isDigit() }.take(2) }, label = { Text("Hora (0-23)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          AppointmentStatus.entries.forEach { st ->
            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) })
          }
        }
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Observações") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
      }
    },
    confirmButton = {
      Button(onClick = {
        if (serviceType.isBlank()) {
          error = "Informe o tipo de serviço."
        } else {
          val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysAhead.toIntOrNull() ?: 1)
            set(Calendar.HOUR_OF_DAY, (hourStr.toIntOrNull() ?: 9).coerceIn(0, 23))
            set(Calendar.MINUTE, 0)
          }
          val vehId = selectedCustomerId?.let { cid -> vehicles.firstOrNull { it.customerId == cid }?.id }
          onSave(
            (existing ?: AppointmentEntity(serviceType = serviceType, dateTime = cal.timeInMillis, status = status.name)).copy(
              customerId = selectedCustomerId,
              vehicleId = vehId,
              customerNameFallback = fallbackName.trim(),
              vehicleDescFallback = fallbackVehicle.trim(),
              serviceType = serviceType.trim(),
              dateTime = if (existing == null) cal.timeInMillis else existing.dateTime,
              status = status.name,
              notes = notes.trim()
            )
          )
        }
      }) { Text("Salvar") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
  )
}
