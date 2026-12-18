package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppointmentEntity
import com.example.data.local.PartEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.WorkshopSettingsEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.OsStatus
import com.example.data.model.ThemeMode
import com.example.data.model.osStatusColor
import com.example.ui.components.MercosulPlateBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.util.Formatters
import java.util.Calendar

@Composable
fun DashboardScreen(
  settings: WorkshopSettingsEntity,
  serviceOrders: List<ServiceOrderFull>,
  parts: List<PartEntity>,
  appointments: List<AppointmentEntity>,
  onNewOs: () -> Unit,
  onNewCustomer: () -> Unit,
  onNewQuickQuote: () -> Unit,
  onOpenOrdersWithFilter: (OsStatus?) -> Unit,
  onOpenOrder: (Long) -> Unit,
  onOpenLowStock: () -> Unit,
  onOpenSchedule: () -> Unit,
  onToggleTheme: (ThemeMode) -> Unit,
  modifier: Modifier = Modifier
) {
  val systemDark = isSystemInDarkTheme()
  val isDark = when (settings.themeMode) {
    ThemeMode.DARK.name -> true
    ThemeMode.LIGHT.name -> false
    else -> systemDark
  }

  val startOfToday = remember {
    Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }
  val now = System.currentTimeMillis()

  val openOrders = serviceOrders.filter {
    val st = runCatching { OsStatus.valueOf(it.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
    st.isOpen
  }
  val waitingApproval = serviceOrders.filter { it.order.status == OsStatus.ORCAMENTO.name }
  val inExecution = serviceOrders.filter { it.order.status == OsStatus.EM_EXECUCAO.name }
  val finishedToday = serviceOrders.filter {
    it.order.status == OsStatus.PRONTO_ENTREGUE.name && it.order.updatedAt >= startOfToday
  }
  val realizedRevenue = serviceOrders
    .filter { it.order.status == OsStatus.PRONTO_ENTREGUE.name }
    .sumOf { it.total }
  val expectedRevenue = openOrders.sumOf { it.total }
  val totalProjection = (realizedRevenue + expectedRevenue).coerceAtLeast(1.0)

  val lowStockParts = parts.filter { it.currentStock <= it.minStock }
  val overdueQuotes = waitingApproval.filter { (now - it.order.createdAt) >= 86_400_000L }
  val pendingAppointments = appointments.filter {
    it.status == AppointmentStatus.CONFIRMADO.name || it.status == AppointmentStatus.PENDENTE.name
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Hero Banner Card
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(158.dp)
          .clip(MaterialTheme.shapes.large)
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_workshop_banner),
          contentDescription = "Oficina automotiva AutoGest",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize()
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(
                  Color(0x660F172A),
                  Color(0xE60B1120)
                )
              )
            )
        )
        IconButton(
          onClick = { onToggleTheme(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK) },
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(10.dp)
            .background(Color.Black.copy(alpha = 0.4f), CircleShape)
            .testTag("dashboard_theme_toggle")
        ) {
          Icon(
            imageVector = if (isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
            contentDescription = if (isDark) "Ativar modo claro" else "Ativar modo escuro",
            tint = Color.White
          )
        }
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(18.dp)
        ) {
          Surface(
            color = RacingOrange,
            shape = RoundedCornerShape(99.dp)
          ) {
            Text(
              text = "PAINEL DA OFICINA",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text = settings.tradeName,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${openOrders.size} OS em andamento • ${Formatters.date(now)}",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFCBD5E1)
          )
        }
      }
    }

    // Quick Action Buttons (Large & Mechanic-friendly)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onNewOs,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("quick_new_os_button"),
          shape = MaterialTheme.shapes.medium,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
          Icon(Icons.Filled.Add, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Nova Ordem de Serviço", style = MaterialTheme.typography.titleSmall)
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          QuickActionTile(
            icon = Icons.Filled.PersonAdd,
            label = "Cliente / Veículo",
            color = SteelBlue,
            onClick = onNewCustomer,
            modifier = Modifier.weight(1f).testTag("quick_new_customer_button")
          )
          QuickActionTile(
            icon = Icons.Filled.RequestQuote,
            label = "Orçamento Rápido",
            color = AmberWarn,
            onClick = onNewQuickQuote,
            modifier = Modifier.weight(1f).testTag("quick_new_quote_button")
          )
        }
      }
    }

    // Revenue Summary Card
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = EmeraldOk.copy(alpha = 0.14f),
                modifier = Modifier.size(36.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = EmeraldOk)
                }
              }
              Column {
                Text("Faturamento", style = MaterialTheme.typography.titleSmall)
                Text("Realizado vs previsto em OS", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
            Text(
              text = Formatters.brl(realizedRevenue + expectedRevenue),
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.primary
            )
          }
          LinearProgressIndicator(
            progress = { (realizedRevenue / totalProjection).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier
              .fillMaxWidth()
              .height(8.dp)
              .clip(RoundedCornerShape(99.dp)),
            color = EmeraldOk,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
              Text("Realizado (Entregues)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(Formatters.brl(realizedRevenue), style = MaterialTheme.typography.titleSmall, color = EmeraldOk)
            }
            Column(horizontalAlignment = Alignment.End) {
              Text("Previsto (Em aberto)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(Formatters.brl(expectedRevenue), style = MaterialTheme.typography.titleSmall, color = SteelBlue)
            }
          }
        }
      }
    }

    // KPI Grid (2x2)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "Resumo do Dia", actionLabel = "Ver OS", onAction = { onOpenOrdersWithFilter(null) })
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          KpiCard(
            title = "OS em Aberto",
            value = openOrders.size.toString(),
            icon = Icons.Filled.Description,
            accent = SteelBlue,
            onClick = { onOpenOrdersWithFilter(null) },
            modifier = Modifier.weight(1f)
          )
          KpiCard(
            title = "Aguard. Aprovação",
            value = waitingApproval.size.toString(),
            icon = Icons.Filled.Schedule,
            accent = AmberWarn,
            onClick = { onOpenOrdersWithFilter(OsStatus.ORCAMENTO) },
            modifier = Modifier.weight(1f)
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          KpiCard(
            title = "Em Execução",
            value = inExecution.size.toString(),
            icon = Icons.Filled.Build,
            accent = RacingOrange,
            onClick = { onOpenOrdersWithFilter(OsStatus.EM_EXECUCAO) },
            modifier = Modifier.weight(1f)
          )
          KpiCard(
            title = "Finalizadas Hoje",
            value = finishedToday.size.toString(),
            icon = Icons.Filled.CheckCircle,
            accent = EmeraldOk,
            onClick = { onOpenOrdersWithFilter(OsStatus.PRONTO_ENTREGUE) },
            modifier = Modifier.weight(1f)
          )
        }
      }
    }

    // Alerts Section
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = "Alertas Rápidos")
        AlertRowCard(
          icon = Icons.Filled.Inventory2,
          color = if (lowStockParts.isEmpty()) EmeraldOk else RubyCrit,
          title = if (lowStockParts.isEmpty()) "Estoque em dia" else "${lowStockParts.size} peça(s) em estoque mínimo/zerado",
          subtitle = if (lowStockParts.isEmpty()) "Todos os itens acima do limite" else lowStockParts.take(2).joinToString(" • ") { it.name },
          onClick = onOpenLowStock
        )
        AlertRowCard(
          icon = Icons.Filled.Warning,
          color = if (overdueQuotes.isEmpty()) EmeraldOk else AmberWarn,
          title = if (overdueQuotes.isEmpty()) "Sem orçamentos atrasados" else "${overdueQuotes.size} orçamento(s) aguardando há +24h",
          subtitle = if (overdueQuotes.isEmpty()) "Retornos dentro do prazo" else "Toque para contatar via WhatsApp",
          onClick = { onOpenOrdersWithFilter(OsStatus.ORCAMENTO) }
        )
        AlertRowCard(
          icon = Icons.Filled.EventAvailable,
          color = SteelBlue,
          title = "${pendingAppointments.size} agendamento(s) / entrega(s) na fila",
          subtitle = pendingAppointments.firstOrNull()?.let { "${it.serviceType} • ${Formatters.shortDate(it.dateTime)} ${Formatters.time(it.dateTime)}" } ?: "Agenda livre",
          onClick = onOpenSchedule
        )
      }
    }

    // Recent Active Orders
    if (openOrders.isNotEmpty()) {
      item {
        SectionHeader(
          title = "Ordens em Andamento",
          subtitle = "Toque para abrir vistoria, itens ou enviar PDF",
          actionLabel = "Todas",
          onAction = { onOpenOrdersWithFilter(null) }
        )
      }
      items(openOrders.take(4), key = { it.order.id }) { full ->
        val st = runCatching { OsStatus.valueOf(full.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
        val stColor = osStatusColor(st, isDark)
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenOrder(full.order.id) },
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            full.vehicle?.let { MercosulPlateBadge(plate = it.plate) }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("#${full.order.orderNumber}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                StatusPill(label = st.shortLabel, color = stColor)
              }
              Text(
                text = full.vehicle?.let { "${it.brand} ${it.model}" } ?: "Veículo",
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "${full.customer?.name ?: "Cliente"} • ${Formatters.brl(full.total)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              full.mechanic?.let { mech ->
                Text(
                  text = "Mec.: ${mech.name}",
                  style = MaterialTheme.typography.labelSmall,
                  color = SteelBlue,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }
  }
}

@Composable
private fun QuickActionTile(
  icon: ImageVector,
  label: String,
  color: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier
      .height(54.dp)
      .clip(MaterialTheme.shapes.medium)
      .clickable(onClick = onClick),
    color = color.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
    shape = MaterialTheme.shapes.medium
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center
    ) {
      Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
      Spacer(Modifier.width(8.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun KpiCard(
  title: String,
  value: String,
  icon: ImageVector,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.clickable(onClick = onClick),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(value, style = MaterialTheme.typography.displayMedium, color = accent)
        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.13f),
        modifier = Modifier.size(40.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
      }
    }
  }
}

@Composable
private fun AlertRowCard(
  icon: ImageVector,
  color: Color,
  title: String,
  subtitle: String,
  onClick: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, color.copy(alpha = 0.30f))
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.14f),
        modifier = Modifier.size(40.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(icon, contentDescription = null, tint = color)
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = color)
    }
  }
}
