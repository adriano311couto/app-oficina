package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FinancialTransactionEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.ui.components.CashFlowAreaChart
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategorySlice
import com.example.ui.components.ChartPalette
import com.example.ui.components.MonthlyBarComparisonChart
import com.example.ui.components.MonthlyFinancialPoint
import com.example.ui.components.PaymentBreakdownItem
import com.example.ui.components.PaymentMethodBreakdownCard
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.util.Formatters
import java.util.Calendar
import java.util.Locale

private val ptBrShortMonths = arrayOf(
  "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
  "Jul", "Ago", "Set", "Out", "Nov", "Dez"
)

private val ptBrFullMonths = arrayOf(
  "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
  "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
)

private fun monthKeyFor(year: Int, monthZeroBased: Int): String =
  String.format(Locale.US, "%04d-%02d", year, monthZeroBased + 1)

private fun buildMonthlySeries(
  transactions: List<FinancialTransactionEntity>,
  monthsCount: Int
): List<MonthlyFinancialPoint> {
  val txByMonth = transactions.groupBy { tx ->
    val cal = Calendar.getInstance().apply { timeInMillis = tx.dueDate }
    monthKeyFor(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
  }

  val list = mutableListOf<MonthlyFinancialPoint>()
  for (offset in (monthsCount - 1) downTo 0) {
    val cal = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_MONTH, 1)
      add(Calendar.MONTH, -offset)
    }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)
    val key = monthKeyFor(year, month)
    val bucket = txByMonth[key].orEmpty()

    val revPaid = bucket.filter { it.type == TransactionType.RECEITA.name && it.status == TransactionStatus.PAGO.name }.sumOf { it.amount }
    val revPend = bucket.filter { it.type == TransactionType.RECEITA.name && it.status == TransactionStatus.PENDENTE.name }.sumOf { it.amount }
    val expPaid = bucket.filter { it.type == TransactionType.DESPESA.name && it.status == TransactionStatus.PAGO.name }.sumOf { it.amount }
    val expPend = bucket.filter { it.type == TransactionType.DESPESA.name && it.status == TransactionStatus.PENDENTE.name }.sumOf { it.amount }

    val shortLbl = ptBrShortMonths[month]
    val fullLbl = "${ptBrFullMonths[month]}/$year"
    list.add(
      MonthlyFinancialPoint(
        yearMonthKey = key,
        shortLabel = shortLbl,
        fullLabel = fullLbl,
        revenuePaid = revPaid,
        revenuePending = revPend,
        expensePaid = expPaid,
        expensePending = expPend
      )
    )
  }
  return list
}

