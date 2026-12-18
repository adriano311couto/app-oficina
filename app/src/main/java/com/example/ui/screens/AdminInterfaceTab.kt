package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ThemeMode
import com.example.data.remote.AnnouncementSeverity
import com.example.data.remote.AppUiConfig
import com.example.data.remote.BrandColorPresets
import com.example.data.remote.RemoteUiSyncStatus
import com.example.ui.components.GlobalAnnouncementBanner
import com.example.ui.components.onAdminGoogleSignInClicked
import com.example.ui.components.signOutAdminGoogle
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.util.Formatters
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

@Composable
fun AdminInterfaceTab(
  currentConfig: AppUiConfig,
  syncStatus: RemoteUiSyncStatus,
  isPublishing: Boolean,
  onPublishConfig: (AppUiConfig) -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var firebaseUser by remember { mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull()) }
  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      firebaseUser = auth.currentUser
    }
    runCatching { Firebase.auth.addAuthStateListener(listener) }
    onDispose {
      runCatching { Firebase.auth.removeAuthStateListener(listener) }
    }
  }

  var authBusy by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  var appName by remember { mutableStateOf(currentConfig.appName) }
  var tagline by remember { mutableStateOf(currentConfig.tagline) }
  var primaryHex by remember { mutableStateOf(currentConfig.primaryColorHex) }
  var secondaryHex by remember { mutableStateOf(currentConfig.secondaryColorHex) }
  var defaultThemeMode by remember { mutableStateOf(currentConfig.parsedThemeMode) }
  var loginNoticeText by remember { mutableStateOf(currentConfig.loginNoticeText) }
  var showWorkshopBadge by remember { mutableStateOf(currentConfig.showWorkshopBadge) }
  var announcementEnabled by remember { mutableStateOf(currentConfig.announcementEnabled) }
  var announcementTitle by remember { mutableStateOf(currentConfig.announcementTitle) }
  var announcementMessage by remember { mutableStateOf(currentConfig.announcementMessage) }
  var announcementSeverity by remember { mutableStateOf(currentConfig.parsedSeverity) }
  var maintenanceMode by remember { mutableStateOf(currentConfig.maintenanceMode) }
  var maintenanceMessage by remember { mutableStateOf(currentConfig.maintenanceMessage) }
  var changeSummary by remember { mutableStateOf("") }

  LaunchedEffect(currentConfig.configVersion) {
    appName = currentConfig.appName
    tagline = currentConfig.tagline
    primaryHex = currentConfig.primaryColorHex
    secondaryHex = currentConfig.secondaryColorHex
    defaultThemeMode = currentConfig.parsedThemeMode
    loginNoticeText = currentConfig.loginNoticeText
    showWorkshopBadge = currentConfig.showWorkshopBadge
    announcementEnabled = currentConfig.announcementEnabled
    announcementTitle = currentConfig.announcementTitle
    announcementMessage = currentConfig.announcementMessage
    announcementSeverity = currentConfig.parsedSeverity
    maintenanceMode = currentConfig.maintenanceMode
    maintenanceMessage = currentConfig.maintenanceMessage
  }

  val draftConfig = AppUiConfig(
    configVersion = currentConfig.configVersion,
    appName = appName,
    tagline = tagline,
    primaryColorHex = primaryHex,
    secondaryColorHex = secondaryHex,
    defaultThemeMode = defaultThemeMode.name,
    announcementEnabled = announcementEnabled,
    announcementTitle = announcementTitle,
    announcementMessage = announcementMessage,
    announcementSeverity = announcementSeverity.name,
    maintenanceMode = maintenanceMode,
    maintenanceMessage = maintenanceMessage,
    loginNoticeText = loginNoticeText,
    showWorkshopBadge = showWorkshopBadge,
    lastChangeSummary = changeSummary.ifBlank { "Atualização de interface publicada pelo Admin" }
  )

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Live Cloud Sync Status & Google Admin Verification
    item {
      val (statusColor, statusIcon, statusLabel) = when (syncStatus) {
        is RemoteUiSyncStatus.Connecting -> Triple(SteelBlue, Icons.Filled.CloudSync, "Sincronizando com a nuvem...")
        is RemoteUiSyncStatus.Synced -> if (syncStatus.fromCloud) {
          Triple(EmeraldOk, Icons.Filled.CloudDone, "Ao vivo • Versão v${syncStatus.version} publicada")
        } else {
          Triple(AmberWarn, Icons.Filled.CloudSync, "Aguardando 1ª publicação (v${syncStatus.version} local)")
        }
        is RemoteUiSyncStatus.Error -> Triple(RubyCrit, Icons.Filled.CloudOff, syncStatus.message)
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "Atualizações em Tempo Real",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
              Text(
                statusLabel,
                style = MaterialTheme.typography.bodySmall,
                color = statusColor
              )
            }
          }
          if (syncStatus is RemoteUiSyncStatus.Synced && syncStatus.lastUpdatedMillis != null) {
            Text(
              "Última publicação: ${Formatters.dateTime(syncStatus.lastUpdatedMillis)} • \"${currentConfig.lastChangeSummary}\"",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            val activeGoogle = firebaseUser
            if (activeGoogle == null) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Text(
                  "Conecte a conta Google autorizada do Administrador para enviar atualizações a todos os apps instalados.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                authError?.let {
                  Text(it, style = MaterialTheme.typography.bodySmall, color = RubyCrit)
                }
                Button(
                  onClick = {
                    authBusy = true
                    authError = null
                    onAdminGoogleSignInClicked(
                      context = context,
                      scope = scope,
                      onAuthSuccess = {
                        authBusy = false
                        authError = null
                      },
                      onAuthError = { msg ->
                        authBusy = false
                        authError = msg
                      },
                      onAuthCancelled = {
                        authBusy = false
                      }
                    )
                  },
                  enabled = !authBusy,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_google_signin_button")
                ) {
                  if (authBusy) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.onPrimary
                    )
                  } else {
                    Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Conectar conta Google (Admin)")
                  }
                }
              }
            } else {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(22.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    activeGoogle.displayName?.ifBlank { "Google Admin" } ?: "Google Admin",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    activeGoogle.email.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                OutlinedButton(
                  onClick = { signOutAdminGoogle(context, scope) },
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                  Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Sair")
                }
              }
            }
          }
        }
      }
    }

    // 2. Live Preview Card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Pré-visualização ao Vivo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Surface(
            color = draftConfig.primaryColor,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  draftConfig.appName.ifBlank { "AutoGest" }.uppercase(),
                  color = Color.White,
                  fontWeight = FontWeight.Black,
                  letterSpacing = 1.sp,
                  fontSize = 18.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                if (draftConfig.tagline.isNotBlank()) {
                  Text(
                    draftConfig.tagline,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
              Surface(
                color = draftConfig.secondaryColor,
                shape = RoundedCornerShape(8.dp)
              ) {
                Text(
                  "v${currentConfig.configVersion + 1}",
                  color = Color.White,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
            }
          }
          GlobalAnnouncementBanner(config = draftConfig)
        }
      }
    }

    // 3. Identity & Theme
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.ColorLens, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Identidade Visual e Tema", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }

          OutlinedTextField(
            value = appName,
            onValueChange = { if (it.length <= 40) appName = it },
            label = { Text("Nome do Aplicativo") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("admin_ui_appname_input")
          )

          OutlinedTextField(
            value = tagline,
            onValueChange = { if (it.length <= 80) tagline = it },
            label = { Text("Subtítulo / Selo") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          Text("Cor Principal da Interface", style = MaterialTheme.typography.labelLarge)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            BrandColorPresets.all.forEach { preset ->
              val selected = primaryHex.equals(preset.primaryHex, ignoreCase = true)
              val color = AppUiConfig.parseHexColor(preset.primaryHex, MaterialTheme.colorScheme.primary)
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                  .clip(RoundedCornerShape(10.dp))
                  .clickable {
                    primaryHex = preset.primaryHex
                    secondaryHex = preset.secondaryHex
                  }
                  .padding(4.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(44.dp)
                    .background(color, CircleShape)
                    .border(
                      width = if (selected) 3.dp else 1.dp,
                      color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                      shape = CircleShape
                    ),
                  contentAlignment = Alignment.Center
                ) {
                  if (selected) {
                    Icon(Icons.Filled.Check, contentDescription = preset.label, tint = Color.White, modifier = Modifier.size(20.dp))
                  }
                }
                Spacer(Modifier.height(4.dp))
                Text(preset.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
              }
            }
          }

          Text("Tema Padrão para Todos os Apps", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
              ThemeMode.SYSTEM to "Sistema",
              ThemeMode.LIGHT to "Claro",
              ThemeMode.DARK to "Escuro"
            ).forEach { (mode, label) ->
              FilterChip(
                selected = defaultThemeMode == mode,
                onClick = { defaultThemeMode = mode },
                label = { Text(label) }
              )
            }
          }

          OutlinedTextField(
            value = loginNoticeText,
            onValueChange = { if (it.length <= 200) loginNoticeText = it },
            label = { Text("Texto informativo na tela de Login") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text("Exibir faixa de mensalidade nas oficinas", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
              Text("Mostra dias restantes para vencer (R$ 80,00/mês).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = showWorkshopBadge, onCheckedChange = { showWorkshopBadge = it })
          }
        }
      }
    }

    // 4. Global Announcement Banner
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text("Aviso Global em Todos os Apps", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Switch(
              checked = announcementEnabled,
              onCheckedChange = { announcementEnabled = it },
              modifier = Modifier.testTag("admin_ui_announcement_switch")
            )
          }

          if (announcementEnabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              AnnouncementSeverity.entries.forEach { sev ->
                FilterChip(
                  selected = announcementSeverity == sev,
                  onClick = { announcementSeverity = sev },
                  label = { Text(sev.label) }
                )
              }
            }
            OutlinedTextField(
              value = announcementTitle,
              onValueChange = { if (it.length <= 80) announcementTitle = it },
              label = { Text("Título do aviso") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("admin_ui_announcement_title")
            )
            OutlinedTextField(
              value = announcementMessage,
              onValueChange = { if (it.length <= 300) announcementMessage = it },
              label = { Text("Mensagem exibida aos usuários") },
              minLines = 2,
              modifier = Modifier.fillMaxWidth()
            )
          }
        }
      }
    }

    // 5. Maintenance Mode
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (maintenanceMode) AmberWarn else MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f)
            ) {
              Icon(Icons.Filled.Construction, contentDescription = null, tint = AmberWarn)
              Column {
                Text("Modo Manutenção", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  "Pausa oficinas temporariamente (Admin continua livre).",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
          }
          if (maintenanceMode) {
            OutlinedTextField(
              value = maintenanceMessage,
              onValueChange = { if (it.length <= 300) maintenanceMessage = it },
              label = { Text("Mensagem de manutenção") },
              minLines = 2,
              modifier = Modifier.fillMaxWidth()
            )
          }
        }
      }
    }

    // 6. Publish Summary & Actions
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = changeSummary,
            onValueChange = { if (it.length <= 200) changeSummary = it },
            label = { Text("Resumo desta atualização (enviado aos apps)") },
            placeholder = { Text("Ex.: Nova cor principal e aviso de manutenção") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          Button(
            onClick = {
              onPublishConfig(draftConfig)
              changeSummary = ""
            },
            enabled = !isPublishing && firebaseUser != null,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("publish_ui_update_button")
          ) {
            if (isPublishing) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
              )
              Spacer(Modifier.width(8.dp))
              Text("Publicando atualização...")
            } else {
              Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(20.dp))
              Spacer(Modifier.width(8.dp))
              Text("Publicar para Todos os Apps")
            }
          }

          if (firebaseUser == null) {
            Text(
              "Conecte sua conta Google acima para habilitar a publicação global.",
              style = MaterialTheme.typography.bodySmall,
              color = AmberWarn
            )
          }

          OutlinedButton(
            onClick = {
              appName = "AutoGest"
              tagline = "PLATAFORMA MULTI-OFICINAS"
              primaryHex = "#EA580C"
              secondaryHex = "#0284C7"
              defaultThemeMode = ThemeMode.SYSTEM
              loginNoticeText = "Ambiente seguro com acesso exclusivo para usuários autorizados pelo Administrador."
              showWorkshopBadge = true
              announcementEnabled = false
              announcementTitle = ""
              announcementMessage = ""
              announcementSeverity = AnnouncementSeverity.INFO
              maintenanceMode = false
              maintenanceMessage = "Estamos realizando uma atualização programada. Voltamos em instantes."
              changeSummary = "Restaurado visual padrão"
            },
            modifier = Modifier.fillMaxWidth().height(48.dp)
          ) {
            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Restaurar Padrão no Rascunho")
          }
        }
      }
    }
  }
}
