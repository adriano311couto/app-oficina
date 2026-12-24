package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CustomerEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopSettingsEntity
import com.example.data.model.OsItemType
import com.example.data.model.OsStatus
import com.example.data.model.ThemeMode
import com.example.data.model.osStatusColor
import com.example.ui.components.CustomerWhatsAppReportDialog
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.SteelBlue
import com.example.util.ExportHelper
import com.example.util.Formatters

@Composable
fun ReportsSettingsScreen(
  subTab: Int,
  onSelectSubTab: (Int) -> Unit,
  orders: List<ServiceOrderFull>,
  customers: List<CustomerEntity> = emptyList(),
  vehicles: List<VehicleEntity> = emptyList(),
  settings: WorkshopSettingsEntity,
  onSaveSettings: (WorkshopSettingsEntity) -> Unit,
  onExportBackup: ((String) -> Unit) -> Unit,
  onResetSeed: () -> Unit,
  onClearAll: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(modifier = modifier.fillMaxSize()) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
      Text(
        if (subTab == 0) "Relatórios Gerenciais" else "Configurações da Oficina",
        style = MaterialTheme.typography.headlineMedium
      )
    }
    TabRow(selectedTabIndex = subTab) {
      Tab(
        selected = subTab == 0,
        onClick = { onSelectSubTab(0) },
        text = { Text("Relatórios") },
        icon = { Icon(Icons.Filled.Assessment, contentDescription = null, modifier = Modifier.size(18.dp)) }
      )
      Tab(
        selected = subTab == 1,
        onClick = { onSelectSubTab(1) },
        text = { Text("Configurações") },
        icon = { Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp)) }
      )
    }

    if (subTab == 0) {
      ReportsContent(
        orders = orders,
        customers = customers,
        vehicles = vehicles,
        settings = settings
      )
    } else {
      SettingsContent(
        settings = settings,
        onSaveSettings = onSaveSettings,
        onExportBackup = onExportBackup,
        onResetSeed = onResetSeed,
        onClearAll = onClearAll
      )
    }
  }
}

