package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerEntity
import com.example.data.local.FinancialTransactionEntity
import com.example.data.local.JsonCodec
import com.example.data.local.MechanicEntity
import com.example.data.local.PartEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.StockMovementEntity
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopEntity
import com.example.data.model.OsStatus
import com.example.data.model.StockMoveType
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.util.Formatters

@Composable
fun AdminSupervisionTab(
  workshops: List<WorkshopEntity>,
  orders: List<ServiceOrderFull>,
  customers: List<CustomerEntity>,
  vehicles: List<VehicleEntity>,
  parts: List<PartEntity>,
  movements: List<StockMovementEntity>,
  mechanics: List<MechanicEntity>,
  transactions: List<FinancialTransactionEntity>
) {
  var subTab by remember { mutableIntStateOf(0) }
  var selectedWsId by remember { mutableStateOf<Long?>(null) }
  var query by remember { mutableStateOf("") }
  val wsMap = remember(workshops) { workshops.associateBy { it.id } }

  Column(modifier = Modifier.fillMaxSize()) {
    TabRow(selectedTabIndex = subTab) {
      Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("OS", maxLines = 1) })
      Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Clientes", maxLines = 1) })
      Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("Estoque", maxLines = 1) })
      Tab(selected = subTab == 3, onClick = { subTab = 3 }, text = { Text("Caixa", maxLines = 1) })
    }

    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Filtrar registros em todas as unidades...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
      )
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(selected = selectedWsId == null, onClick = { selectedWsId = null }, label = { Text("Todas unidades") })
        workshops.forEach { ws ->
          FilterChip(
            selected = selectedWsId == ws.id,
            onClick = { selectedWsId = if (selectedWsId == ws.id) null else ws.id },
            label = { Text(ws.tradeName.take(16)) }
          )
        }
      }
    }

    val q = query.trim().lowercase()
    when (subTab) {
      0 -> {
        val list = orders.filter { f ->
          (selectedWsId == null || f.order.workshopId == selectedWsId) &&
            (q.isEmpty() ||
              "#${f.order.orderNumber}".contains(q) ||
              (f.customer?.name?.lowercase()?.contains(q) == true) ||
              (f.vehicle?.plate?.lowercase()?.contains(q) == true))
        }
        LazyColumn(
          contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          items(list, key = { it.order.id }) { f ->
            val st = runCatching { OsStatus.valueOf(f.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
            val photos = JsonCodec.decodeStringList(f.order.photoUrisJson).size
            val wsName = wsMap[f.order.workshopId]?.tradeName ?: "Unidade #${f.order.workshopId}"
            SupervisionCard {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("OS #${f.order.orderNumber} • ${f.customer?.name ?: "Cliente"}", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                StatusPill(st.shortLabel, if (st == OsStatus.PRONTO_ENTREGUE) EmeraldOk else SteelBlue)
              }
              Text(
                "$wsName • ${f.vehicle?.let { "${it.brand} ${it.model} (${Formatters.formatPlate(it.plate)})" } ?: "Veículo -"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                  "Mec.: ${f.mechanic?.name ?: "-"} • ${f.items.size} item(ns) • $photos foto(s)",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(Formatters.brl(f.total), fontWeight = FontWeight.Black, color = RacingOrange)
              }
            }
          }
        }
      }

      1 -> {
        val vMap = vehicles.groupBy { it.customerId }
        val list = customers.filter { c ->
          (selectedWsId == null || c.workshopId == selectedWsId) &&
            (q.isEmpty() || c.name.lowercase().contains(q) || c.document.lowercase().contains(q))
        }
        LazyColumn(
          contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          items(list, key = { it.id }) { c ->
            val fleet = vMap[c.id].orEmpty()
            val cTotal = orders.filter { it.order.customerId == c.id }.sumOf { it.total }
            SupervisionCard {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(c.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StatusPill(if (c.isCompany) "PJ / Frota" else "PF", if (c.isCompany) RacingOrange else SteelBlue)
              }
              Text(
                "${Formatters.formatDocument(c.document)} • ${Formatters.formatPhone(c.phone)} • ${wsMap[c.workshopId]?.tradeName ?: "-"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${fleet.size} veículo(s): ${fleet.take(2).joinToString { Formatters.formatPlate(it.plate) }}", style = MaterialTheme.typography.labelSmall)
                Text(Formatters.brl(cTotal), fontWeight = FontWeight.Bold, color = EmeraldOk)
              }
            }
          }
        }
      }

      2 -> {
        val partMap = parts.associateBy { it.id }
        val critical = parts.filter { (selectedWsId == null || it.workshopId == selectedWsId) && it.currentStock <= it.minStock }
        val movList = movements.filter { m ->
          (selectedWsId == null || m.workshopId == selectedWsId) &&
            (q.isEmpty() ||
              (partMap[m.partId]?.name?.lowercase()?.contains(q) == true) ||
              m.performedByName.lowercase().contains(q) ||
              m.note.lowercase().contains(q))
        }
        LazyColumn(
          contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (critical.isNotEmpty()) {
            item {
              Text("Alertas de Estoque Mínimo (${critical.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = RubyCrit)
            }
            items(critical, key = { "crit_${it.id}" }) { p ->
              SupervisionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(p.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                  StatusPill("Crítico: ${Formatters.qty(p.currentStock)} / mín. ${Formatters.qty(p.minStock)}", RubyCrit)
                }
                Text("SKU ${p.sku} • ${wsMap[p.workshopId]?.tradeName ?: "-"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
          item {
            Text("Movimentações Recentes (${movList.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 6.dp))
          }
          items(movList.take(40), key = { "mov_${it.id}" }) { m ->
            val mt = runCatching { StockMoveType.valueOf(m.moveType).label }.getOrDefault(m.moveType)
            SupervisionCard {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(partMap[m.partId]?.name ?: "Peça #${m.partId}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StatusPill("$mt (${Formatters.qty(m.quantity)})", if (m.moveType == StockMoveType.ENTRADA.name) EmeraldOk else AmberWarn)
              }
              Text(
                "Por: ${m.performedByName.ifBlank { "Sistema" }} • ${Formatters.dateTime(m.timestamp)}" +
                  (if (m.note.isNotBlank()) "\n${m.note}" else ""),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      3 -> {
        val scopedTx = transactions.filter { selectedWsId == null || it.workshopId == selectedWsId }
        val recvPaid = scopedTx.filter { it.type == TransactionType.RECEITA.name && it.status == TransactionStatus.PAGO.name }.sumOf { it.amount }
        val recvOpen = scopedTx.filter { it.type == TransactionType.RECEITA.name && it.status != TransactionStatus.PAGO.name }.sumOf { it.amount }
        val expPaid = scopedTx.filter { it.type == TransactionType.DESPESA.name && it.status == TransactionStatus.PAGO.name }.sumOf { it.amount }
        val expOpen = scopedTx.filter { it.type == TransactionType.DESPESA.name && it.status != TransactionStatus.PAGO.name }.sumOf { it.amount }
        val scopedMechs = mechanics.filter { selectedWsId == null || it.workshopId == selectedWsId }

        LazyColumn(
          contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              SupervisionCard(Modifier.weight(1f)) {
                Text("Recebido / A Receber", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(Formatters.brl(recvPaid), fontWeight = FontWeight.Black, color = EmeraldOk)
                Text("Pendente: ${Formatters.brl(recvOpen)}", style = MaterialTheme.typography.labelSmall)
              }
              SupervisionCard(Modifier.weight(1f)) {
                Text("Pago / A Pagar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(Formatters.brl(expPaid), fontWeight = FontWeight.Black, color = RubyCrit)
                Text("Pendente: ${Formatters.brl(expOpen)}", style = MaterialTheme.typography.labelSmall)
              }
            }
          }
          item {
            Text("Comissões Automáticas por Mecânico", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 6.dp))
          }
          items(scopedMechs, key = { it.id }) { m ->
            val mOrders = orders.filter { it.order.mechanicId == m.id && it.order.status == OsStatus.PRONTO_ENTREGUE.name }
            val laborSum = mOrders.sumOf { it.laborTotal }
            val commission = laborSum * (m.commissionPercent.coerceIn(0.0, 100.0) / 100.0)
            SupervisionCard {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(m.name, fontWeight = FontWeight.Bold)
                  Text("${m.specialty} • ${mOrders.size} OS finalizada(s) • ${m.commissionPercent.toInt()}% sobre MO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(Formatters.brl(commission), fontWeight = FontWeight.Black, color = RacingOrange)
                  Text("MO: ${Formatters.brl(laborSum)}", style = MaterialTheme.typography.labelSmall)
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
private fun SupervisionCard(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      content()
    }
  }
}
