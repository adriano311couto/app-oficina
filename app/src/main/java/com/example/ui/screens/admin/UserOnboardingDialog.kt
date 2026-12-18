package com.example.ui.screens.admin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TeamEntity
import com.example.data.local.UserEntity
import com.example.data.local.WorkshopEntity
import com.example.data.model.AppModule
import com.example.data.model.ModulePermission
import com.example.data.model.RbacDefaults
import com.example.data.model.UserRole
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.util.AdminExportHelper
import com.example.util.ExportHelper
import com.example.util.SecurityHelper

data class UserSaveRequest(
  val existingId: Long,
  val workshopId: Long?,
  val fullName: String,
  val username: String,
  val email: String,
  val phone: String,
  val role: UserRole,
  val active: Boolean,
  val newPassword: String,
  val cpf: String,
  val employeeCode: String,
  val jobTitle: String,
  val teamId: Long?,
  val mustChangePassword: Boolean,
  val maxDiscountPercent: Double,
  val canViewFinancials: Boolean,
  val permissionsJson: String
)

data class CredentialDispatchData(
  val fullName: String,
  val username: String,
  val email: String,
  val phone: String,
  val roleLabel: String,
  val workshopName: String,
  val tempPassword: String,
  val mustChangePassword: Boolean
)

@Composable
fun UserOnboardingDialog(
  existing: UserEntity?,
  workshops: List<WorkshopEntity>,
  teams: List<TeamEntity>,
  onDismiss: () -> Unit,
  onSave: (UserSaveRequest, onError: (String) -> Unit) -> Unit
) {
  var fullName by remember { mutableStateOf(existing?.fullName.orEmpty()) }
  var cpf by remember { mutableStateOf(existing?.cpf.orEmpty()) }
  var employeeCode by remember { mutableStateOf(existing?.employeeCode.orEmpty()) }
  var jobTitle by remember { mutableStateOf(existing?.jobTitle.orEmpty()) }
  var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
  var email by remember { mutableStateOf(existing?.email.orEmpty()) }
  var username by remember { mutableStateOf(existing?.username.orEmpty()) }
  var role by remember { mutableStateOf(existing?.let { UserRole.fromRaw(it.role) } ?: UserRole.ATENDENTE) }
  var selectedWorkshopId by remember { mutableStateOf(existing?.workshopId ?: workshops.firstOrNull()?.id) }
  var selectedTeamId by remember { mutableStateOf(existing?.teamId) }
  var password by remember { mutableStateOf(if (existing == null) SecurityHelper.generateTempPassword(8) else "") }
  var mustChangePassword by remember { mutableStateOf(existing?.mustChangePassword ?: true) }
  var active by remember { mutableStateOf(existing?.active ?: true) }
  var maxDiscount by remember {
    mutableStateOf(
      (existing?.maxDiscountPercent ?: RbacDefaults.defaultDiscountLimit(role)).toInt().toString()
    )
  }
  var canViewFinancials by remember {
    mutableStateOf(existing?.canViewFinancials ?: RbacDefaults.defaultCanViewFinancials(role))
  }
  var matrix by remember {
    mutableStateOf(
      if (existing != null && existing.permissionsJson.isNotBlank()) {
        RbacDefaults.decode(existing.permissionsJson, role)
      } else {
        RbacDefaults.defaultMatrix(role)
      }
    )
  }
  var showRbacMatrix by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<String?>(null) }

  val unitTeams = remember(teams, selectedWorkshopId) {
    teams.filter { selectedWorkshopId == null || it.workshopId == selectedWorkshopId }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (existing == null) "Novo Usuário / Onboarding" else "Editar Usuário & RBAC",
        fontWeight = FontWeight.Black
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it; error = null },
          label = { Text("Nome Completo *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("user_form_name")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = cpf,
            onValueChange = { cpf = it.filter { c -> c.isDigit() || c == '.' || c == '-' }.take(14) },
            label = { Text("CPF") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1.2f)
          )
          OutlinedTextField(
            value = employeeCode,
            onValueChange = { employeeCode = it.uppercase().take(12) },
            label = { Text("Matrícula") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("WhatsApp") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = jobTitle,
            onValueChange = { jobTitle = it },
            label = { Text("Cargo") },
            placeholder = { Text(role.shortLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text("E-mail de Login / Convite") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = username,
          onValueChange = { username = it.lowercase().replace(" ", ""); error = null },
          label = { Text("Usuário de Acesso (Login) *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("user_form_username")
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = password,
            onValueChange = { password = it; error = null },
            label = { Text(if (existing == null) "Senha Temporária *" else "Redefinir Senha (opc.)") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("user_form_password")
          )
          OutlinedButton(
            onClick = {
              password = SecurityHelper.generateTempPassword(8)
              mustChangePassword = true
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(52.dp).testTag("user_form_gen_password")
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = "Gerar senha", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Gerar")
          }
        }

        Text("Tipo de Acesso / Perfil", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          UserRole.entries.forEach { r ->
            FilterChip(
              selected = role == r,
              onClick = {
                role = r
                if (existing == null) {
                  maxDiscount = RbacDefaults.defaultDiscountLimit(r).toInt().toString()
                  canViewFinancials = RbacDefaults.defaultCanViewFinancials(r)
                  matrix = RbacDefaults.defaultMatrix(r)
                }
              },
              label = { Text(r.shortLabel) }
            )
          }
        }

        if (role != UserRole.SUPER_ADMIN) {
          Text("Unidade / Filial", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            workshops.forEach { ws ->
              FilterChip(
                selected = selectedWorkshopId == ws.id,
                onClick = {
                  selectedWorkshopId = ws.id
                  selectedTeamId = null
                },
                label = { Text(ws.tradeName.take(20)) }
              )
            }
          }

          if (unitTeams.isNotEmpty()) {
            Text("Equipe / Setor", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              FilterChip(
                selected = selectedTeamId == null,
                onClick = { selectedTeamId = null },
                label = { Text("Sem equipe") }
              )
              unitTeams.forEach { t ->
                FilterChip(
                  selected = selectedTeamId == t.id,
                  onClick = { selectedTeamId = t.id },
                  label = { Text(t.name) }
                )
              }
            }
          }
        }

        HorizontalDivider()
        Text("Alçadas e Segurança", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
          value = maxDiscount,
          onValueChange = { maxDiscount = it.filter(Char::isDigit).take(3) },
          label = { Text("Limite máximo de desconto (%)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth()
        )
        SwitchRow("Ver valores financeiros e custos de peças", canViewFinancials) { canViewFinancials = it }
        SwitchRow("Exigir troca de senha no próximo acesso", mustChangePassword) { mustChangePassword = it }
        SwitchRow("Acesso ativo ao sistema", active) { active = it }

        // Expandable RBAC Module Matrix
        Surface(
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          onClick = { showRbacMatrix = !showRbacMatrix },
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "Matriz de Permissões (RBAC)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
              )
              Text(
                "${RbacDefaults.countGrantedPermissions(matrix)} permissões liberadas em ${AppModule.entries.size} módulos",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Icon(
              imageVector = if (showRbacMatrix) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
              contentDescription = null
            )
          }
        }

        AnimatedVisibility(visible = showRbacMatrix) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text("Marque por módulo:", style = MaterialTheme.typography.labelSmall)
              TextButton(onClick = { matrix = RbacDefaults.defaultMatrix(role) }) {
                Text("Restaurar padrão do cargo", fontSize = 11.sp)
              }
            }
            AppModule.entries.forEach { module ->
              val p = matrix[module] ?: ModulePermission()
              Surface(
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                  Text(module.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                  Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                  ) {
                    PermMiniCheck("Ver", p.canView) {
                      matrix = matrix + (module to p.copy(canView = it))
                    }
                    PermMiniCheck("Criar", p.canCreate) {
                      matrix = matrix + (module to p.copy(canCreate = it))
                    }
                    PermMiniCheck("Editar", p.canEdit) {
                      matrix = matrix + (module to p.copy(canEdit = it))
                    }
                    PermMiniCheck("Excl.", p.canDelete) {
                      matrix = matrix + (module to p.copy(canDelete = it))
                    }
                    PermMiniCheck("Aprov.", p.canApproveDiscount) {
                      matrix = matrix + (module to p.copy(canApproveDiscount = it))
                    }
                    PermMiniCheck("Exp.", p.canExport) {
                      matrix = matrix + (module to p.copy(canExport = it))
                    }
                  }
                }
              }
            }
          }
        }

        error?.let {
          Text(it, color = RubyCrit, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (fullName.isBlank()) {
            error = "Informe o nome completo."
            return@Button
          }
          if (username.length < 3) {
            error = "O login deve ter ao menos 3 caracteres."
            return@Button
          }
          if (existing == null && password.length < 4) {
            error = "Defina ou gere uma senha temporária (mín. 4 caracteres)."
            return@Button
          }
          onSave(
            UserSaveRequest(
              existingId = existing?.id ?: 0L,
              workshopId = if (role == UserRole.SUPER_ADMIN) null else selectedWorkshopId,
              fullName = fullName.trim(),
              username = username.trim(),
              email = email.trim(),
              phone = phone.trim(),
              role = role,
              active = active,
              newPassword = password,
              cpf = cpf.trim(),
              employeeCode = employeeCode.trim(),
              jobTitle = jobTitle.trim(),
              teamId = selectedTeamId,
              mustChangePassword = mustChangePassword,
              maxDiscountPercent = maxDiscount.toDoubleOrNull()?.coerceIn(0.0, 100.0)
                ?: RbacDefaults.defaultDiscountLimit(role),
              canViewFinancials = canViewFinancials,
              permissionsJson = RbacDefaults.encode(matrix)
            )
          ) { err -> error = err }
        },
        colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
        modifier = Modifier.testTag("user_form_save_button")
      ) {
        Text("Salvar Usuário", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar") }
    }
  )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = onChange)
  }
}

@Composable
private fun PermMiniCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Checkbox(checked = checked, onCheckedChange = onChange)
    Text(label, fontSize = 11.sp)
  }
}

