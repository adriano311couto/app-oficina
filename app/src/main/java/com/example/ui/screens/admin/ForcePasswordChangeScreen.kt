package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.UserEntity
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit

@Composable
fun ForcePasswordChangeScreen(
  user: UserEntity,
  onChangePassword: (newPassword: String, confirmPassword: String, onResult: (Result<Unit>) -> Unit) -> Unit,
  onLogout: () -> Unit
) {
  var newPassword by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }
  var isSaving by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<String?>(null) }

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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 460.dp)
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
              .size(64.dp)
              .clip(CircleShape)
              .background(AmberWarn.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.LockReset,
              contentDescription = null,
              tint = AmberWarn,
              modifier = Modifier.size(34.dp)
            )
          }

          Text(
            text = "Troca de Senha Obrigatória",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
          )

          Text(
            text = "Olá, ${user.fullName}. Por segurança, você acessou com uma senha temporária. Defina uma nova senha pessoal (mínimo 6 caracteres) para liberar o sistema.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
          )

          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Filled.Security, contentDescription = null, tint = RacingOrange, modifier = Modifier.size(18.dp))
              Text(
                text = "Login: @${user.username} • Sessão segura v${user.sessionVersion}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
              )
            }
          }

          OutlinedTextField(
            value = newPassword,
            onValueChange = { newPassword = it; error = null },
            label = { Text("Nova Senha *") },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
              IconButton(onClick = { showPassword = !showPassword }) {
                Icon(
                  imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = if (showPassword) "Ocultar senha" else "Mostrar senha"
                )
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("force_new_password_input")
          )

          OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it; error = null },
            label = { Text("Confirmar Nova Senha *") },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("force_confirm_password_input")
          )

          error?.let {
            Text(
              text = it,
              color = RubyCrit,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center
            )
          }

          Button(
            onClick = {
              if (newPassword.length < 6) {
                error = "A nova senha deve ter pelo menos 6 caracteres."
                return@Button
              }
              if (newPassword != confirmPassword) {
                error = "A confirmação de senha não coincide."
                return@Button
              }
              isSaving = true
              onChangePassword(newPassword, confirmPassword) { res ->
                isSaving = false
                res.onFailure { err -> error = err.message ?: "Não foi possível atualizar a senha." }
              }
            },
            enabled = !isSaving,
            colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("force_password_submit_button")
          ) {
            if (isSaving) {
              CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp)
              )
            } else {
              Text("Salvar Nova Senha e Entrar", fontWeight = FontWeight.Bold)
            }
          }

          TextButton(
            onClick = onLogout,
            modifier = Modifier
              .height(48.dp)
              .testTag("force_password_logout_button")
          ) {
            Icon(
              Icons.AutoMirrored.Filled.Logout,
              contentDescription = null,
              tint = RubyCrit,
              modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("Sair desta conta", color = RubyCrit, fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}