@Composable
fun FinancialDashboardView(
  transactions: List<FinancialTransactionEntity>,
  onViewAllTransactions: () -> Unit,
  modifier: Modifier = Modifier
) {
  var monthsRange by remember { mutableIntStateOf(6) } // 3, 6, 12
  var includePending by remember { mutableStateOf(false) }
  var donutMode by remember { mutableIntStateOf(0) } // 0 = Despesas, 1 = Receitas

  val monthlySeries = remember(transactions, monthsRange) {
    buildMonthlySeries(transactions, monthsRange)
  }

  val rangeKeys = remember(monthlySeries) { monthlySeries.map { it.yearMonthKey }.toSet() }
  val rangeTransactions = remember(transactions, rangeKeys) {
    transactions.filter { tx ->
      val cal = Calendar.getInstance().apply { timeInMillis = tx.dueDate }
      monthKeyFor(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH)) in rangeKeys
    }
  }

  val totalRevenuePaid = remember(rangeTransactions) {
    rangeTransactions.filter { it.type == TransactionType.RECEITA.name && it.status == TransactionStatus.PAGO.name }.sumOf { it.amount }
  }
  val totalRevenuePending = remember(rangeTransactions) {
    rangeTransactions.filter { it.type == TransactionType.RECEITA.name && it.status == TransactionStatus.PENDENTE.name }.sumOf { it.amount }
  }
  val totalExpensePaid = remember(rangeTransactions) {
    rangeTransactions.filter { it.type == TransactionType.DESPESA.name && it.status == TransactionStatus.PAGO.name }.sumOf { it.amount }
  }
  val totalExpensePending = remember(rangeTransactions) {
    rangeTransactions.filter { it.type == TransactionType.DESPESA.name && it.status == TransactionStatus.PENDENTE.name }.sumOf { it.amount }
  }

  val activeRevenue = if (includePending) totalRevenuePaid + totalRevenuePending else totalRevenuePaid
  val activeExpense = if (includePending) totalExpensePaid + totalExpensePending else totalExpensePaid
  val netProfit = activeRevenue - activeExpense
  val marginPercent = if (activeRevenue > 0) (netProfit / activeRevenue) * 100.0 else 0.0

  // Month-over-month variation (current month vs previous month)
  val currentMonthRev = monthlySeries.lastOrNull()?.revenue(includePending) ?: 0.0
  val prevMonthRev = monthlySeries.getOrNull(monthlySeries.lastIndex - 1)?.revenue(includePending) ?: 0.0
  val revGrowthPct = if (prevMonthRev > 0.0) ((currentMonthRev - prevMonthRev) / prevMonthRev) * 100.0 else null

  val categorySlices = remember(rangeTransactions, donutMode, includePending) {
    val targetType = if (donutMode == 0) TransactionType.DESPESA.name else TransactionType.RECEITA.name
    val filtered = rangeTransactions.filter { tx ->
      tx.type == targetType && (includePending || tx.status == TransactionStatus.PAGO.name)
    }
    val total = filtered.sumOf { it.amount }
    if (total <= 0.0) {
      emptyList()
    } else {
      filtered.groupBy { it.category.ifBlank { "Outros" } }
        .entries
        .map { (cat, list) -> cat to list.sumOf { it.amount } }
        .sortedByDescending { it.second }
        .mapIndexed { idx, (cat, amount) ->
          CategorySlice(
            label = cat,
            amount = amount,
            percent = (amount / total) * 100.0,
            color = ChartPalette[idx % ChartPalette.size]
          )
        }
    }
  }

  val paymentBreakdown = remember(rangeTransactions, includePending) {
    val revenues = rangeTransactions.filter { tx ->
      tx.type == TransactionType.RECEITA.name && (includePending || tx.status == TransactionStatus.PAGO.name)
    }
    val total = revenues.sumOf { it.amount }
    if (total <= 0.0) {
      emptyList()
    } else {
      revenues.groupBy { it.paymentMethod }
        .entries
        .map { (methodRaw, list) ->
          val label = runCatching { PaymentMethod.valueOf(methodRaw).label }.getOrDefault(methodRaw)
          Triple(label, list.sumOf { it.amount }, list.size)
        }
        .sortedByDescending { it.second }
        .mapIndexed { idx, (label, amount, count) ->
          PaymentBreakdownItem(
            label = label,
            amount = amount,
            percent = (amount / total) * 100.0,
            count = count,
            color = ChartPalette[idx % ChartPalette.size]
          )
        }
    }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("financial_dashboard_list"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Controls row (Range + Mode)
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        listOf(3 to "3 Meses", 6 to "6 Meses", 12 to "12 Meses").forEach { (months, label) ->
          FilterChip(
            selected = monthsRange == months,
            onClick = { monthsRange = months },
            label = { Text(label) },
            modifier = Modifier.testTag("finance_range_${months}m")
          )
        }
        Spacer(Modifier.width(4.dp))
        FilterChip(
          selected = !includePending,
          onClick = { includePending = false },
          label = { Text("Realizado") }
        )
        FilterChip(
          selected = includePending,
          onClick = { includePending = true },
          label = { Text("Previsto") }
        )
      }
    }

    // 2. Hero Financial Summary Card
    item {
      val profitColor = if (netProfit >= 0) EmeraldOk else RubyCrit
      Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, profitColor.copy(alpha = 0.28f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.linearGradient(
                listOf(
                  profitColor.copy(alpha = 0.12f),
                  MaterialTheme.colorScheme.surface,
                  SteelBlue.copy(alpha = 0.06f)
                )
              )
            )
            .padding(18.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = if (includePending) "Resultado Previsto ($monthsRange meses)" else "Saldo Líquido Realizado ($monthsRange meses)",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = Formatters.brl(netProfit),
                  style = MaterialTheme.typography.displaySmall,
                  fontWeight = FontWeight.Black,
                  color = profitColor
                )
              }
              Surface(
                shape = RoundedCornerShape(99.dp),
                color = profitColor.copy(alpha = 0.16f)
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Icon(
                    imageVector = if (netProfit >= 0) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                    contentDescription = null,
                    tint = profitColor,
                    modifier = Modifier.size(16.dp)
                  )
                  Text(
                    text = "${String.format(Locale.forLanguageTag("pt-BR"), "%.1f", marginPercent)}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = profitColor
                  )
                }
              }
            }

            if (revGrowthPct != null) {
              val isUp = revGrowthPct >= 0.0
              val growthColor = if (isUp) EmeraldOk else RubyCrit
              Text(
                text = "${if (isUp) "+" else ""}${String.format(Locale.forLanguageTag("pt-BR"), "%.1f", revGrowthPct)}% nas receitas do mês atual vs. mês anterior",
                style = MaterialTheme.typography.bodySmall,
                color = growthColor,
                fontWeight = FontWeight.SemiBold
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              FinanceMiniKpi(
                label = "Receitas Pagas",
                value = Formatters.brl(totalRevenuePaid),
                accent = EmeraldOk,
                modifier = Modifier.weight(1f)
              )
              FinanceMiniKpi(
                label = "Despesas Pagas",
                value = Formatters.brl(totalExpensePaid),
                accent = RubyCrit,
                modifier = Modifier.weight(1f)
              )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              FinanceMiniKpi(
                label = "A Receber",
                value = Formatters.brl(totalRevenuePending),
                accent = AmberWarn,
                modifier = Modifier.weight(1f)
              )
              FinanceMiniKpi(
                label = "A Pagar",
                value = Formatters.brl(totalExpensePending),
                accent = SteelBlue,
                modifier = Modifier.weight(1f)
              )
            }
          }
        }
      }
    }

    // 3. Monthly Grouped Bar Chart (Receitas vs Despesas)
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
              Text("Receitas vs. Despesas Mensais", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                "Comparativo dos últimos $monthsRange meses (${if (includePending) "com pendentes" else "valores pagos"})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          MonthlyBarComparisonChart(
            data = monthlySeries,
            includePending = includePending
          )
        }
      }
    }

    // 4. Cumulative Cash Flow Area Chart
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.ShowChart, contentDescription = null, tint = SteelBlue)
            Column {
              Text("Evolução do Fluxo de Caixa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                "Saldo líquido acumulado mês a mês",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          CashFlowAreaChart(
            data = monthlySeries,
            includePending = includePending
          )
        }
      }
    }

    // 5. Category Distribution Donut Chart
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.PieChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text("Por Categoria", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              FilterChip(
                selected = donutMode == 0,
                onClick = { donutMode = 0 },
                label = { Text("Despesas") }
              )
              FilterChip(
                selected = donutMode == 1,
                onClick = { donutMode = 1 },
                label = { Text("Receitas") }
              )
            }
          }
          CategoryDonutChart(
            slices = categorySlices,
            centerTitle = if (donutMode == 0) "Total Despesas" else "Total Receitas"
          )
        }
      }
    }

    // 6. Payment Method Breakdown
    item {
      PaymentMethodBreakdownCard(items = paymentBreakdown)
    }

    // 7. Monthly Detail Table
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Resumo Mensal Detalhado", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text("Mês", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.1f))
            Text("Receita", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            Text("Despesa", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            Text("Saldo", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(1.1f))
          }
          HorizontalDivider()
          monthlySeries.reversed().forEach { pt ->
            val rev = pt.revenue(includePending)
            val exp = pt.expense(includePending)
            val bal = rev - exp
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                pt.fullLabel.substringBefore("/") + "/" + pt.yearMonthKey.substring(2, 4),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1.1f)
              )
              Text(
                Formatters.brl(rev),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = EmeraldOk,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.weight(1f)
              )
              Text(
                Formatters.brl(exp),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = RubyCrit,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.weight(1f)
              )
              Text(
                Formatters.brl(bal),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Bold,
                color = if (bal >= 0) EmeraldOk else RubyCrit,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.weight(1.1f)
              )
            }
          }
        }
      }
    }

    // 8. Jump to full transactions ledger
    item {
      OutlinedButton(
        onClick = onViewAllTransactions,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("open_transactions_ledger_button")
      ) {
        Text("Ver e Gerenciar Todos os Lançamentos (${transactions.size})")
        Spacer(Modifier.width(8.dp))
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
      }
    }
  }
}

@Composable
private fun FinanceMiniKpi(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = accent.copy(alpha = 0.09f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}
