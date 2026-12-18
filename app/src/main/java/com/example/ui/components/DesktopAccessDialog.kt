package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.DesktopSyncState
import com.example.server.DesktopServerState
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.util.Formatters

@Composable
fun DesktopAccessDialog(
  appName: String,
  state: DesktopServerState,
  syncState: DesktopSyncState = DesktopSyncState(),
  onStartServer: () -> Unit,
  onStopServer: () -> Unit,
  onRefreshIp: () -> Unit,
  onRevokeSessions: () -> Unit,
  onUpdateSyncUrl: (String) -> Unit = {},
  onTestSyncConnection: (String) -> Unit = {},
  onLoginSyncServer: (String, String) -> Unit = { _, _ -> },
  onRunSyncNow: () -> Unit = {},
  onDisconnectSync: () -> Unit = {},
  onDismiss: () -> Unit
) {
  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Servidor PC (.exe), 1 = Este Celular no Navegador

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (state.isRunning || syncState.isAuthenticated) EmeraldOk.copy(alpha = 0.14f) else SteelBlue.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = if (selectedTab == 0) Icons.Filled.Dns else Icons.Filled.Computer,
            contentDescription = null,
            tint = if (state.isRunning || syncState.isAuthenticated) EmeraldOk else SteelBlue,
            modifier = Modifier.size(22.dp)
          )
        }
        Column {
          Text(
            text = "Servidor & Desktop",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black
          )
          Text(
            text = "$appName • Banco SQLite local e navegador",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        TabRow(selectedTabIndex = selectedTab) {
          Tab(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            text = { Text("Servidor PC (.exe)", maxLines = 1, fontSize = 12.sp) },
            modifier = Modifier.testTag("desktop_tab_pc_server")
          )
          Tab(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            text = { Text("Navegador Local", maxLines = 1, fontSize = 12.sp) },
            modifier = Modifier.testTag("desktop_tab_phone_browser")
          )
        }
        Spacer(Modifier.height(12.dp))
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          if (selectedTab == 0) {
            DesktopPcSyncTabContent(
              syncState = syncState,
              onUpdateSyncUrl = onUpdateSyncUrl,
              onTestSyncConnection = onTestSyncConnection,
              onLoginSyncServer = onLoginSyncServer,
              onRunSyncNow = onRunSyncNow,
              onDisconnectSync = onDisconnectSync
            )
          } else {
            PhoneHostedBrowserTabContent(
              appName = appName,
              state = state,
              onStartServer = onStartServer,
              onStopServer = onStopServer,
              onRefreshIp = onRefreshIp,
              onRevokeSessions = onRevokeSessions
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
      ) { Text("Fechar") }
    }
  )
}

