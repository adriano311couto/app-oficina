package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WorkshopEntity
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.util.ExportHelper
import com.example.util.Formatters

data class TrialSignupRequest(
  val companyName: String,
  val document: String,
  val phone: String,
  val email: String,
  val password: String,
  val confirmPassword: String,
  val termsAccepted: Boolean
)

@Composable
fun TrialSignupDialog(
  appName: String,
  onSubmit: (TrialSignupRequest, onResult: (Result<Unit>) -> Unit) -> Unit,
  onDismiss: () -> Unit
) {
  var companyName by remember { mutableStateOf("") }
  var document by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }
  var termsAccepted by remember { mutableStateOf(false) }
  var showTermsText by remember { mutableStateOf(false) }
  var isSubmitting by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = RacingOrange)
        Column {
          Text("Testar Grátis por 7 Dias", fontWeight = FontWeight.Black)
          Text(
            "Sem cartão • Acesso imediato ao painel completo",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedTextField(
          value = companyName,
          onValueChange = { companyName = it; error = null },
          label = { Text("Nome da Oficina / Empresa *") },
          leadingIcon = { Icon(Icons.Filled.Business, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("trial_company_input")
        )
        OutlinedTextField(
          value = document,
          onValueChange = { document = it.filter { c -> c.isDigit() || c == '.' || c == '-' || c == '/' }.take(18); error = null },
          label = { Text("CPF ou CNPJ *") },
          leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth().testTag("trial_document_input")
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it.filter { c -> c.isDigit() || c == '(' || c == ')' || c == '-' || c == ' ' }.take(16); error = null },
          label = { Text("Telefone / WhatsApp *") },
          leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          modifier = Modifier.fillMaxWidth().testTag("trial_phone_input")
        )
        OutlinedTextField(
          value = email,
          onValueChange = { email = it.trim(); error = null },
          label = { Text("E-mail (será seu login principal) *") },
          leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          modifier = Modifier.fillMaxWidth().testTag("trial_email_input")
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it; error = null },
          label = { Text("Senha (mín. 6 caracteres) *") },
          leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
          trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
              Icon(
                if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = if (showPassword) "Ocultar senha" else "Mostrar senha"
              )
            }
          },
          visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          modifier = Modifier.fillMaxWidth().testTag("trial_password_input")
        )
        OutlinedTextField(
          value = confirmPassword,
          onValueChange = { confirmPassword = it; error = null },
          label = { Text("Confirmar Senha *") },
          leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
          visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          modifier = Modifier.fillMaxWidth().testTag("trial_confirm_password_input")
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { termsAccepted = !termsAccepted; error = null }
            .padding(vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Checkbox(
            checked = termsAccepted,
            onCheckedChange = { termsAccepted = it; error = null },
            modifier = Modifier.testTag("trial_terms_checkbox")
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              "Li e aceito os Termos de Uso e Política de Privacidade.",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium
            )
            Text(
              if (showTermsText) "Ocultar resumo dos termos" else "Ver resumo dos termos",
              style = MaterialTheme.typography.labelSmall,
              color = SteelBlue,
              modifier = Modifier.clickable { showTermsText = !showTermsText }
            )
          }
        }

        AnimatedVisibility(visible = showTermsText) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = "Ao iniciar o teste grátis no $appName, sua oficina recebe 7 dias corridos de acesso completo. Após o vencimento, o acesso às abas operacionais é bloqueado automaticamente até a ativação/renovação do contrato com o administrador da plataforma. Nenhum dado cadastrado será apagado.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(10.dp)
            )
          }
        }

        AnimatedVisibility(visible = error != null) {
          Text(
            text = error.orEmpty(),
            color = RubyCrit,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          isSubmitting = true
          error = null
          onSubmit(
            TrialSignupRequest(
              companyName = companyName,
              document = document,
              phone = phone,
              email = email,
              password = password,
              confirmPassword = confirmPassword,
              termsAccepted = termsAccepted
            )
          ) { res ->
            isSubmitting = false
            res.onFailure { err -> error = err.message ?: "Não foi possível concluir o cadastro." }
          }
        },
        enabled = !isSubmitting,
        colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
        modifier = Modifier.height(48.dp).testTag("trial_submit_button")
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        } else {
          Text("Iniciar Teste Grátis", fontWeight = FontWeight.Bold)
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Cancelar") }
    }
  )
}

