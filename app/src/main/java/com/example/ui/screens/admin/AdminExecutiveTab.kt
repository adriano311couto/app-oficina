package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ApprovalRequestEntity
import com.example.data.local.FinancialTransactionEntity
import com.example.data.local.PartEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.TeamEntity
import com.example.data.local.UserEntity
import com.example.data.local.WorkshopEntity
import com.example.data.model.ApprovalStatus
import com.example.data.model.OsStatus
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategorySlice
import com.example.ui.components.ChartPalette
import com.example.ui.components.MonthlyBarComparisonChart
import com.example.ui.components.MonthlyFinancialPoint
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.ui.theme.VioletWait
import com.example.util.Formatters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AdminExecutiveTab(
  workshops: List<WorkshopEntity>,
  users: List<UserEntity>,
  teams: List<TeamEntity>,
  orders: List<ServiceOrderFull>,
  transactions: List<FinancialTransactionEntity>,
  parts: List<PartEntity>,
  approvals: List<ApprovalRequestEntity>,
  onOpenApprovals: () -> Unit,
  onEnterWorkshop: (Long) -> Unit,
  onViewInvoice: (WorkshopEntity) -> Unit,
  onRenewWorkshop: (WorkshopEntity) -> Unit,
  onNewWorkshop: () -> Unit,
  onNewUser: () -> Unit
) {
  var periodDays by remember { mutableIntStateOf(30) } // 1 = hoje, 30, 90, 0 = tudo
  var selectedWsId by remember { mutableStateOf<Long?>(null) }
  var selectedTeamId by remember { mutableStateOf<Long?>(null) }

  val now = remember { System.currentTimeMillis() }
  val startCutoff = remember(periodDays, now) {
    when (periodDays) {
      1 -> Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis
      0 -> 0L
      else -> now - periodDays.toLong() * 86_400_000L
    }
  }

  val filteredOrders = remember(orders, selectedWsId, startCutoff) {
    orders.filter { f ->
      (selectedWsId == null || f.order.workshopId == selectedWsId) &&
        (startCutoff == 0L || f.order.createdAt >= startCutoff)
    }
  }

  val filteredTx = remember(transactions, selectedWsId, startCutoff) {
    transactions.filter { tx ->
      (selectedWsId == null || tx.workshopId == selectedWsId) &&
        (startCutoff == 0L || tx.timestamp >= startCutoff)
    }
  }

  val filteredParts = remember(parts, selectedWsId) {
    parts.filter { selectedWsId == null || it.workshopId == selectedWsId }
  }

  val openOs = filteredOrders.count { runCatching { OsStatus.valueOf(it.order.status).isOpen }.getOrDefault(true) }
  val waitingApprovalOs = filteredOrders.count {
    it.order.status == OsStatus.ORCAMENTO.name
  }
  val inProgressOs = filteredOrders.count { it.order.status == OsStatus.EM_EXECUCAO.name }
  val doneOs = filteredOrders.count { it.order.status == OsStatus.PRONTO_ENTREGUE.name }

  val grossRevenue = filteredTx
    .filter { it.type == TransactionType.RECEITA.name && it.status == TransactionStatus.PAGO.name }
    .sumOf { it.amount }
  val totalExpenses = filteredTx
    .filter { it.type == TransactionType.DESPESA.name && it.status == TransactionStatus.PAGO.name }
    .sumOf { it.amount }
  val netRevenue = grossRevenue - totalExpenses
  val ticketMedio = if (doneOs > 0) {
    filteredOrders.filter { it.order.status == OsStatus.PRONTO_ENTREGUE.name }.sumOf { it.total } / doneOs
  } else 0.0
  val criticalParts = filteredParts.count { it.currentStock <= it.minStock }
  val pendingApprovals = approvals.count {
    it.status == ApprovalStatus.PENDENTE.name && (selectedWsId == null || it.workshopId == selectedWsId)
  }

  val monthlyPoints = remember(transactions, selectedWsId) {
    buildMonthlySeries(transactions.filter { selectedWsId == null || it.workshopId == selectedWsId })
  }

  val statusSlices = remember(filteredOrders) {
    val totalVal = filteredOrders.size.toDouble().coerceAtLeast(1.0)
    OsStatus.entries.mapIndexedNotNull { idx, status ->
      val count = filteredOrders.count { it.order.status == status.name }
      if (count == 0) null
      else CategorySlice(
        label = status.shortLabel,
        amount = count.toDouble(),
        percent = (count / totalVal) * 100.0,
        color = ChartPalette[idx % ChartPalette.size]
      )
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isWide = maxWidth >= 800.dp

    LazyColumn(
      contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize()
    ) {
      // Filters row
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf(1 to "Hoje", 30 to "30 dias", 90 to "90 dias", 0 to "Tudo").forEach { (days, label) ->
              FilterChip(selected = periodDays == days, onClick = { periodDays = days }, label = { Text(label) })
            }
          }
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            FilterChip(
              selected = selectedWsId == null,
              onClick = { selectedWsId = null; selectedTeamId = null },
              label = { Text("Todas unidades (${workshops.size})") }
            )
            workshops.forEach { ws ->
              FilterChip(
                selected = selectedWsId == ws.id,
                onClick = { selectedWsId = ws.id; selectedTeamId = null },
                label = { Text(ws.tradeName.take(18)) }
              )
            }
            teams.filter { selectedWsId == null || it.workshopId == selectedWsId }.forEach { t ->
              FilterChip(
                selected = selectedTeamId == t.id,
                onClick = { selectedTeamId = if (selectedTeamId == t.id) null else t.id },
                label = { Text("Eq.: ${t.name.take(14)}") }
              )
            }
          }
        }
      }

      // Pending Approvals CTA Banner
      if (pendingApprovals > 0) {
        item {
          Surface(
            color = AmberWarn.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(16.dp),
            onClick = onOpenApprovals,
            modifier = Modifier.fillMaxWidth().testTag("exec_pending_approvals_banner")
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Icon(Icons.Filled.Approval, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(28.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  "$pendingApprovals aprovação(ões) pendente(s)",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Black,
                  color = AmberWarn
                )
                Text(
                  "Descontos acima do limite ou ajustes aguardando sua decisão.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Text("Revisar", fontWeight = FontWeight.Black, color = AmberWarn)
            }
          }
        }
      }

      // KPI Grid (4 cols wide, 2 cols compact)
      item {
        if (isWide) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              AdminKpiCard("OS em Aberto", "$openOs", "$inProgressOs em exec.", Icons.Filled.Assignment, SteelBlue, Modifier.weight(1f))
              AdminKpiCard("Aguardando Aprov.", "$waitingApprovalOs", "orçam./aprov.", Icons.Filled.Approval, AmberWarn, Modifier.weight(1f))
              AdminKpiCard("Finalizadas", "$doneOs", "no período", Icons.Filled.CheckCircle, EmeraldOk, Modifier.weight(1f))
              AdminKpiCard("Estoque Crítico", "$criticalParts", "abaixo do mín.", Icons.Filled.Inventory2, if (criticalParts > 0) RubyCrit else EmeraldOk, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              AdminKpiCard("Faturamento Bruto", Formatters.brl(grossRevenue), "receitas pagas", Icons.Filled.Payments, EmeraldOk, Modifier.weight(1f))
              AdminKpiCard("Resultado Líquido", Formatters.brl(netRevenue), "bruto − despesas", Icons.Filled.TrendingUp, if (netRevenue >= 0) EmeraldOk else RubyCrit, Modifier.weight(1f))
              AdminKpiCard("Ticket Médio", Formatters.brl(ticketMedio), "por OS entregue", Icons.Filled.ReceiptLong, RacingOrange, Modifier.weight(1f))
              AdminKpiCard("Equipe Ativa", "${users.count { it.active }} / ${users.size}", "${teams.size} equipes", Icons.Filled.Store, VioletWait, Modifier.weight(1f))
            }
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              AdminKpiCard("OS Abertas", "$openOs", "$inProgressOs em execução", Icons.Filled.Assignment, SteelBlue, Modifier.weight(1f))
              AdminKpiCard("Aguard. Aprov.", "$waitingApprovalOs", "$doneOs finalizadas", Icons.Filled.Approval, AmberWarn, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              AdminKpiCard("Fat. Bruto", Formatters.brl(grossRevenue), "Líq.: ${Formatters.brl(netRevenue)}", Icons.Filled.Payments, EmeraldOk, Modifier.weight(1f))
              AdminKpiCard("Ticket Médio", Formatters.brl(ticketMedio), "$criticalParts peça(s) crít.", Icons.Filled.ReceiptLong, if (criticalParts > 0) RubyCrit else RacingOrange, Modifier.weight(1f))
            }
          }
        }
      }

      // Quick Actions
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          Button(
            onClick = onNewUser,
            colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_quick_new_user")
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Novo Usuário", fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onNewWorkshop,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_quick_new_workshop")
          ) {
            Icon(Icons.Filled.Store, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Nova Unidade", fontWeight = FontWeight.Bold)
          }
        }
      }

      // Side-by-side charts on desktop/tablet, stacked on mobile
      item {
        if (isWide) {
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            ChartCard("Fluxo Mensal Consolidado", Modifier.weight(1.35f)) {
              MonthlyBarComparisonChart(data = monthlyPoints, includePending = false)
            }
            ChartCard("Distribuição de OS", Modifier.weight(1f)) {
              CategoryDonutChart(slices = statusSlices, centerTitle = "Total OS")
            }
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ChartCard("Fluxo Mensal Consolidado", Modifier.fillMaxWidth()) {
              MonthlyBarComparisonChart(data = monthlyPoints, includePending = false)
            }
            ChartCard("Distribuição de OS", Modifier.fillMaxWidth()) {
              CategoryDonutChart(slices = statusSlices, centerTitle = "Total OS")
            }
          }
        }
      }

      item {
        Text(
          text = "Unidades em Operação (${workshops.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Black,
          modifier = Modifier.padding(top = 6.dp)
        )
      }

      items(workshops, key = { it.id }) { ws ->
        val wsUsers = users.count { it.workshopId == ws.id }
        val wsOrders = orders.count { it.order.workshopId == ws.id }
        val wsRev = transactions
          .filter { it.workshopId == ws.id && it.type == TransactionType.RECEITA.name && it.status == TransactionStatus.PAGO.name }
          .sumOf { it.amount }
        val expired = ws.isSubscriptionExpired()
        val dueColor = when {
          expired -> RubyCrit
          ws.daysUntilDue() <= 7L -> AmberWarn
          else -> EmeraldOk
        }

        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (ws.active) RacingOrange.copy(alpha = 0.14f) else RubyCrit.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(Icons.Filled.Store, contentDescription = null, tint = if (ws.active) RacingOrange else RubyCrit)
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(ws.tradeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  StatusPill(if (ws.isHeadquarters) "Matriz" else "Filial", if (ws.isHeadquarters) VioletWait else SteelBlue)
                }
                Text(
                  "$wsUsers usuário(s) • $wsOrders OS • Fat. ${Formatters.brl(wsRev)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              StatusPill(if (ws.active) "Ativa" else "Suspensa", if (ws.active) EmeraldOk else RubyCrit)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              StatusPill(ws.invoiceCode(), VioletWait)
              StatusPill("${Formatters.brl(ws.monthlyFee)}/mês", SteelBlue)
              StatusPill(ws.subscriptionStatusLabel(), dueColor)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedButton(
                onClick = { onViewInvoice(ws) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
              ) {
                Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Nota")
              }
              Button(
                onClick = { onRenewWorkshop(ws) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1.1f).height(48.dp)
              ) {
                Icon(Icons.Filled.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("+30d", fontWeight = FontWeight.Bold)
              }
              Button(
                onClick = { onEnterWorkshop(ws.id) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1.2f).height(48.dp).testTag("admin_enter_workshop_${ws.id}")
              ) {
                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Entrar", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ChartCard(
  title: String,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
      content()
    }
  }
}

private fun buildMonthlySeries(txs: List<FinancialTransactionEntity>): List<MonthlyFinancialPoint> {
  val ptBr = Locale("pt", "BR")
  val keyFmt = SimpleDateFormat("yyyy-MM", ptBr)
  val shortFmt = SimpleDateFormat("MMM", ptBr)
  val fullFmt = SimpleDateFormat("MMMM yyyy", ptBr)
  val cal = Calendar.getInstance()
  cal.set(Calendar.DAY_OF_MONTH, 1)
  cal.add(Calendar.MONTH, -5)

  val buckets = LinkedHashMap<String, Triple<String, String, MutableList<FinancialTransactionEntity>>>()
  repeat(6) {
    val d = cal.time
    val key = keyFmt.format(d)
    buckets[key] = Triple(
      shortFmt.format(d).replace(".", "").uppercase(ptBr),
      fullFmt.format(d).replaceFirstChar { it.uppercase(ptBr) },
      mutableListOf()
    )
    cal.add(Calendar.MONTH, 1)
  }

  txs.forEach { tx ->
    val key = keyFmt.format(Date(tx.timestamp))
    buckets[key]?.third?.add(tx)
  }

  return buckets.entries.map { (key, triple) ->
    val list = triple.third
    MonthlyFinancialPoint(
      yearMonthKey = key,
      shortLabel = triple.first,
      fullLabel = triple.second,
      revenuePaid = list.filter { it.type == TransactionType.RECEITA.name && it.status == TransactionStatus.PAGO.name }.sumOf { it.amount },
      revenuePending = list.filter { it.type == TransactionType.RECEITA.name && it.status != TransactionStatus.PAGO.name }.sumOf { it.amount },
      expensePaid = list.filter { it.type == TransactionType.DESPESA.name && it.status == TransactionStatus.PAGO.name }.sumOf { it.amount },
      expensePending = list.filter { it.type == TransactionType.DESPESA.name && it.status != TransactionStatus.PAGO.name }.sumOf { it.amount }
    )
  }
}
