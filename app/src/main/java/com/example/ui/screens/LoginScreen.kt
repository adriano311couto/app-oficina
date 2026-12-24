package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.RecoveryChannel
import com.example.data.RecoveryDispatchPayload
import com.example.data.remote.AppUiConfig
import com.example.ui.components.GlobalAnnouncementBanner
import com.example.ui.components.LiveUpdateNoticeBanner
import com.example.ui.components.TrialSignupDialog
import com.example.ui.components.TrialSignupRequest
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.SteelBlue
import com.example.util.ExportHelper

@Composable
fun LoginScreen(
  isLoading: Boolean,
  errorMessage: String?,
  onLogin: (username: String, password: String) -> Unit,
  onClearError: () -> Unit,
  onRequestRecovery: (
    identifier: String,
    channel: RecoveryChannel,
    onResult: (Result<RecoveryDispatchPayload>) -> Unit
  ) -> Unit,
  onConfirmRecovery: (
    code: String,
    newPassword: String,
    confirmPassword: String,
    onResult: (Result<String>) -> Unit
  ) -> Unit,
  onCancelRecovery: () -> Unit,
  onRegisterTrial: (TrialSignupRequest, onResult: (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) },
  remoteUiConfig: AppUiConfig = AppUiConfig(),
  liveUpdateBanner: String? = null,
  onDismissLiveUpdate: () -> Unit = {}
) {
  var username by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var showRecoveryDialog by remember { mutableStateOf(false) }
  var showTrialDialog by remember { mutableStateOf(false) }
  var recoverySuccessBanner by remember { mutableStateOf<String?>(null) }
  val focusManager = LocalFocusManager.current

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .imePadding()
        .windowInsetsPadding(WindowInsets.navigationBars),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Hero Banner Header
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(250.dp)
          .background(Slate950)
      ) {
        Image(
          painter = painterResource(R.drawable.img_workshop_banner),
          contentDescription = "AutoGest Plataforma de Oficinas",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
          alpha = 0.42f
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(
                  Slate950.copy(alpha = 0.45f),
                  Slate900.copy(alpha = 0.88f),
                  MaterialTheme.colorScheme.background
                )
              )
            )
        )
        Column(
          modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 24.dp, vertical = 20.dp),
          verticalArrangement = Arrangement.Bottom
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
              painter = painterResource(R.drawable.img_workshop_logo),
              contentDescription = "Logo AutoGest",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
              Text(
                text = remoteUiConfig.appName.ifBlank { "AutoGest" }.uppercase(),
                style = MaterialTheme.typography.headlineLarge.copy(
                  color = Color.White,
                  letterSpacing = 2.sp,
                  fontWeight = FontWeight.Black
                ),
                maxLines = 1
              )
              if (remoteUiConfig.tagline.isNotBlank()) {
                Surface(
                  color = remoteUiConfig.primaryColor.copy(alpha = 0.94f),
                  shape = RoundedCornerShape(6.dp)
                ) {
                  Text(
                    text = remoteUiConfig.tagline.uppercase(),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    maxLines = 1
                  )
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = remoteUiConfig.loginNoticeText.ifBlank {
              "Ambiente seguro com acesso exclusivo para usuários autorizados pelo Administrador."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFE2E8F0)
          )
        }
      }

      LiveUpdateNoticeBanner(message = liveUpdateBanner, onDismiss = onDismissLiveUpdate)
      GlobalAnnouncementBanner(config = remoteUiConfig)

      // Login Card
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp)
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            Text(
              text = "Entrar no Sistema",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold
            )

            AnimatedVisibility(visible = recoverySuccessBanner != null) {
              Surface(
                color = EmeraldOk.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(18.dp))
                  Text(
                    text = recoverySuccessBanner.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                  )
                }
              }
            }

            OutlinedTextField(
              value = username,
              onValueChange = {
                username = it
                onClearError()
                recoverySuccessBanner = null
              },
              label = { Text("Usuário / Login") },
              leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Next
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("login_username_input")
            )

            OutlinedTextField(
              value = password,
              onValueChange = {
                password = it
                onClearError()
                recoverySuccessBanner = null
              },
              label = { Text("Senha") },
              leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
              trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                  Icon(
                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (passwordVisible) "Ocultar senha" else "Mostrar senha"
                  )
                }
              },
              visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
              ),
              keyboardActions = KeyboardActions(
                onDone = {
                  focusManager.clearFocus()
                  onLogin(username, password)
                }
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("login_password_input")
            )

            AnimatedVisibility(visible = errorMessage != null) {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                  )
                  Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.Medium
                  )
                }
              }
            }

            Button(
              onClick = {
                focusManager.clearFocus()
                recoverySuccessBanner = null
                onLogin(username, password)
              },
              enabled = !isLoading,
              colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("login_submit_button")
            ) {
              if (isLoading) {
                CircularProgressIndicator(
                  color = Color.White,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(20.dp)
                )
              } else {
                Text("Entrar", fontWeight = FontWeight.Bold, fontSize = 16.sp)
              }
            }

            OutlinedButton(
              onClick = {
                focusManager.clearFocus()
                onClearError()
                showTrialDialog = true
              },
              border = BorderStroke(1.5.dp, EmeraldOk),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("start_trial_button")
            ) {
              Icon(
                imageVector = Icons.Filled.RocketLaunch,
                contentDescription = null,
                tint = EmeraldOk,
                modifier = Modifier.size(18.dp)
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "Testar Grátis por 7 Dias",
                color = EmeraldOk,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp
              )
            }

            // Password recovery trigger
            TextButton(
              onClick = {
                onClearError()
                recoverySuccessBanner = null
                showRecoveryDialog = true
              },
              modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("forgot_password_button")
            ) {
              Icon(Icons.Filled.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Esqueci minha senha / Recuperar acesso", fontWeight = FontWeight.SemiBold)
            }
          }
        }

        // Restricted access notice (no demo accounts exposed)
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SteelBlue.copy(alpha = 0.14f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                Icons.Filled.AdminPanelSettings,
                contentDescription = null,
                tint = SteelBlue,
                modifier = Modifier.size(22.dp)
              )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                "Acesso Controlado",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
              Text(
                "O cadastro de teste grátis por 7 dias é feito apenas aqui, antes do login. Contas de equipe são liberadas exclusivamente pelo Administrador.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (showRecoveryDialog) {
    PasswordRecoveryDialog(
      initialIdentifier = username,
      onRequestRecovery = onRequestRecovery,
      onConfirmRecovery = onConfirmRecovery,
      onPasswordResetSuccess = { recoveredUsername ->
        username = recoveredUsername
        password = ""
        showRecoveryDialog = false
        recoverySuccessBanner = "Senha redefinida para @$recoveredUsername. Entre com sua nova senha."
      },
      onDismiss = {
        onCancelRecovery()
        showRecoveryDialog = false
      }
    )
  }

  if (showTrialDialog) {
    TrialSignupDialog(
      appName = remoteUiConfig.appName.ifBlank { "AutoGest" },
      onSubmit = { req, cb ->
        onRegisterTrial(req) { res ->
          res.onSuccess { showTrialDialog = false }
          cb(res)
        }
      },
      onDismiss = { showTrialDialog = false }
    )
  }
}

