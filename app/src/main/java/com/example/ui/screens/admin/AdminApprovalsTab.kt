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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ApprovalRequestEntity
import com.example.data.local.WorkshopEntity
import com.example.data.model.ApprovalStatus
import com.example.data.model.ApprovalType
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.util.Formatters

@Composable
fun AdminApprovalsTab(
  requests: List<ApprovalRequestEntity>,
  workshops: List<WorkshopEntity>,
  onReview: (ApprovalRequestEntity, approved: Boolean, note: String) -> Unit,
  onCreateManual: (ApprovalRequestEntity) -> Unit
) {
  var statusFilter by remember { mutableStateOf(ApprovalStatus.PENDENTE.name) }
  var reviewTarget by remember { mutableStateOf<Pair<ApprovalRequestEntity, Boolean>?>(null) }
  var showCreateDialog by remember { mutableStateOf(false) }

  val wsMap = remember(workshops) { workshops.associateBy { it.id } }
  val pendingCount = remember(requests) { requests.count { it.status == ApprovalStatus.PENDENTE.name } }
  val filtered = remember(requests, statusFilter) {
    if (statusFilter == "TODAS") requests else requests.filter { it.status == statusFilter }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Central de Aprovações", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
          Text(
            "$pendingCount pendente(s) aguardando alçada da diretoria",
            style = MaterialTheme.typography.bodySmall,
            color = if (pendingCount > 0) AmberWarn else MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Button(
          onClick = { showCreateDialog = true },
          colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.height(48.dp).testTag("new_approval_request_button")
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Registrar")
        }
      }

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(
          selected = statusFilter == ApprovalStatus.PENDENTE.name,
          onClick = { statusFilter = ApprovalStatus.PENDENTE.name },
          label = { Text("Pendentes ($pendingCount)") }
        )
        FilterChip(
          selected = statusFilter == ApprovalStatus.APROVADA.name,
          onClick = { statusFilter = ApprovalStatus.APROVADA.name },
          label = { Text("Aprovadas") }
        )
        FilterChip(
          selected = statusFilter == ApprovalStatus.REJEITADA.name,
          onClick = { statusFilter = ApprovalStatus.REJEITADA.name },
          label = { Text("Rejeitadas") }
        )
        FilterChip(
          selected = statusFilter == "TODAS",
          onClick = { statusFilter = "TODAS" },
          label = { Text("Todas (${requests.size})") }
        )
      }
    }

    if (filtered.isEmpty()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Icon(Icons.Filled.GppGood, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(10.dp))
        Text(
          text = "Nenhuma solicitação neste filtro.",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "Descontos acima do limite do cargo ou ajustes especiais aparecerão automaticamente aqui.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
      ) {
        items(filtered, key = { it.id }) { req ->
          val typeLabel = runCatching { ApprovalType.valueOf(req.type).label }.getOrDefault(req.type)
          val stColor = approvalStatusColor(req.status)
          val wsName = wsMap[req.workshopId]?.tradeName ?: "Unidade #${req.workshopId}"

          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
              1.dp,
              if (req.status == ApprovalStatus.PENDENTE.name) AmberWarn.copy(alpha = 0.55f)
              else MaterialTheme.colorScheme.outlineVariant
            )
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                StatusPill(typeLabel, RacingOrange)
                StatusPill(
                  runCatching { ApprovalStatus.valueOf(req.status).label }.getOrDefault(req.status),
                  stColor
                )
              }
              Text(req.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              if (req.description.isNotBlank()) {
                Text(
                  req.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  "$wsName • Por ${req.requestedByName.ifBlank { "Operador" }}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (req.requestedValue > 0.0) {
                  Text(
                    Formatters.brl(req.requestedValue),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = RacingOrange
                  )
                }
              }
              Text(
                "Solicitado em ${Formatters.dateTime(req.createdAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )

              if (req.status == ApprovalStatus.PENDENTE.name) {
                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                  OutlinedButton(
                    onClick = { reviewTarget = req to false },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("reject_approval_${req.id}")
                  ) {
                    Icon(Icons.Filled.Close, contentDescription = null, tint = RubyCrit, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rejeitar", color = RubyCrit, fontWeight = FontWeight.Bold)
                  }
                  Button(
                    onClick = { reviewTarget = req to true },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("approve_approval_${req.id}")
                  ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Aprovar", fontWeight = FontWeight.Bold)
                  }
                }
              } else if (req.reviewedByName.isNotBlank()) {
                HorizontalDivider()
                Text(
                  "Analisado por ${req.reviewedByName}" +
                    (req.reviewedAt?.let { " em ${Formatters.dateTime(it)}" } ?: "") +
                    (if (req.reviewNote.isNotBlank()) "\nObs.: ${req.reviewNote}" else ""),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }
      }
    }
  }

  reviewTarget?.let { (req, approve) ->
    var note by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { reviewTarget = null },
      title = { Text(if (approve) "Confirmar Aprovação" else "Rejeitar Solicitação") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(req.title, fontWeight = FontWeight.Bold)
          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Observação / justificativa (opcional)") },
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onReview(req, approve, note)
            reviewTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = if (approve) EmeraldOk else RubyCrit)
        ) {
          Text(if (approve) "Aprovar" else "Rejeitar")
        }
      },
      dismissButton = { TextButton(onClick = { reviewTarget = null }) { Text("Cancelar") } }
    )
  }

  if (showCreateDialog && workshops.isNotEmpty()) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var valueStr by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(ApprovalType.DESCONTO) }
    var wsId by remember { mutableStateOf(workshops.first().id) }

    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      title = { Text("Registrar Solicitação de Alçada") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            ApprovalType.entries.forEach { t ->
              FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label.take(16)) })
            }
          }
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            workshops.forEach { ws ->
              FilterChip(selected = wsId == ws.id, onClick = { wsId = ws.id }, label = { Text(ws.tradeName.take(16)) })
            }
          }
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Título *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = desc,
            onValueChange = { desc = it },
            label = { Text("Detalhes / Justificativa") },
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = valueStr,
            onValueChange = { valueStr = it },
            label = { Text("Valor envolvido (R$)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (title.isBlank()) return@Button
            onCreateManual(
              ApprovalRequestEntity(
                workshopId = wsId,
                type = type.name,
                title = title.trim(),
                description = desc.trim(),
                requestedValue = Formatters.parseDouble(valueStr)
              )
            )
            showCreateDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = RacingOrange)
        ) { Text("Enviar") }
      },
      dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancelar") } }
    )
  }
}
