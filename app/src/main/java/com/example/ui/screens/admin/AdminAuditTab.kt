package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AuditLogEntity
import com.example.data.local.FinancialTransactionEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.UserEntity
import com.example.data.local.WorkshopEntity
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.SteelBlue
import com.example.ui.theme.VioletWait
import com.example.util.AdminExportHelper
import com.example.util.Formatters

@Composable
fun AdminAuditTab(
  appName: String,
  logs: List<AuditLogEntity>,
  workshops: List<WorkshopEntity>,
  users: List<UserEntity>,
  orders: List<ServiceOrderFull>,
  transactions: List<FinancialTransactionEntity>,
  onRequestGlobalBackup: (onReady: (String) -> Unit) -> Unit
) {
  val context = LocalContext.current
  var query by remember { mutableStateOf("") }
  var moduleFilter by remember { mutableStateOf("TODOS") }

  val modules = remember(logs) {
    listOf("TODOS") + logs.map { it.module }.distinct().sorted()
  }

  val filtered = remember(logs, query, moduleFilter) {
    val q = query.trim().lowercase()
    logs.filter { log ->
      val modOk = moduleFilter == "TODOS" || log.module == moduleFilter
      val qOk = q.isEmpty() ||
        log.actorName.lowercase().contains(q) ||
        log.action.lowercase().contains(q) ||
        log.targetLabel.lowercase().contains(q) ||
        log.details.lowercase().contains(q)
      modOk && qOk
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxSize()
    ) {
      // Export & Backup Hub
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.Backup, contentDescription = null, tint = RacingOrange)
              Column {
                Text("Exportações Gerenciais e Backup", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                Text("Arquivos prontos para Excel/CSV, PDF e backup seguro (sem hashes de senha).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              Button(
                onClick = {
                  AdminExportHelper.exportExecutivePdf(context, appName, workshops, users, orders, transactions, logs)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("export_admin_pdf_button")
              ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("PDF Gerencial", fontWeight = FontWeight.Bold)
              }
              OutlinedButton(
                onClick = {
                  onRequestGlobalBackup { json ->
                    AdminExportHelper.shareTextFile(
                      context = context,
                      fileName = "backup_global_autogest.json",
                      content = json,
                      mimeType = "application/json",
                      chooserTitle = "Exportar Backup Global JSON"
                    )
                  }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("export_global_backup_button")
              ) {
                Icon(Icons.Filled.Backup, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Backup JSON")
              }
            }
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedButton(
                onClick = {
                  val csv = AdminExportHelper.buildUsersCsv(users, workshops)
                  AdminExportHelper.shareTextFile(context, "usuarios_rbac.csv", csv, "text/csv", "Exportar CSV de Usuários")
                },
                modifier = Modifier.height(48.dp)
              ) {
                Icon(Icons.Filled.Description, contentDescription = null, tint = SteelBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("CSV Usuários")
              }
              OutlinedButton(
                onClick = {
                  val csv = AdminExportHelper.buildOrdersCsv(orders, workshops)
                  AdminExportHelper.shareTextFile(context, "ordens_servico.csv", csv, "text/csv", "Exportar CSV de OS")
                },
                modifier = Modifier.height(48.dp)
              ) {
                Icon(Icons.Filled.Description, contentDescription = null, tint = VioletWait, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("CSV Ordens")
              }
              OutlinedButton(
                onClick = {
                  val csv = AdminExportHelper.buildAuditCsv(logs)
                  AdminExportHelper.shareTextFile(context, "auditoria_logs.csv", csv, "text/csv", "Exportar CSV de Auditoria")
                },
                modifier = Modifier.height(48.dp)
              ) {
                Icon(Icons.Filled.Description, contentDescription = null, tint = RacingOrange, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("CSV Logs")
              }
            }
          }
        }
      }

      item {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
          Icon(Icons.Filled.Security, contentDescription = null, tint = VioletWait, modifier = Modifier.size(20.dp))
          Text("Log Imutável de Auditoria (${filtered.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        }
      }

      item {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Buscar por usuário, ação ou alvo...") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth()
        )
      }

      item {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          modules.forEach { mod ->
            FilterChip(selected = moduleFilter == mod, onClick = { moduleFilter = mod }, label = { Text(mod) })
          }
        }
      }

      items(filtered, key = { it.id }) { log ->
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              StatusPill(log.action, SteelBlue)
              Text(Formatters.dateTime(log.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
              "${log.actorName} (${log.actorRole}) → ${log.targetLabel}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            if (log.details.isNotBlank()) {
              Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
              "Módulo: ${log.module} • Dispositivo: ${log.deviceInfo.ifBlank { "App Mobile" }}",
              style = MaterialTheme.typography.labelSmall,
              color = VioletWait
            )
          }
        }
      }
    }
  }
}
