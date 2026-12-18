package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.WorkshopEntity
import com.example.data.model.SubscriptionStatus
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.ui.theme.VioletWait
import com.example.util.ExportHelper
import com.example.util.Formatters
import java.text.SimpleDateFormat
import java.util.Locale

private fun subscriptionStatusColor(status: SubscriptionStatus): Color = when (status) {
  SubscriptionStatus.TRIAL -> VioletWait
  SubscriptionStatus.ATIVO -> EmeraldOk
  SubscriptionStatus.BLOQUEADO -> RubyCrit
  SubscriptionStatus.CANCELADO -> AmberWarn
}

@Composable
fun AdminSubscriptionsTab(
  workshops: List<WorkshopEntity>,
  trustedNowMs: Long,
  platformAdminWhatsapp: String,
  onSavePlatformWhatsapp: (String) -> Unit,
  onActivateContract: (WorkshopEntity, newDueDateMs: Long, label: String) -> Unit,
  onExtendTrial: (WorkshopEntity, extraDays: Int) -> Unit,
  onBlockNow: (WorkshopEntity) -> Unit,
  onUnblock: (WorkshopEntity) -> Unit
) {
  val context = LocalContext.current
  var query by remember { mutableStateOf("") }
  var filterIndex by remember { mutableIntStateOf(0) } // 0 Todos, 1 Trial, 2 Exp 48h, 3 Ativos, 4 Bloqueados
  var activateTarget by remember { mutableStateOf<WorkshopEntity?>(null) }
  var extendTarget by remember { mutableStateOf<WorkshopEntity?>(null) }
  var blockTarget by remember { mutableStateOf<WorkshopEntity?>(null) }
  var showWhatsappDialog by remember { mutableStateOf(false) }

  val trialCount = remember(workshops) { workshops.count { it.subscriptionStatus == SubscriptionStatus.TRIAL.name } }
  val expiring48Count = remember(workshops, trustedNowMs) { workshops.count { it.isExpiringWithin48h(trustedNowMs) } }
  val activeCount = remember(workshops) { workshops.count { it.subscriptionStatus == SubscriptionStatus.ATIVO.name } }
  val blockedCount = remember(workshops) { workshops.count { it.isBlockedOrCanceled() } }

  val filtered = remember(workshops, query, filterIndex, trustedNowMs) {
    val q = query.trim().lowercase()
    workshops.filter { ws ->
      val stOk = when (filterIndex) {
        1 -> ws.subscriptionStatus == SubscriptionStatus.TRIAL.name
        2 -> ws.isExpiringWithin48h(trustedNowMs)
        3 -> ws.subscriptionStatus == SubscriptionStatus.ATIVO.name
        4 -> ws.isBlockedOrCanceled()
        else -> true
      }
      val qOk = q.isEmpty() ||
        ws.tradeName.lowercase().contains(q) ||
        ws.cnpj.lowercase().contains(q) ||
        ws.email.lowercase().contains(q) ||
        ws.phone.lowercase().contains(q)
      stOk && qOk
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            "Clientes / Assinaturas (Trial e Contratos)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            "WhatsApp de renovação: ${Formatters.formatPhone(platformAdminWhatsapp)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        OutlinedButton(
          onClick = { showWhatsappDialog = true },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.height(48.dp).testTag("edit_platform_whatsapp_button")
        ) {
          Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("WhatsApp")
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        AdminKpiCard("Em Teste", "$trialCount", "Trial 7 dias", Icons.Filled.Autorenew, VioletWait, Modifier.weight(1f))
        AdminKpiCard("Exp. 48h", "$expiring48Count", "Atenção", Icons.Filled.Warning, AmberWarn, Modifier.weight(1f))
        AdminKpiCard("Ativos", "$activeCount", "Contrato", Icons.Filled.Verified, EmeraldOk, Modifier.weight(1f))
        AdminKpiCard("Bloqueados", "$blockedCount", "Retidos", Icons.Filled.Block, RubyCrit, Modifier.weight(1f))
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Buscar por empresa, CPF/CNPJ, WhatsApp ou e-mail...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("admin_subs_search")
      )

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(selected = filterIndex == 0, onClick = { filterIndex = 0 }, label = { Text("Todos (${workshops.size})") })
        FilterChip(selected = filterIndex == 1, onClick = { filterIndex = 1 }, label = { Text("Em Teste ($trialCount)") })
        FilterChip(selected = filterIndex == 2, onClick = { filterIndex = 2 }, label = { Text("Expirando 48h ($expiring48Count)") })
        FilterChip(selected = filterIndex == 3, onClick = { filterIndex = 3 }, label = { Text("Ativos ($activeCount)") })
        FilterChip(selected = filterIndex == 4, onClick = { filterIndex = 4 }, label = { Text("Bloqueados ($blockedCount)") })
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useTable = maxWidth >= 860.dp

      if (useTable) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
              Text("Empresa / CPF-CNPJ", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, modifier = Modifier.weight(1.7f))
              Text("Contato", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, modifier = Modifier.weight(1.4f))
              Text("Status", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, modifier = Modifier.weight(0.9f))
              Text("Início / Venc.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, modifier = Modifier.weight(1.2f))
              Text("Dias", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, modifier = Modifier.width(64.dp))
              Text("Ações", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, modifier = Modifier.width(260.dp))
            }
          }
          LazyColumn(contentPadding = PaddingValues(bottom = 96.dp), modifier = Modifier.fillMaxSize()) {
            items(filtered, key = { it.id }) { ws ->
              val st = ws.parsedSubscriptionStatus()
              val color = subscriptionStatusColor(st)
              val days = ws.daysUntilDue(trustedNowMs)
              val startDate = if (ws.trialStartDate > 0L) ws.trialStartDate else ws.createdAt

              Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(modifier = Modifier.weight(1.7f)) {
                      Text(ws.tradeName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      Text(ws.cnpj.ifBlank { "Sem doc." }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(modifier = Modifier.weight(1.4f)) {
                      Text(Formatters.formatPhone(ws.phone).ifBlank { "-" }, style = MaterialTheme.typography.labelSmall)
                      Text(ws.email.ifBlank { "-" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(modifier = Modifier.weight(0.9f)) {
                      StatusPill(st.shortLabel, color)
                    }
                    Column(modifier = Modifier.weight(1.2f)) {
                      Text("Início: ${Formatters.shortDate(startDate)}", style = MaterialTheme.typography.labelSmall)
                      Text("Venc.: ${Formatters.date(ws.subscriptionDueDate)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                      text = if (days >= 0) "${days}d" else "${days}d",
                      fontWeight = FontWeight.Black,
                      color = when {
                        ws.isBlockedOrCanceled() || days < 0 -> RubyCrit
                        days <= 2 -> AmberWarn
                        else -> EmeraldOk
                      },
                      modifier = Modifier.width(64.dp)
                    )
                    Row(modifier = Modifier.width(260.dp), horizontalArrangement = Arrangement.End) {
                      TextButton(onClick = { activateTarget = ws }) {
                        Text("Ativar", color = EmeraldOk, fontWeight = FontWeight.Bold)
                      }
                      IconButton(onClick = { extendTarget = ws }) {
                        Icon(Icons.Filled.MoreTime, contentDescription = "Prorrogar teste", tint = VioletWait)
                      }
                      IconButton(onClick = {
                        ExportHelper.shareViaWhatsApp(
                          context,
                          ws.phone,
                          "Olá ${ws.tradeName}! Entrando em contato sobre sua assinatura (${ws.subscriptionStatusLabel(trustedNowMs)})."
                        )
                      }) {
                        Icon(Icons.Filled.Chat, contentDescription = "WhatsApp", tint = SteelBlue)
                      }
                      if (ws.isBlockedOrCanceled()) {
                        IconButton(onClick = { onUnblock(ws) }) {
                          Icon(Icons.Filled.LockOpen, contentDescription = "Desbloquear / Reativar", tint = EmeraldOk)
                        }
                      } else {
                        IconButton(onClick = { blockTarget = ws }) {
                          Icon(Icons.Filled.Block, contentDescription = "Bloquear agora", tint = RubyCrit)
                        }
                      }
                    }
                  }
                  HorizontalDivider()
                }
              }
            }
          }
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxSize()
        ) {
          items(filtered, key = { it.id }) { ws ->
            val st = ws.parsedSubscriptionStatus()
            val color = subscriptionStatusColor(st)
            val startDate = if (ws.trialStartDate > 0L) ws.trialStartDate else ws.createdAt
            val days = ws.daysUntilDue(trustedNowMs)

            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, if (ws.isBlockedOrCanceled()) RubyCrit.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(ws.tradeName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                    Text(ws.cnpj.ifBlank { "CPF/CNPJ não informado" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  StatusPill(st.label, color)
                }
                Text(
                  "WhatsApp: ${Formatters.formatPhone(ws.phone).ifBlank { "-" }} • E-mail: ${ws.email.ifBlank { "-" }}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  StatusPill("Início: ${Formatters.shortDate(startDate)}", SteelBlue)
                  StatusPill("Venc.: ${Formatters.date(ws.subscriptionDueDate)}", if (days <= 2 || ws.isBlockedOrCanceled()) RubyCrit else EmeraldOk)
                  StatusPill(ws.subscriptionStatusLabel(trustedNowMs), color)
                }
                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                  Button(
                    onClick = { activateTarget = ws },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("sub_activate_${ws.id}")
                  ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ativar Contrato", fontWeight = FontWeight.Bold, maxLines = 1)
                  }
                  OutlinedButton(
                    onClick = { extendTarget = ws },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("sub_extend_${ws.id}")
                  ) {
                    Icon(Icons.Filled.MoreTime, contentDescription = null, tint = VioletWait, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Prorrogar", fontWeight = FontWeight.Bold, maxLines = 1)
                  }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                  if (ws.isBlockedOrCanceled()) {
                    Button(
                      onClick = { onUnblock(ws) },
                      colors = ButtonDefaults.buttonColors(containerColor = SteelBlue),
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.weight(1f).height(48.dp).testTag("sub_unblock_${ws.id}")
                    ) {
                      Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Desbloquear / Reativar", fontWeight = FontWeight.Bold)
                    }
                  } else {
                    OutlinedButton(
                      onClick = { blockTarget = ws },
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.weight(1f).height(48.dp).testTag("sub_block_${ws.id}")
                    ) {
                      Icon(Icons.Filled.Block, contentDescription = null, tint = RubyCrit, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Bloquear Agora", color = RubyCrit, fontWeight = FontWeight.Bold)
                    }
                  }
                  IconButton(
                    onClick = {
                      ExportHelper.shareViaWhatsApp(
                        context,
                        ws.phone,
                        "Olá ${ws.tradeName}! Contato administrativo sobre sua assinatura (${ws.subscriptionStatusLabel(trustedNowMs)})."
                      )
                    },
                    modifier = Modifier.height(48.dp)
                  ) {
                    Icon(Icons.Filled.Chat, contentDescription = "Falar no WhatsApp", tint = EmeraldOk)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  activateTarget?.let { ws ->
    var customDate by remember { mutableStateOf(Formatters.date(maxOf(trustedNowMs, ws.subscriptionDueDate) + 30L * 86_400_000L)) }
    var dateError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { activateTarget = null },
      title = { Text("Ativar Contrato — ${ws.tradeName}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Escolha o prazo para liberar o acesso como ATIVO imediatamente:", style = MaterialTheme.typography.bodySmall)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = {
                val base = maxOf(trustedNowMs, ws.subscriptionDueDate)
                onActivateContract(ws, base + 30L * 86_400_000L, "Renovação +30 dias")
                activateTarget = null
              },
              colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
              modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("+30 dias", fontWeight = FontWeight.Bold) }
            Button(
              onClick = {
                val base = maxOf(trustedNowMs, ws.subscriptionDueDate)
                onActivateContract(ws, base + 365L * 86_400_000L, "Plano Anual (+1 ano)")
                activateTarget = null
              },
              colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
              modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("+1 ano", fontWeight = FontWeight.Bold) }
          }
          HorizontalDivider()
          OutlinedTextField(
            value = customDate,
            onValueChange = { customDate = it; dateError = null },
            label = { Text("Ou data personalizada (dd/MM/yyyy)") },
            leadingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          dateError?.let { Text(it, color = RubyCrit, style = MaterialTheme.typography.labelSmall) }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val parsed = runCatching {
              SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).apply { isLenient = false }
                .parse(customDate.trim())?.time
            }.getOrNull()
            if (parsed == null || parsed <= trustedNowMs) {
              dateError = "Informe uma data futura válida (dd/MM/yyyy)."
              return@Button
            }
            onActivateContract(ws, parsed + 86_399_000L, "Contrato até ${customDate.trim()}")
            activateTarget = null
          }
        ) { Text("Salvar Data") }
      },
      dismissButton = { TextButton(onClick = { activateTarget = null }) { Text("Cancelar") } }
    )
  }

  extendTarget?.let { ws ->
    var daysStr by remember { mutableStateOf("7") }
    AlertDialog(
      onDismissRequest = { extendTarget = null },
      title = { Text("Prorrogar Teste — ${ws.tradeName}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Estenda o prazo de teste sem ativar contrato definitivo:", style = MaterialTheme.typography.bodySmall)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(3, 7, 15).forEach { d ->
              FilterChip(selected = daysStr == d.toString(), onClick = { daysStr = d.toString() }, label = { Text("+$d dias") })
            }
          }
          OutlinedTextField(
            value = daysStr,
            onValueChange = { daysStr = it.filter(Char::isDigit).take(3) },
            label = { Text("Quantidade de dias") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val d = daysStr.toIntOrNull()?.coerceAtLeast(1) ?: 7
            onExtendTrial(ws, d)
            extendTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = VioletWait)
        ) { Text("Prorrogar Teste") }
      },
      dismissButton = { TextButton(onClick = { extendTarget = null }) { Text("Cancelar") } }
    )
  }

  blockTarget?.let { ws ->
    AlertDialog(
      onDismissRequest = { blockTarget = null },
      title = { Text("Bloquear Acesso Agora?") },
      text = {
        Text("O status de \"${ws.tradeName}\" será alterado para BLOQUEADO e todas as sessões ativas serão encerradas imediatamente. Nenhum dado será apagado.")
      },
      confirmButton = {
        Button(
          onClick = { onBlockNow(ws); blockTarget = null },
          colors = ButtonDefaults.buttonColors(containerColor = RubyCrit)
        ) { Text("Bloquear Agora") }
      },
      dismissButton = { TextButton(onClick = { blockTarget = null }) { Text("Cancelar") } }
    )
  }

  if (showWhatsappDialog) {
    var phoneInput by remember { mutableStateOf(platformAdminWhatsapp) }
    AlertDialog(
      onDismissRequest = { showWhatsappDialog = false },
      title = { Text("WhatsApp da Plataforma") },
      text = {
        OutlinedTextField(
          value = phoneInput,
          onValueChange = { phoneInput = it.filter(Char::isDigit).take(15) },
          label = { Text("Número com DDI+DDD (ex.: 5511987654321)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          modifier = Modifier.fillMaxWidth()
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onSavePlatformWhatsapp(phoneInput)
            showWhatsappDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk)
        ) { Text("Salvar") }
      },
      dismissButton = { TextButton(onClick = { showWhatsappDialog = false }) { Text("Cancelar") } }
    )
  }
}
