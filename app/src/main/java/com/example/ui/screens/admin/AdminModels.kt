package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserRole
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.ui.theme.VioletWait

enum class AdminSection(
  val route: String,
  val title: String,
  val shortLabel: String,
  val icon: ImageVector
) {
  EXEC_DASHBOARD("exec_dashboard", "Dashboard Executivo", "Geral", Icons.Filled.Dashboard),
  USERS("users", "Usuários & RBAC", "Usuários", Icons.Filled.Group),
  TEAMS("teams", "Equipes & Setores", "Equipes", Icons.Filled.Groups),
  APPROVALS("approvals", "Central de Aprovações", "Aprovações", Icons.Filled.Approval),
  SUPERVISION("supervision", "Supervisão Operacional", "Operação", Icons.Filled.Analytics),
  BRANCHES("branches", "Matriz & Filiais", "Unidades", Icons.Filled.Store),
  SUBSCRIPTIONS("subscriptions", "Clientes / Assinaturas", "Assinaturas", Icons.Filled.Verified),
  AUDIT("audit", "Auditoria & Backups", "Auditoria", Icons.Filled.Security),
  INTERFACE("interface", "Interface Ao Vivo", "Interface", Icons.Filled.ColorLens)
}

fun roleColorFor(role: UserRole): Color = when (role) {
  UserRole.SUPER_ADMIN -> VioletWait
  UserRole.GERENTE -> RacingOrange
  UserRole.CHEFE_OFICINA -> Color(0xFF0D9488)
  UserRole.ATENDENTE -> SteelBlue
  UserRole.ESTOQUISTA -> AmberWarn
  UserRole.FINANCEIRO -> Color(0xFF6366F1)
  UserRole.MECANICO -> EmeraldOk
}

fun roleColorFor(rawRole: String): Color = roleColorFor(UserRole.fromRaw(rawRole))

@Composable
fun AdminKpiCard(
  title: String,
  value: String,
  subtitle: String? = null,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
      }
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Black,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          fontSize = 10.sp,
          color = accent,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
fun StatusPill(
  text: String,
  color: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    color = color.copy(alpha = 0.14f),
    shape = RoundedCornerShape(99.dp),
    modifier = modifier
  ) {
    Text(
      text = text,
      color = color,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
    )
  }
}

fun approvalStatusColor(status: String): Color = when (status) {
  "APROVADA" -> EmeraldOk
  "REJEITADA" -> RubyCrit
  else -> AmberWarn
}