@Composable
private fun DesktopPcSyncTabContent(
  syncState: DesktopSyncState,
  onUpdateSyncUrl: (String) -> Unit,
  onTestSyncConnection: (String) -> Unit,
  onLoginSyncServer: (String, String) -> Unit,
  onRunSyncNow: () -> Unit,
  onDisconnectSync: () -> Unit
) {
  var urlInput by remember(syncState.serverUrl) { mutableStateOf(syncState.serverUrl.ifBlank { "http://192.168.1.100:8080" }) }
  var username by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (syncState.isAuthenticated) EmeraldOk.copy(alpha = 0.12f) else SteelBlue.copy(alpha = 0.10f),
    border = BorderStroke(1.dp, if (syncState.isAuthenticated) EmeraldOk.copy(alpha = 0.4f) else SteelBlue.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Icon(
        imageVector = if (syncState.isAuthenticated) Icons.Filled.CloudDone else Icons.Filled.Dns,
        contentDescription = null,
        tint = if (syncState.isAuthenticated) EmeraldOk else SteelBlue,
        modifier = Modifier.size(20.dp)
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = when {
            syncState.isAuthenticated -> "Conectado como ${syncState.connectedUserName}"
            syncState.isConnected -> "Servidor encontrado (${syncState.remoteDatabaseName})"
            else -> "Conectar ao AutoGestServer.exe no PC"
          },
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold
        )
        if (syncState.lastSyncAtMs > 0L) {
          Text(
            text = "Última sinc.: ${Formatters.dateTime(syncState.lastSyncAtMs)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }

  OutlinedTextField(
    value = urlInput,
    onValueChange = {
      urlInput = it
      onUpdateSyncUrl(it)
    },
    label = { Text("Endereço do servidor no PC") },
    placeholder = { Text("http://192.168.1.50:8080") },
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
    modifier = Modifier.fillMaxWidth().testTag("pc_sync_url_input")
  )

  OutlinedButton(
    onClick = { onTestSyncConnection(urlInput) },
    enabled = !syncState.isBusy,
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pc_sync_test_button")
  ) {
    if (syncState.isBusy) {
      CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
    } else {
      Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
    }
    Spacer(Modifier.width(6.dp))
    Text("Testar Conexão com o PC", fontWeight = FontWeight.Bold)
  }

  if (syncState.isConnected && !syncState.isAuthenticated && !syncState.needsInitialSetup) {
    HorizontalDivider()
    Text("Login do servidor desktop (PC)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    OutlinedTextField(
      value = username,
      onValueChange = { username = it },
      label = { Text("Usuário ou E-mail") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("pc_sync_user_input")
    )
    OutlinedTextField(
      value = password,
      onValueChange = { password = it },
      label = { Text("Senha") },
      singleLine = true,
      visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
      trailingIcon = {
        IconButton(onClick = { showPassword = !showPassword }) {
          Icon(if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Mostrar senha")
        }
      },
      modifier = Modifier.fillMaxWidth().testTag("pc_sync_pass_input")
    )
    Button(
      onClick = { onLoginSyncServer(username, password) },
      enabled = !syncState.isBusy,
      colors = ButtonDefaults.buttonColors(containerColor = SteelBlue),
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pc_sync_login_button")
    ) {
      Text("Entrar no Servidor do PC", fontWeight = FontWeight.Bold)
    }
  }

  if (syncState.isAuthenticated) {
    Button(
      onClick = onRunSyncNow,
      enabled = !syncState.isBusy,
      colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pc_sync_now_button")
    ) {
      Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(if (syncState.isBusy) "Sincronizando..." else "Sincronizar Agora (Enviar + Receber)", fontWeight = FontWeight.Bold)
    }
    TextButton(
      onClick = onDisconnectSync,
      modifier = Modifier.fillMaxWidth().height(48.dp)
    ) {
      Text("Desconectar do PC", color = RubyCrit, fontWeight = FontWeight.Bold)
    }
  }

  if (!syncState.statusMessage.isNullOrBlank()) {
    Surface(
      color = (if (syncState.isError) RubyCrit else EmeraldOk).copy(alpha = 0.12f),
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, (if (syncState.isError) RubyCrit else EmeraldOk).copy(alpha = 0.4f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Text(
        text = syncState.statusMessage,
        color = if (syncState.isError) RubyCrit else MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(10.dp)
      )
    }
  }

  HorizontalDivider()
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = AmberWarn.copy(alpha = 0.10f),
    modifier = Modifier.fillMaxWidth()
  ) {
    Text(
      text = "Para criar o arquivo AutoGestServer.exe no Windows, exporte o projeto em ZIP, abra a pasta desktop_server/ e execute build_exe.bat. O banco real autogest_producao.db fica salvo na mesma pasta do .exe.",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(10.dp)
    )
  }
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = EmeraldOk.copy(alpha = 0.10f),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Icon(Icons.Filled.Shield, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(18.dp))
      Text(
        "Sincronização aditiva: nenhum dado existente no celular ou no PC é apagado ou resetado.",
        style = MaterialTheme.typography.labelSmall
      )
    }
  }
}

@Composable
private fun PhoneHostedBrowserTabContent(
  appName: String,
  state: DesktopServerState,
  onStartServer: () -> Unit,
  onStopServer: () -> Unit,
  onRefreshIp: () -> Unit,
  onRevokeSessions: () -> Unit
) {
  val context = LocalContext.current
  var copiedNotice by remember { mutableStateOf(false) }
  val statusColor = if (state.isRunning) EmeraldOk else MaterialTheme.colorScheme.onSurfaceVariant

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (state.isRunning) EmeraldOk.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, if (state.isRunning) EmeraldOk.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f)
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(statusColor)
        )
        Column {
          Text(
            text = if (state.isRunning) "Servidor Online" else "Servidor Desligado",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (state.isRunning) EmeraldOk else MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = if (state.isRunning) {
              "${state.activeSessions} sessão(ões) ativa(s) no navegador"
            } else {
              "Ative para abrir este celular no navegador"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      Switch(
        checked = state.isRunning,
        onCheckedChange = { enabled ->
          copiedNotice = false
          if (enabled) onStartServer() else onStopServer()
        },
        modifier = Modifier.testTag("desktop_server_toggle")
      )
    }
  }

  if (!state.errorMessage.isNullOrBlank()) {
    Surface(
      color = RubyCrit.copy(alpha = 0.12f),
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, RubyCrit.copy(alpha = 0.35f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Text(
        text = state.errorMessage,
        color = RubyCrit,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(10.dp)
      )
    }
  }

  if (state.isRunning && state.url.isNotBlank()) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, SteelBlue.copy(alpha = 0.45f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Endereço para o navegador:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
          )
          TextButton(
            onClick = onRefreshIp,
            modifier = Modifier.testTag("desktop_refresh_ip_button")
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Atualizar IP", fontSize = 11.sp)
          }
        }
        Text(
          text = state.url,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Black,
          fontSize = 17.sp,
          color = SteelBlue,
          modifier = Modifier.testTag("desktop_server_url_text")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          Button(
            onClick = {
              val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
              cm?.setPrimaryClip(ClipData.newPlainText("URL Desktop $appName", state.url))
              copiedNotice = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("desktop_copy_url_button")
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (copiedNotice) "Copiado!" else "Copiar", fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = {
              val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                  Intent.EXTRA_TEXT,
                  "Acesse o $appName pelo navegador do computador (mesma rede Wi-Fi): ${state.url}"
                )
              }
              runCatching {
                context.startActivity(Intent.createChooser(shareIntent, "Compartilhar link Desktop"))
              }
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("desktop_share_url_button")
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Enviar", fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    if (state.activeSessions > 0) {
      OutlinedButton(
        onClick = onRevokeSessions,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, RubyCrit.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("desktop_revoke_sessions_button")
      ) {
        Icon(Icons.Filled.Logout, contentDescription = null, tint = RubyCrit, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Desconectar sessões web (${state.activeSessions})", color = RubyCrit, fontWeight = FontWeight.Bold)
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Icon(Icons.Filled.Info, contentDescription = null, tint = SteelBlue, modifier = Modifier.size(16.dp))
      Text("Como acessar no computador", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
    Text(
      "1. Conecte o celular e o computador na mesma rede Wi-Fi.\n" +
        "2. Ative o servidor acima e copie o endereço exibido.\n" +
        "3. Abra o Chrome ou Edge no PC e cole o endereço.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}
