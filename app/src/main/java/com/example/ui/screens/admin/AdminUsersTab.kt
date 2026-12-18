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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.sp
import com.example.data.local.TeamEntity
import com.example.data.local.UserEntity
import com.example.data.local.WorkshopEntity
import com.example.data.model.RbacDefaults
import com.example.data.model.UserRole
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.ui.theme.VioletWait
import com.example.util.Formatters

@Composable
fun AdminUsersTab(
  users: List<UserEntity>,
  workshops: List<WorkshopEntity>,
  teams: List<TeamEntity>,
  currentUserId: Long,
  onEditUser: (UserEntity) -> Unit,
  onToggleActive: (UserEntity) -> Unit,
  onDisconnectDevices: (UserEntity) -> Unit,
  onResetTempPassword: (UserEntity) -> Unit,
  onDeleteUser: (UserEntity) -> Unit
) {
  var query by remember { mutableStateOf("") }
  var selectedWsId by remember { mutableStateOf<Long?>(null) } // null all, -1L global
  var statusFilter by remember { mutableIntStateOf(0) } // 0 todos, 1 ativos, 2 bloqueados, 3 troca pendente
  var roleFilter by remember { mutableStateOf<UserRole?>(null) }

  val wsMap = remember(workshops) { workshops.associateBy { it.id } }
  val teamMap = remember(teams) { teams.associateBy { it.id } }

  val filtered = remember(users, query, selectedWsId, statusFilter, roleFilter) {
    val q = query.trim().lowercase()
    users.filter { u ->
      val wsOk = when (selectedWsId) {
        null -> true
        -1L -> u.workshopId == null
        else -> u.workshopId == selectedWsId
      }
      val stOk = when (statusFilter) {
        1 -> u.active
        2 -> !u.active
        3 -> u.mustChangePassword
        else -> true
      }
      val roleOk = roleFilter == null || UserRole.fromRaw(u.role) == roleFilter
      val qOk = q.isEmpty() ||
        u.fullName.lowercase().contains(q) ||
        u.username.lowercase().contains(q) ||
        u.cpf.lowercase().contains(q) ||
        u.employeeCode.lowercase().contains(q) ||
        u.jobTitle.lowercase().contains(q)
      wsOk && stOk && roleOk && qOk
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Buscar por nome, CPF, matrícula, cargo ou login...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("admin_users_search")
      )
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(selected = statusFilter == 0, onClick = { statusFilter = 0 }, label = { Text("Todos (${users.size})") })
        FilterChip(selected = statusFilter == 1, onClick = { statusFilter = 1 }, label = { Text("Ativos") })
        FilterChip(selected = statusFilter == 2, onClick = { statusFilter = 2 }, label = { Text("Bloqueados") })
        FilterChip(selected = statusFilter == 3, onClick = { statusFilter = 3 }, label = { Text("Troca pendente") })
        FilterChip(
          selected = selectedWsId == -1L,
          onClick = { selectedWsId = if (selectedWsId == -1L) null else -1L },
          label = { Text("Admins Globais") }
        )
        workshops.forEach { ws ->
          FilterChip(
            selected = selectedWsId == ws.id,
            onClick = { selectedWsId = if (selectedWsId == ws.id) null else ws.id },
            label = { Text(ws.tradeName.take(16)) }
          )
        }
      }
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        FilterChip(selected = roleFilter == null, onClick = { roleFilter = null }, label = { Text("Todos Perfis") })
        UserRole.entries.forEach { r ->
          FilterChip(selected = roleFilter == r, onClick = { roleFilter = if (roleFilter == r) null else r }, label = { Text(r.shortLabel) })
        }
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useTable = maxWidth >= 840.dp

      if (useTable) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
              Text("Funcionário / Matrícula", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, modifier = Modifier.weight(1.8f))
              Text("Perfil / Unidade", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, modifier = Modifier.weight(1.4f))
              Text("Alçada / RBAC", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, modifier = Modifier.weight(1.1f))
              Text("Status", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, modifier = Modifier.weight(0.9f))
              Text("Ações", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, modifier = Modifier.width(240.dp))
            }
          }
          LazyColumn(contentPadding = PaddingValues(bottom = 96.dp), modifier = Modifier.fillMaxSize()) {
            items(filtered, key = { it.id }) { u ->
              val role = UserRole.fromRaw(u.role)
              val wsName = u.workshopId?.let { wsMap[it]?.tradeName ?: "Unidade #$it" } ?: "Global"
              val teamName = u.teamId?.let { teamMap[it]?.name }
              val permCount = RbacDefaults.countGrantedPermissions(RbacDefaults.decode(u.permissionsJson, role))

              Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(modifier = Modifier.weight(1.8f)) {
                      Text(u.fullName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      Text(
                        "@${u.username} • ${u.employeeCode.ifBlank { "-" }}${if (u.cpf.isNotBlank()) " • CPF ${u.cpf}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                    Column(modifier = Modifier.weight(1.4f)) {
                      StatusPill(role.shortLabel, roleColorFor(role))
                      Text(
                        wsName + (teamName?.let { " • $it" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                    Column(modifier = Modifier.weight(1.1f)) {
                      Text("Desc. máx ${u.maxDiscountPercent.toInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                      Text(
                        "$permCount perm. • ${if (u.canViewFinancials) "Vê finan." else "Sem finan."}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                    Column(modifier = Modifier.weight(0.9f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                      StatusPill(if (u.active) "Ativo" else "Bloqueado", if (u.active) EmeraldOk else RubyCrit)
                      if (u.mustChangePassword) StatusPill("Trocar senha", AmberWarn)
                    }
                    Row(modifier = Modifier.width(240.dp), horizontalArrangement = Arrangement.End) {
                      IconButton(onClick = { onEditUser(u) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar RBAC")
                      }
                      IconButton(onClick = { onResetTempPassword(u) }) {
                        Icon(Icons.Filled.Key, contentDescription = "Gerar senha temporária", tint = SteelBlue)
                      }
                      IconButton(onClick = { onDisconnectDevices(u) }) {
                        Icon(Icons.Filled.Devices, contentDescription = "Desconectar dispositivos", tint = VioletWait)
                      }
                      if (u.id != currentUserId) {
                        IconButton(onClick = { onToggleActive(u) }) {
                          Icon(
                            if (u.active) Icons.Filled.Block else Icons.Filled.CheckCircle,
                            contentDescription = if (u.active) "Bloquear acesso" else "Ativar acesso",
                            tint = if (u.active) AmberWarn else EmeraldOk
                          )
                        }
                        IconButton(onClick = { onDeleteUser(u) }) {
                          Icon(Icons.Filled.Delete, contentDescription = "Excluir usuário", tint = RubyCrit)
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
          items(filtered, key = { it.id }) { u ->
            val role = UserRole.fromRaw(u.role)
            val color = roleColorFor(role)
            val wsName = u.workshopId?.let { wsMap[it]?.tradeName ?: "Unidade #$it" } ?: "Global"
            val teamName = u.teamId?.let { teamMap[it]?.name }
            val permCount = RbacDefaults.countGrantedPermissions(RbacDefaults.decode(u.permissionsJson, role))

            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(color.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(u.fullName.take(1).uppercase(), color = color, fontWeight = FontWeight.Black, fontSize = 18.sp)
                  }
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(u.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                      "@${u.username} • ${u.employeeCode.ifBlank { "S/M" }} • $wsName" + (teamName?.let { " ($it)" } ?: ""),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      StatusPill(role.shortLabel, color)
                      StatusPill(if (u.active) "Ativo" else "Bloqueado", if (u.active) EmeraldOk else RubyCrit)
                      if (u.mustChangePassword) StatusPill("1º Acesso", AmberWarn)
                    }
                  }
                }
                Text(
                  "Alçada desc.: ${u.maxDiscountPercent.toInt()}% • $permCount permissões • ${if (u.canViewFinancials) "Vê financeiro" else "Operacional"} • Sessão v${u.sessionVersion}" +
                    (u.lastLoginAt?.let { "\nÚltimo acesso: ${Formatters.dateTime(it)}" } ?: ""),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  IconButton(onClick = { onEditUser(u) }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar usuário e permissões")
                  }
                  IconButton(onClick = { onResetTempPassword(u) }) {
                    Icon(Icons.Filled.Key, contentDescription = "Redefinir senha temporária", tint = SteelBlue)
                  }
                  IconButton(onClick = { onDisconnectDevices(u) }) {
                    Icon(Icons.Filled.Devices, contentDescription = "Desconectar dispositivos ativos", tint = VioletWait)
                  }
                  if (u.id != currentUserId) {
                    IconButton(onClick = { onToggleActive(u) }) {
                      Icon(
                        if (u.active) Icons.Filled.Block else Icons.Filled.CheckCircle,
                        contentDescription = if (u.active) "Pausar/Bloquear acesso" else "Ativar acesso",
                        tint = if (u.active) AmberWarn else EmeraldOk
                      )
                    }
                    IconButton(onClick = { onDeleteUser(u) }) {
                      Icon(Icons.Filled.Delete, contentDescription = "Excluir usuário", tint = RubyCrit)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