@Composable
private fun ReportsContent(
  orders: List<ServiceOrderFull>,
  customers: List<CustomerEntity>,
  vehicles: List<VehicleEntity>,
  settings: WorkshopSettingsEntity
) {
  val systemDark = isSystemInDarkTheme()
  val isDark = when (settings.themeMode) {
    ThemeMode.DARK.name -> true
    ThemeMode.LIGHT.name -> false
    else -> systemDark
  }
  var period by remember { mutableIntStateOf(0) } // 0=Todos, 1=30d, 2=7d
  var customerSearch by remember { mutableStateOf("") }
  var selectedWaCustomer by remember { mutableStateOf<CustomerEntity?>(null) }

  val filteredOrders = remember(orders, period) {
    val now = System.currentTimeMillis()
    val day = 86_400_000L
    when (period) {
      1 -> orders.filter { it.order.createdAt >= now - 30 * day }
      2 -> orders.filter { it.order.createdAt >= now - 7 * day }
      else -> orders
    }
  }

  val nonCancelled = filteredOrders.filter { it.order.status != OsStatus.CANCELADO.name }
  val delivered = nonCancelled.filter { it.order.status == OsStatus.PRONTO_ENTREGUE.name }
  val totalRevenue = nonCancelled.sumOf { it.total }
  val avgTicket = if (nonCancelled.isNotEmpty()) totalRevenue / nonCancelled.size else 0.0

  val topServices = remember(nonCancelled) {
    nonCancelled.flatMap { it.items }
      .filter { it.itemType == OsItemType.SERVICO.name }
      .groupBy { it.description }
      .mapValues { (_, list) -> list.sumOf { it.quantity } }
      .entries.sortedByDescending { it.value }.take(5)
  }

  val topParts = remember(nonCancelled) {
    nonCancelled.flatMap { it.items }
      .filter { it.itemType == OsItemType.PECA.name }
      .groupBy { it.description }
      .mapValues { (_, list) -> list.sumOf { it.quantity } }
      .entries.sortedByDescending { it.value }.take(5)
  }

  val topCustomers = remember(nonCancelled) {
    nonCancelled.groupBy { it.customer?.name ?: "Cliente" }
      .mapValues { (_, list) -> list.size to list.sumOf { it.total } }
      .entries.sortedByDescending { it.value.first }.take(5)
  }

  val topMechanics = remember(nonCancelled) {
    nonCancelled.mapNotNull { full -> full.mechanic?.let { it.name to full } }
      .groupBy({ it.first }, { it.second })
      .mapValues { (_, list) ->
        Triple(list.size, list.sumOf { it.laborTotal }, list.sumOf { it.mechanicCommission })
      }
      .entries.sortedByDescending { it.value.second }.take(5)
  }

  val statusTotals = remember(filteredOrders) {
    OsStatus.entries.filter { it != OsStatus.CANCELADO }.map { st ->
      st to filteredOrders.filter { it.order.status == st.name }.sumOf { it.total }
    }
  }
  val maxStatusVal = (statusTotals.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Todo Período", "30 dias", "7 dias").forEachIndexed { idx, lbl ->
          FilterChip(selected = period == idx, onClick = { period = idx }, label = { Text(lbl) })
        }
      }
    }

    // KPI Row
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ReportKpiCard("Faturamento Total", Formatters.brl(totalRevenue), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        ReportKpiCard("Ticket Médio", Formatters.brl(avgTicket), SteelBlue, Modifier.weight(1f))
      }
    }
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ReportKpiCard("OS Entregues", delivered.size.toString(), EmeraldOk, Modifier.weight(1f))
        ReportKpiCard("Total de OS", nonCancelled.size.toString(), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
      }
    }

    // Bar Chart Canvas (Revenue by Status)
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Volume Financeiro por Status", style = MaterialTheme.typography.titleMedium)
          val barTrack = MaterialTheme.colorScheme.surfaceContainerHighest
          Canvas(
            modifier = Modifier
              .fillMaxWidth()
              .height(150.dp)
          ) {
            val count = statusTotals.size
            val slotW = size.width / count
            val barW = slotW * 0.56f
            statusTotals.forEachIndexed { idx, (st, amount) ->
              val x = idx * slotW + (slotW - barW) / 2f
              drawRoundRect(
                color = barTrack,
                topLeft = Offset(x, 0f),
                size = Size(barW, size.height),
                cornerRadius = CornerRadius(10f, 10f)
              )
              val barH = ((amount / maxStatusVal) * size.height).toFloat().coerceAtLeast(if (amount > 0) 14f else 0f)
              drawRoundRect(
                color = osStatusColor(st, isDark),
                topLeft = Offset(x, size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(10f, 10f)
              )
            }
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            statusTotals.forEach { (st, amount) ->
              Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(st.shortLabel.take(7), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                Text("R$ ${amount.toInt()}", style = MaterialTheme.typography.bodySmall, color = osStatusColor(st, isDark), maxLines = 1)
              }
            }
          }
        }
      }
    }

    // Top Services
    item {
      RankingCard(
        title = "Serviços Mais Realizados",
        items = topServices.map { it.key to "${Formatters.qty(it.value)}x" },
        values = topServices.map { it.value },
        accent = SteelBlue
      )
    }

    // Top Parts
    item {
      RankingCard(
        title = "Peças Mais Utilizadas",
        items = topParts.map { it.key to "${Formatters.qty(it.value)} un" },
        values = topParts.map { it.value },
        accent = MaterialTheme.colorScheme.primary
      )
    }

    // Top Customers
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Clientes que Mais Retornam", style = MaterialTheme.typography.titleMedium)
          if (topCustomers.isEmpty()) {
            Text("Sem dados suficientes no período.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          } else {
            topCustomers.forEachIndexed { idx, (name, pair) ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                  Surface(shape = CircleShape, color = EmeraldOk.copy(alpha = 0.14f), modifier = Modifier.size(26.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                      Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = EmeraldOk)
                    }
                  }
                  Column {
                    Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${pair.first} visita(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
                Text(Formatters.brl(pair.second), style = MaterialTheme.typography.titleSmall, color = EmeraldOk)
              }
            }
          }
        }
      }
    }

    // Mechanic Performance Ranking
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Desempenho por Mecânico", style = MaterialTheme.typography.titleMedium)
          if (topMechanics.isEmpty()) {
            Text(
              "Vincule mecânicos às OS para acompanhar produtividade e comissões.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            topMechanics.forEachIndexed { idx, (name, stats) ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f)
                ) {
                  Surface(shape = CircleShape, color = SteelBlue.copy(alpha = 0.14f), modifier = Modifier.size(26.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                      Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = SteelBlue)
                    }
                  }
                  Column {
                    Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                      "${stats.first} OS • MO: ${Formatters.brl(stats.second)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text("Comissão", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(Formatters.brl(stats.third), style = MaterialTheme.typography.titleSmall, color = SteelBlue)
                }
              }
            }
          }
        }
      }
    }

    // Individual WhatsApp Customer Reports
    item {
      val filteredCusts = remember(customers, customerSearch) {
        val q = customerSearch.trim().lowercase()
        if (q.isEmpty()) customers
        else customers.filter {
          it.name.lowercase().contains(q) || it.phone.contains(q)
        }
      }
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.4f))
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Chat, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(20.dp))
            Column {
              Text("Relatórios Individuais no WhatsApp", style = MaterialTheme.typography.titleMedium)
              Text(
                "Envie histórico completo, OS abertas ou extrato separado para cada cliente.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          if (customers.size > 3) {
            OutlinedTextField(
              value = customerSearch,
              onValueChange = { customerSearch = it },
              placeholder = { Text("Buscar cliente para enviar relatório...") },
              leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth()
            )
          }

          if (filteredCusts.isEmpty()) {
            Text(
              "Nenhum cliente cadastrado nesta oficina.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            filteredCusts.forEach { customer ->
              val cOrders = orders.filter {
                it.order.customerId == customer.id && it.order.status != OsStatus.CANCELADO.name
              }
              val cTotal = cOrders.sumOf { it.total }
              val cVehiclesCount = vehicles.count { it.customerId == customer.id }
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      customer.name,
                      style = MaterialTheme.typography.labelLarge,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      "${cVehiclesCount} veíc. • ${cOrders.size} OS • ${Formatters.brl(cTotal)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  Spacer(Modifier.width(8.dp))
                  Button(
                    onClick = { selectedWaCustomer = customer },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("report_wa_customer_${customer.id}")
                  ) {
                    Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("WhatsApp", fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  selectedWaCustomer?.let { customer ->
    CustomerWhatsAppReportDialog(
      customer = customer,
      vehicles = vehicles.filter { it.customerId == customer.id },
      allOrders = orders,
      settings = settings,
      onDismiss = { selectedWaCustomer = null }
    )
  }
}

@Composable
private fun ReportKpiCard(title: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
      Text(value, style = MaterialTheme.typography.headlineSmall, color = color, maxLines = 1)
    }
  }
}

@Composable
private fun RankingCard(
  title: String,
  items: List<Pair<String, String>>,
  values: List<Double>,
  accent: androidx.compose.ui.graphics.Color
) {
  val maxVal = (values.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium)
      if (items.isEmpty()) {
        Text("Sem dados suficientes no período.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      } else {
        items.forEachIndexed { idx, (label, badge) ->
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
              Text(badge, style = MaterialTheme.typography.labelLarge, color = accent)
            }
            LinearProgressIndicator(
              progress = { (values[idx] / maxVal).toFloat().coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp)),
              color = accent,
              trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsContent(
  settings: WorkshopSettingsEntity,
  onSaveSettings: (WorkshopSettingsEntity) -> Unit,
  onExportBackup: ((String) -> Unit) -> Unit,
  onResetSeed: () -> Unit,
  onClearAll: () -> Unit
) {
  val context = LocalContext.current
  var tradeName by remember(settings) { mutableStateOf(settings.tradeName) }
  var legalName by remember(settings) { mutableStateOf(settings.legalName) }
  var cnpj by remember(settings) { mutableStateOf(settings.cnpj) }
  var address by remember(settings) { mutableStateOf(settings.address) }
  var phone by remember(settings) { mutableStateOf(settings.phone) }
  var logoUri by remember(settings) { mutableStateOf(settings.logoUri) }
  var laborRate by remember(settings) { mutableStateOf(settings.defaultLaborRate.toString()) }
  var warrantyDays by remember(settings) { mutableStateOf(settings.defaultWarrantyDays.toString()) }
  var warrantyText by remember(settings) { mutableStateOf(settings.defaultWarrantyText) }
  var themeMode by remember(settings) {
    mutableStateOf(runCatching { ThemeMode.valueOf(settings.themeMode) }.getOrDefault(ThemeMode.SYSTEM))
  }

  var confirmReset by remember { mutableStateOf(false) }
  var confirmClear by remember { mutableStateOf(false) }

  LaunchedEffect(settings.id) {
    tradeName = settings.tradeName
    legalName = settings.legalName
    cnpj = settings.cnpj
    address = settings.address
    phone = settings.phone
    logoUri = settings.logoUri
    laborRate = settings.defaultLaborRate.toString()
    warrantyDays = settings.defaultWarrantyDays.toString()
    warrantyText = settings.defaultWarrantyText
  }

  val logoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      logoUri = uri.toString()
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          if (logoUri.isNotBlank()) {
            AsyncImage(
              model = logoUri,
              contentDescription = "Logo da oficina",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(64.dp).clip(CircleShape)
            )
          } else {
            Image(
              painter = painterResource(id = R.drawable.img_workshop_logo),
              contentDescription = "Logo padrão AutoGest",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(64.dp).clip(CircleShape)
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Logo / Cabeçalho OS e PDF", style = MaterialTheme.typography.titleSmall)
            OutlinedButton(onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
              Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Selecionar Logo")
            }
          }
        }
      }
    }

    item {
      Text("Aparência", style = MaterialTheme.typography.titleMedium)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeMode.entries.forEach { mode ->
          FilterChip(
            selected = themeMode == mode,
            onClick = {
              themeMode = mode
              onSaveSettings(settings.copy(themeMode = mode.name))
            },
            label = { Text(mode.label) }
          )
        }
      }
    }

    item {
      Text("Dados da Oficina", style = MaterialTheme.typography.titleMedium)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = tradeName, onValueChange = { tradeName = it }, label = { Text("Nome Fantasia") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = legalName, onValueChange = { legalName = it }, label = { Text("Razão Social") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = cnpj, onValueChange = { cnpj = it }, label = { Text("CNPJ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefone / WhatsApp") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Endereço completo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = laborRate, onValueChange = { laborRate = it }, label = { Text("Mão de Obra (R$/h)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = warrantyDays, onValueChange = { warrantyDays = it.filter { c -> c.isDigit() } }, label = { Text("Garantia (dias)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = warrantyText, onValueChange = { warrantyText = it }, label = { Text("Texto padrão de garantia") }, minLines = 3, modifier = Modifier.fillMaxWidth())
      }
    }

    item {
      Button(
        onClick = {
          onSaveSettings(
            settings.copy(
              tradeName = tradeName.trim(),
              legalName = legalName.trim(),
              cnpj = cnpj.trim(),
              address = address.trim(),
              phone = phone.trim(),
              logoUri = logoUri,
              defaultLaborRate = Formatters.parseDouble(laborRate),
              defaultWarrantyDays = warrantyDays.toIntOrNull() ?: 90,
              defaultWarrantyText = warrantyText.trim(),
              themeMode = themeMode.name
            )
          )
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_settings_button")
      ) {
        Icon(Icons.Filled.Save, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Salvar Configurações")
      }
    }

    item {
      HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
      Text("Dados e Backup", style = MaterialTheme.typography.titleMedium)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { onExportBackup { json -> ExportHelper.exportBackupJson(context, json) } },
          modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
          Icon(Icons.Filled.CloudDownload, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Exportar Backup (JSON)")
        }
        OutlinedButton(
          onClick = { confirmReset = true },
          modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
          Icon(Icons.Filled.RestartAlt, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Restaurar Dados de Exemplo (Seed)")
        }
        Button(
          onClick = { confirmClear = true },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
          Icon(Icons.Filled.DeleteForever, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Limpar Todos os Registros")
        }
      }
      Spacer(Modifier.height(20.dp))
    }
  }

  if (confirmReset) {
    AlertDialog(
      onDismissRequest = { confirmReset = false },
      title = { Text("Restaurar dados de exemplo?") },
      text = { Text("Os dados atuais serão substituídos pelos registros iniciais de demonstração da oficina.") },
      confirmButton = {
        Button(onClick = { onResetSeed(); confirmReset = false }) { Text("Restaurar") }
      },
      dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancelar") } }
    )
  }

  if (confirmClear) {
    AlertDialog(
      onDismissRequest = { confirmClear = false },
      title = { Text("Limpar todos os dados?") },
      text = { Text("Esta ação apagará permanentemente clientes, veículos, OS, peças, financeiro e agenda.") },
      confirmButton = {
        Button(
          onClick = { onClearAll(); confirmClear = false },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) { Text("Limpar Tudo") }
      },
      dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancelar") } }
    )
  }
}
