package com.example.ui.screens.admin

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TeamEntity
import com.example.data.local.UserEntity
import com.example.data.local.WorkshopEntity
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue

@Composable
fun AdminTeamsTab(
  teams: List<TeamEntity>,
  users: List<UserEntity>,
  workshops: List<WorkshopEntity>,
  onSaveTeam: (TeamEntity) -> Unit,
  onAssignUserToTeam: (UserEntity, Long?) -> Unit,
  onDeleteTeam: (TeamEntity) -> Unit
) {
  var showDialog by remember { mutableStateOf(false) }
  var editingTeam by remember { mutableStateOf<TeamEntity?>(null) }
  var membersTarget by remember { mutableStateOf<TeamEntity?>(null) }
  var teamToDelete by remember { mutableStateOf<TeamEntity?>(null) }
  var wsFilter by remember { mutableStateOf<Long?>(null) }

  val wsMap = remember(workshops) { workshops.associateBy { it.id } }
  val userMap = remember(users) { users.associateBy { it.id } }
  val filtered = remember(teams, wsFilter) {
    teams.filter { wsFilter == null || it.workshopId == wsFilter }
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
          Text("Equipes, Setores e Boxes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
          Text(
            "${teams.size} equipe(s) configurada(s) • Líderes e elevadores",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Button(
          onClick = { editingTeam = null; showDialog = true },
          colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.height(48.dp).testTag("admin_add_team_button")
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Nova Equipe")
        }
      }
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(selected = wsFilter == null, onClick = { wsFilter = null }, label = { Text("Todas unidades") })
        workshops.forEach { ws ->
          FilterChip(
            selected = wsFilter == ws.id,
            onClick = { wsFilter = if (wsFilter == ws.id) null else ws.id },
            label = { Text(ws.tradeName.take(18)) }
          )
        }
      }
    }

    LazyColumn(
      contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxSize()
    ) {
      items(filtered, key = { it.id }) { team ->
        val leader = team.leaderUserId?.let { userMap[it] }
        val members = users.filter { it.teamId == team.id }
        val wsName = wsMap[team.workshopId]?.tradeName ?: "Unidade #${team.workshopId}"

        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(RacingOrange.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(Icons.Filled.Groups, contentDescription = null, tint = RacingOrange)
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(team.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  "${team.sector} • $wsName",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              StatusPill(if (team.active) "Ativa" else "Inativa", if (team.active) EmeraldOk else RubyCrit)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              if (team.baysLabel.isNotBlank()) StatusPill(team.baysLabel, SteelBlue)
              StatusPill("${members.size} membro(s)", RacingOrange)
            }
            Text(
              "Líder: ${leader?.fullName ?: "Não definido"}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold
            )
            if (members.isNotEmpty()) {
              Text(
                "Integrantes: ${members.joinToString { it.fullName.substringBefore(" ") }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            HorizontalDivider()
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              TextButton(onClick = { membersTarget = team }) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Gerenciar Membros", fontWeight = FontWeight.Bold)
              }
              Row {
                IconButton(onClick = { editingTeam = team; showDialog = true }) {
                  Icon(Icons.Filled.Edit, contentDescription = "Editar equipe")
                }
                IconButton(onClick = { teamToDelete = team }) {
                  Icon(Icons.Filled.Delete, contentDescription = "Excluir equipe", tint = RubyCrit)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showDialog && workshops.isNotEmpty()) {
    TeamFormDialog(
      existing = editingTeam,
      workshops = workshops,
      users = users,
      onDismiss = { showDialog = false },
      onSave = {
        onSaveTeam(it)
        showDialog = false
      }
    )
  }

  membersTarget?.let { team ->
    val eligible = users.filter { it.workshopId == team.workshopId || it.teamId == team.id }
    AlertDialog(
      onDismissRequest = { membersTarget = null },
      title = { Text("Membros — ${team.name}") },
      text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (eligible.isEmpty()) {
            Text("Nenhum usuário vinculado a esta unidade.", style = MaterialTheme.typography.bodySmall)
          }
          eligible.forEach { u ->
            val inTeam = u.teamId == team.id
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(u.fullName, fontWeight = FontWeight.SemiBold)
                Text("@${u.username} • ${u.jobTitle.ifBlank { u.role }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(
                checked = inTeam,
                onCheckedChange = { checked -> onAssignUserToTeam(u, if (checked) team.id else null) }
              )
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { membersTarget = null }) { Text("Fechar") } }
    )
  }

  teamToDelete?.let { t ->
    AlertDialog(
      onDismissRequest = { teamToDelete = null },
      title = { Text("Excluir Equipe?") },
      text = { Text("A equipe \"${t.name}\" será removida. Os usuários vinculados permanecerão ativos sem equipe.") },
      confirmButton = {
        Button(
          onClick = { onDeleteTeam(t); teamToDelete = null },
          colors = ButtonDefaults.buttonColors(containerColor = RubyCrit)
        ) { Text("Excluir") }
      },
      dismissButton = { TextButton(onClick = { teamToDelete = null }) { Text("Cancelar") } }
    )
  }
}

@Composable
private fun TeamFormDialog(
  existing: TeamEntity?,
  workshops: List<WorkshopEntity>,
  users: List<UserEntity>,
  onDismiss: () -> Unit,
  onSave: (TeamEntity) -> Unit
) {
  var name by remember { mutableStateOf(existing?.name.orEmpty()) }
  var sector by remember { mutableStateOf(existing?.sector ?: "Mecânica Geral") }
  var bays by remember { mutableStateOf(existing?.baysLabel.orEmpty()) }
  var workshopId by remember { mutableStateOf(existing?.workshopId ?: workshops.first().id) }
  var leaderId by remember { mutableStateOf(existing?.leaderUserId) }
  var active by remember { mutableStateOf(existing?.active ?: true) }

  val unitUsers = remember(users, workshopId) { users.filter { it.workshopId == workshopId || it.workshopId == null } }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Nova Equipe / Setor" else "Editar Equipe") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome da Equipe *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = sector, onValueChange = { sector = it }, label = { Text("Setor / Especialidade") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = bays, onValueChange = { bays = it }, label = { Text("Boxes / Elevadores (ex.: Box 1 e 2)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Unidade", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          workshops.forEach { ws ->
            FilterChip(selected = workshopId == ws.id, onClick = { workshopId = ws.id }, label = { Text(ws.tradeName.take(16)) })
          }
        }
        Text("Líder da Equipe", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(selected = leaderId == null, onClick = { leaderId = null }, label = { Text("Sem líder") })
          unitUsers.forEach { u ->
            FilterChip(selected = leaderId == u.id, onClick = { leaderId = u.id }, label = { Text(u.fullName.substringBefore(" ")) })
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Equipe Ativa")
          Switch(checked = active, onCheckedChange = { active = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.isBlank()) return@Button
          onSave(
            (existing ?: TeamEntity(name = "")).copy(
              workshopId = workshopId,
              name = name.trim(),
              sector = sector.trim().ifBlank { "Geral" },
              baysLabel = bays.trim(),
              leaderUserId = leaderId,
              active = active
            )
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = RacingOrange)
      ) { Text("Salvar") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
  )
}