@Composable
private fun PasswordRecoveryDialog(
  initialIdentifier: String,
  onRequestRecovery: (
    identifier: String,
    channel: RecoveryChannel,
    onResult: (Result<RecoveryDispatchPayload>) -> Unit
  ) -> Unit,
  onConfirmRecovery: (
    code: String,
    newPassword: String,
    confirmPassword: String,
    onResult: (Result<String>) -> Unit
  ) -> Unit,
  onPasswordResetSuccess: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current

  var identifier by remember { mutableStateOf(initialIdentifier) }
  var selectedChannel by remember { mutableStateOf(RecoveryChannel.EMAIL) }
  var payload by remember { mutableStateOf<RecoveryDispatchPayload?>(null) }
  var dispatchOpened by remember { mutableStateOf<Boolean?>(null) }
  var code by remember { mutableStateOf("") }
  var newPassword by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var showPasswords by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<String?>(null) }
  var busy by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.LockReset, contentDescription = null, tint = RacingOrange)
        Text("Recuperar Senha")
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (payload == null) {
          Text(
            "Informe seu login, e-mail ou telefone cadastrado e escolha como deseja receber o código de 6 dígitos.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          OutlinedTextField(
            value = identifier,
            onValueChange = {
              identifier = it
              error = null
            },
            label = { Text("Login, E-mail ou Telefone *") },
            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("recovery_identifier_input")
          )

          Text("Enviar código por:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            RecoveryChannel.entries.forEach { ch ->
              val icon = when (ch) {
                RecoveryChannel.EMAIL -> Icons.Filled.Email
                RecoveryChannel.WHATSAPP -> Icons.Filled.Chat
                RecoveryChannel.SMS -> Icons.Filled.Sms
              }
              FilterChip(
                selected = selectedChannel == ch,
                onClick = {
                  selectedChannel = ch
                  error = null
                },
                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(ch.label) },
                modifier = Modifier.testTag("recovery_channel_${ch.name.lowercase()}")
              )
            }
          }

          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Filled.Info, contentDescription = null, tint = SteelBlue, modifier = Modifier.size(18.dp))
              Text(
                "O código será enviado usando o app de ${selectedChannel.label} do dispositivo para o contato cadastrado na sua conta.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        } else {
          val active = payload ?: return@Column
          Surface(
            color = if (dispatchOpened == false) AmberWarn.copy(alpha = 0.14f) else EmeraldOk.copy(alpha = 0.12f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, if (dispatchOpened == false) AmberWarn.copy(alpha = 0.4f) else EmeraldOk.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = if (dispatchOpened == false) {
                  "Nenhum app de ${active.channel.label} disponível"
                } else {
                  "Código preparado para ${active.channel.label}"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (dispatchOpened == false) AmberWarn else EmeraldOk
              )
              Text(
                text = if (dispatchOpened == false) {
                  "Este dispositivo não possui app de ${active.channel.label} configurado para envio. Solicite a redefinição direta ao Administrador."
                } else {
                  "Destino: ${active.maskedDestination} • Validade: 10 minutos."
                },
                style = MaterialTheme.typography.bodySmall
              )
            }
          }

          OutlinedButton(
            onClick = {
              dispatchOpened = ExportHelper.dispatchRecoveryCode(
                context = context,
                channel = active.channel,
                destination = active.rawDestination,
                fullName = active.fullName,
                code = active.codeForDispatch
              )
            },
            modifier = Modifier.fillMaxWidth()
          ) {
            Text("Abrir ${active.channel.label} novamente")
          }

          OutlinedTextField(
            value = code,
            onValueChange = {
              code = it.filter(Char::isDigit).take(6)
              error = null
            },
            label = { Text("Código de 6 dígitos *") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("recovery_code_input")
          )

          OutlinedTextField(
            value = newPassword,
            onValueChange = {
              newPassword = it
              error = null
            },
            label = { Text("Nova senha (mín. 4 caracteres) *") },
            visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showPasswords = !showPasswords }) {
                Icon(
                  if (showPasswords) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = "Alternar visibilidade"
                )
              }
            },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("recovery_new_password_input")
          )

          OutlinedTextField(
            value = confirmPassword,
            onValueChange = {
              confirmPassword = it
              error = null
            },
            label = { Text("Confirmar nova senha *") },
            visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("recovery_confirm_password_input")
          )
        }

        AnimatedVisibility(visible = error != null) {
          Text(
            text = error.orEmpty(),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
          )
        }
      }
    },
    confirmButton = {
      if (payload == null) {
        Button(
          onClick = {
            busy = true
            error = null
            onRequestRecovery(identifier, selectedChannel) { res ->
              busy = false
              res.onSuccess { p ->
                payload = p
                dispatchOpened = ExportHelper.dispatchRecoveryCode(
                  context = context,
                  channel = p.channel,
                  destination = p.rawDestination,
                  fullName = p.fullName,
                  code = p.codeForDispatch
                )
              }.onFailure { err ->
                error = err.message ?: "Não foi possível gerar o código."
              }
            }
          },
          enabled = !busy,
          colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
          modifier = Modifier.testTag("recovery_send_code_button")
        ) {
          Text(if (busy) "Verificando..." else "Enviar Código")
        }
      } else {
        Button(
          onClick = {
            busy = true
            error = null
            onConfirmRecovery(code, newPassword, confirmPassword) { res ->
              busy = false
              res.onSuccess { recoveredUsername ->
                onPasswordResetSuccess(recoveredUsername)
              }.onFailure { err ->
                error = err.message ?: "Não foi possível redefinir a senha."
              }
            }
          },
          enabled = !busy,
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
          modifier = Modifier.testTag("recovery_confirm_button")
        ) {
          Text(if (busy) "Validando..." else "Redefinir Senha")
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar") }
    }
  )
}