@Composable
fun TrialCountdownBanner(
  workshop: WorkshopEntity,
  trustedNowMs: Long,
  platformAdminWhatsapp: String,
  appName: String,
  modifier: Modifier = Modifier
) {
  if (!workshop.isTrial()) return

  val context = LocalContext.current
  val hoursLeft = workshop.hoursUntilDue(trustedNowMs).coerceAtLeast(0L)
  val daysLeft = workshop.daysUntilDue(trustedNowMs).coerceAtLeast(0L)
  val isUrgent = hoursLeft <= 48L

  val accent = when {
    hoursLeft <= 24L -> RubyCrit
    isUrgent -> AmberWarn
    else -> SteelBlue
  }

  val message = if (isUrgent) {
    val timeText = if (hoursLeft <= 24L) "$hoursLeft hora(s)" else "$daysLeft dia(s)"
    "Seu teste termina em $timeText! Renove agora para evitar o bloqueio automático."
  } else {
    "Período de teste: restam $daysLeft dia(s). Fale com o administrador para ativar seu plano."
  }

  val whatsappMsg = remember(workshop, appName, daysLeft) {
    buildString {
      appendLine("Olá! Quero ativar/renovar o plano do *$appName*.")
      appendLine("• *Empresa:* ${workshop.tradeName}")
      if (workshop.cnpj.isNotBlank()) appendLine("• *CPF/CNPJ:* ${workshop.cnpj}")
      if (workshop.email.isNotBlank()) appendLine("• *E-mail:* ${workshop.email}")
      appendLine("• *Status:* Período de Teste ($daysLeft dia(s) restante(s))")
    }.trimEnd()
  }

  Surface(
    color = accent.copy(alpha = if (isUrgent) 0.16f else 0.12f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    modifier = modifier.fillMaxWidth().testTag("trial_countdown_banner")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Icon(
        imageVector = if (isUrgent) Icons.Filled.Warning else Icons.Filled.LockClock,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(18.dp)
      )
      Text(
        text = message,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f)
      )
      Button(
        onClick = { ExportHelper.shareViaWhatsApp(context, platformAdminWhatsapp, whatsappMsg) },
        colors = ButtonDefaults.buttonColors(containerColor = accent),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.height(40.dp).testTag("trial_renew_cta_button")
      ) {
        Text("Ativar / Renovar", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
      }
    }
  }
}

@Composable
fun SubscriptionBlockedScreen(
  workshop: WorkshopEntity,
  userEmail: String,
  platformAdminWhatsapp: String,
  appName: String,
  isChecking: Boolean,
  onRecheckStatus: () -> Unit,
  onLogout: () -> Unit
) {
  val context = LocalContext.current
  val isTrialExpired = workshop.isTrialExpiredContext()

  val title = if (isTrialExpired) {
    "Seu período de teste de 7 dias expirou"
  } else {
    "Seu contrato está vencido"
  }

  val whatsappMessage = remember(workshop, userEmail, appName, isTrialExpired) {
    buildString {
      appendLine("Olá! Preciso renovar meu acesso ao *$appName*.")
      appendLine("• *Empresa:* ${workshop.tradeName}")
      if (workshop.cnpj.isNotBlank()) appendLine("• *CPF/CNPJ:* ${workshop.cnpj}")
      appendLine("• *E-mail:* ${workshop.email.ifBlank { userEmail }}")
      appendLine("• *Situação:* ${if (isTrialExpired) "Teste de 7 dias expirado" else "Contrato vencido/bloqueado"}")
      appendLine("• *Expirou em:* ${Formatters.dateTime(workshop.subscriptionDueDate)}")
    }.trimEnd()
  }

  Surface(
    color = MaterialTheme.colorScheme.background,
    modifier = Modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.statusBars)
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(20.dp),
      contentAlignment = Alignment.Center
    ) {
      Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, RubyCrit.copy(alpha = 0.45f)),
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 500.dp)
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          Box(
            modifier = Modifier
              .size(68.dp)
              .clip(CircleShape)
              .background(RubyCrit.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.LockClock,
              contentDescription = null,
              tint = RubyCrit,
              modifier = Modifier.size(36.dp)
            )
          }

          Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
          )

          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(workshop.tradeName, fontWeight = FontWeight.Bold)
              if (workshop.cnpj.isNotBlank()) {
                Text("CPF/CNPJ: ${workshop.cnpj}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Text(
                "Expirou em: ${Formatters.dateTime(workshop.subscriptionDueDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = RubyCrit,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Surface(
            color = EmeraldOk.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(Icons.Filled.Shield, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(22.dp))
              Text(
                text = "Seus dados estão 100% seguros! Clientes, veículos, ordens de serviço, estoque e financeiro permanecem salvos aguardando renovação.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }

          Button(
            onClick = { ExportHelper.shareViaWhatsApp(context, platformAdminWhatsapp, whatsappMessage) },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("blocked_whatsapp_renew_button")
          ) {
            Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Renovar Contrato / WhatsApp", fontWeight = FontWeight.Bold)
          }

          OutlinedButton(
            onClick = onRecheckStatus,
            enabled = !isChecking,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("blocked_recheck_button")
          ) {
            if (isChecking) {
              CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            } else {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(if (isChecking) "Verificando no servidor..." else "Já renovei — Verificar Liberação", fontWeight = FontWeight.Bold)
          }

          TextButton(
            onClick = onLogout,
            modifier = Modifier.height(48.dp).testTag("blocked_logout_button")
          ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = RubyCrit, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Sair", color = RubyCrit, fontWeight = FontWeight.SemiBold)
          }

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SteelBlue, modifier = Modifier.size(14.dp))
            Text(
              "Validação protegida por horário oficial do servidor.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }
}
