package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.AnnouncementSeverity
import com.example.data.remote.AppUiConfig
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue

@Composable
fun GlobalAnnouncementBanner(
  config: AppUiConfig,
  modifier: Modifier = Modifier
) {
  val hasContent = config.announcementEnabled &&
    (config.announcementTitle.isNotBlank() || config.announcementMessage.isNotBlank())
  AnimatedVisibility(visible = hasContent) {
    val accent = when (config.parsedSeverity) {
      AnnouncementSeverity.INFO -> SteelBlue
      AnnouncementSeverity.WARNING -> AmberWarn
      AnnouncementSeverity.CRITICAL -> RubyCrit
    }
    val icon = when (config.parsedSeverity) {
      AnnouncementSeverity.INFO -> Icons.Filled.Campaign
      AnnouncementSeverity.WARNING -> Icons.Filled.Warning
      AnnouncementSeverity.CRITICAL -> Icons.Filled.Info
    }

    Surface(
      modifier = modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .testTag("global_announcement_banner"),
      color = accent.copy(alpha = 0.14f),
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          if (config.announcementTitle.isNotBlank()) {
            Text(
              text = config.announcementTitle,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Bold
            )
          }
          if (config.announcementMessage.isNotBlank()) {
            Text(
              text = config.announcementMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }
}

@Composable
fun LiveUpdateNoticeBanner(
  message: String?,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  AnimatedVisibility(visible = !message.isNullOrBlank()) {
    Surface(
      modifier = modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp)
        .testTag("live_update_notice_banner"),
      color = EmeraldOk.copy(alpha = 0.14f),
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.45f))
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          Icons.Filled.CloudDone,
          contentDescription = null,
          tint = EmeraldOk,
          modifier = Modifier.size(18.dp)
        )
        Text(
          text = message.orEmpty(),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Dispensar aviso", modifier = Modifier.size(16.dp))
        }
      }
    }
  }
}

@Composable
fun MaintenanceModeScreen(
  config: AppUiConfig,
  onLogout: () -> Unit
) {
  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Image(
        painter = painterResource(R.drawable.img_workshop_logo),
        contentDescription = config.appName,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(72.dp)
          .clip(RoundedCornerShape(18.dp))
      )
      Spacer(Modifier.height(16.dp))
      Text(
        text = config.appName.uppercase(),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.5.sp
      )
      Spacer(Modifier.height(20.dp))
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.5f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .background(AmberWarn.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Filled.Build, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(26.dp))
          }
          Text(
            text = "Aplicativo em Manutenção",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
          )
          Text(
            text = config.maintenanceMessage.ifBlank {
              "Estamos aplicando melhorias na plataforma. Tente novamente em instantes."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
          )
          Text(
            text = "Versão atual da interface: v${config.configVersion}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.Gray
          )
        }
      }
      Spacer(Modifier.height(20.dp))
      OutlinedButton(onClick = onLogout) {
        Text("Voltar para o Login")
      }
    }
  }
}