@Composable
fun CredentialDispatchDialog(
  appName: String,
  data: CredentialDispatchData,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val message = remember(appName, data) {
    AdminExportHelper.buildOnboardingMessage(
      appName = appName,
      workshopName = data.workshopName,
      fullName = data.fullName,
      username = data.username,
      tempPassword = data.tempPassword,
      roleLabel = data.roleLabel,
      mustChangePassword = data.mustChangePassword
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Filled.Key, contentDescription = null, tint = EmeraldOk) },
    title = { Text("Credenciais Prontas para Envio", fontWeight = FontWeight.Black) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Envie os dados iniciais para ${data.fullName} acessar o sistema:",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Unidade: ${data.workshopName}", style = MaterialTheme.typography.labelMedium)
            Text("Perfil: ${data.roleLabel}", style = MaterialTheme.typography.labelMedium)
            Text("Login: ${data.username}", fontWeight = FontWeight.Bold)
            Text("Senha temporária: ${data.tempPassword}", color = RacingOrange, fontWeight = FontWeight.Black)
            if (data.mustChangePassword) {
              Text(
                "Troca obrigatória no primeiro acesso ativada.",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldOk
              )
            }
          }
        }
        Button(
          onClick = { ExportHelper.shareViaWhatsApp(context, data.phone.ifBlank { null }, message) },
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
          Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Enviar por WhatsApp", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = {
            AdminExportHelper.sendCredentialsEmail(
              context = context,
              email = data.email,
              subject = "$appName — Seu acesso ao sistema",
              body = message
            )
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
          Icon(Icons.Filled.Email, contentDescription = null, tint = SteelBlue, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Enviar por E-mail", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = { AdminExportHelper.copyToClipboard(context, "Credenciais de acesso", message) },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
          Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Copiar Mensagem")
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Concluir", fontWeight = FontWeight.Bold) }
    }
  )
}
