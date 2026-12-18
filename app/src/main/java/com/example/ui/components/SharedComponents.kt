package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DamageMarker
import com.example.data.model.DamageType
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MercosulBlue
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.VioletWait
import com.example.util.Formatters

@Composable
fun MercosulPlateBadge(
  plate: String,
  modifier: Modifier = Modifier
) {
  val formatted = Formatters.formatPlate(plate)
  val isMercosul = Formatters.isMercosulPlate(plate)
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(6.dp))
      .border(1.dp, if (isMercosul) MercosulBlue else Color(0xFF475569), RoundedCornerShape(6.dp)),
    color = if (isMercosul) Color.White else Color(0xFFE2E8F0)
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Box(
        modifier = Modifier
          .width(86.dp)
          .height(10.dp)
          .background(if (isMercosul) MercosulBlue else Color(0xFF64748B)),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = if (isMercosul) "BRASIL" else "BR",
          fontSize = 6.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          letterSpacing = 1.sp
        )
      }
      Text(
        text = formatted.ifBlank { "AAA0A00" },
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        color = Color(0xFF0F172A),
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        maxLines = 1
      )
    }
  }
}

@Composable
fun StatusPill(
  label: String,
  color: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    color = color.copy(alpha = 0.14f),
    shape = RoundedCornerShape(99.dp),
    border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
  ) {
    Text(
      text = label,
      color = color,
      style = MaterialTheme.typography.labelMedium,
      maxLines = 1,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
    )
  }
}

@Composable
fun SectionHeader(
  title: String,
  subtitle: String? = null,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
    if (actionLabel != null && onAction != null) {
      TextButton(onClick = onAction) {
        Text(text = actionLabel, color = MaterialTheme.colorScheme.primary)
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  description: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(56.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp)
          )
        }
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(4.dp))
        Button(onClick = onAction, modifier = Modifier.testTag("empty_state_action")) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun ConfirmDeleteDialog(
  title: String,
  message: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Outlined.DeleteOutline,
        contentDescription = "Confirmar exclusão",
        tint = MaterialTheme.colorScheme.error
      )
    },
    title = { Text(title) },
    text = { Text(message) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.testTag("confirm_delete_button")
      ) {
        Text("Excluir")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancelar")
      }
    }
  )
}

@Composable
fun FuelLevelGaugeSlider(
  percent: Int,
  onChange: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  val color = when {
    percent <= 20 -> RubyCrit
    percent <= 45 -> AmberWarn
    else -> EmeraldOk
  }
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Outlined.LocalGasStation, contentDescription = "Combustível", tint = color)
          Text("Nível de Combustível", style = MaterialTheme.typography.titleSmall)
        }
        StatusPill(label = "$percent%", color = color)
      }
      Slider(
        value = percent.toFloat(),
        onValueChange = { onChange(it.toInt().coerceIn(0, 100)) },
        valueRange = 0f..100f,
        steps = 7,
        colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color)
      )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf("E (0%)", "1/4", "1/2", "3/4", "F (100%)").forEach { lbl ->
          Text(lbl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
  }
}

fun damageTypeColor(type: DamageType): Color = when (type) {
  DamageType.RISCO -> AmberWarn
  DamageType.AMASSADO -> RacingOrange
  DamageType.TRINCA -> RubyCrit
  DamageType.ITEM_SOLTO -> VioletWait
}

fun inferVehicleZone(x: Float, y: Float): String = when {
  y < 0.22f -> "Frente / Para-choque"
  y > 0.78f -> "Traseira / Porta-malas"
  x < 0.34f && y < 0.50f -> "Lateral Dianteira Esq."
  x < 0.34f -> "Lateral Traseira Esq."
  x > 0.66f && y < 0.50f -> "Lateral Dianteira Dir."
  x > 0.66f -> "Lateral Traseira Dir."
  y < 0.42f -> "Capô / Para-brisa"
  y > 0.60f -> "Vidro Traseiro"
  else -> "Teto"
}

@Composable
fun VehicleDamageDiagram(
  markers: List<DamageMarker>,
  selectedType: DamageType,
  onAddMarker: (x: Float, y: Float, zone: String) -> Unit,
  onRemoveMarker: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val outlineColor = MaterialTheme.colorScheme.onSurfaceVariant
  val bodyFill = MaterialTheme.colorScheme.surfaceContainerHigh
  val glassColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(250.dp)
        .clip(MaterialTheme.shapes.medium)
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
        .pointerInput(selectedType) {
          detectTapGestures { offset ->
            val xf = (offset.x / size.width).coerceIn(0.05f, 0.95f)
            val yf = (offset.y / size.height).coerceIn(0.05f, 0.95f)
            onAddMarker(xf, yf, inferVehicleZone(xf, yf))
          }
        }
    ) {
      Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        val w = size.width
        val h = size.height
        val carW = w * 0.42f
        val carH = h * 0.88f
        val left = (w - carW) / 2f
        val top = (h - carH) / 2f

        // Wheels
        val wheelW = carW * 0.14f
        val wheelH = carH * 0.16f
        val wheelColor = outlineColor.copy(alpha = 0.55f)
        drawRoundRect(wheelColor, Offset(left - wheelW * 0.6f, top + carH * 0.12f), Size(wheelW, wheelH), CornerRadius(8f, 8f))
        drawRoundRect(wheelColor, Offset(left + carW - wheelW * 0.4f, top + carH * 0.12f), Size(wheelW, wheelH), CornerRadius(8f, 8f))
        drawRoundRect(wheelColor, Offset(left - wheelW * 0.6f, top + carH * 0.70f), Size(wheelW, wheelH), CornerRadius(8f, 8f))
        drawRoundRect(wheelColor, Offset(left + carW - wheelW * 0.4f, top + carH * 0.70f), Size(wheelW, wheelH), CornerRadius(8f, 8f))

        // Side mirrors
        drawRoundRect(bodyFill, Offset(left - 18f, top + carH * 0.28f), Size(18f, 12f), CornerRadius(4f, 4f))
        drawRoundRect(bodyFill, Offset(left + carW, top + carH * 0.28f), Size(18f, 12f), CornerRadius(4f, 4f))

        // Main car body top-down silhouette
        drawRoundRect(
          color = bodyFill,
          topLeft = Offset(left, top),
          size = Size(carW, carH),
          cornerRadius = CornerRadius(carW * 0.34f, carW * 0.34f)
        )
        drawRoundRect(
          color = outlineColor,
          topLeft = Offset(left, top),
          size = Size(carW, carH),
          cornerRadius = CornerRadius(carW * 0.34f, carW * 0.34f),
          style = Stroke(width = 3f)
        )

        // Windshield
        val frontGlass = Path().apply {
          moveTo(left + carW * 0.14f, top + carH * 0.30f)
          lineTo(left + carW * 0.86f, top + carH * 0.30f)
          lineTo(left + carW * 0.78f, top + carH * 0.42f)
          lineTo(left + carW * 0.22f, top + carH * 0.42f)
          close()
        }
        drawPath(frontGlass, color = glassColor)
        drawPath(frontGlass, color = outlineColor.copy(alpha = 0.6f), style = Stroke(2f))

        // Rear glass
        val rearGlass = Path().apply {
          moveTo(left + carW * 0.22f, top + carH * 0.64f)
          lineTo(left + carW * 0.78f, top + carH * 0.64f)
          lineTo(left + carW * 0.85f, top + carH * 0.75f)
          lineTo(left + carW * 0.15f, top + carH * 0.75f)
          close()
        }
        drawPath(rearGlass, color = glassColor)
        drawPath(rearGlass, color = outlineColor.copy(alpha = 0.6f), style = Stroke(2f))

        // Roof panel
        drawRoundRect(
          color = outlineColor.copy(alpha = 0.35f),
          topLeft = Offset(left + carW * 0.20f, top + carH * 0.42f),
          size = Size(carW * 0.60f, carH * 0.22f),
          cornerRadius = CornerRadius(12f, 12f),
          style = Stroke(width = 2f)
        )

        // Damage markers drawn accurately
        markers.forEach { marker ->
          val cx = marker.xFraction * size.width
          val cy = marker.yFraction * size.height
          val c = damageTypeColor(marker.type)
          drawCircle(color = Color.White, radius = 16f, center = Offset(cx, cy))
          drawCircle(color = c, radius = 13f, center = Offset(cx, cy))
        }
      }
      // Corner helper hints
      Text(
        "FRENTE",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp)
      )
      Text(
        "TRASEIRA",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
      )
      Text(
        "ESQ",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp)
      )
      Text(
        "DIR",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp)
      )
    }

    if (markers.isNotEmpty()) {
      markers.forEach { m ->
        val c = damageTypeColor(m.type)
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, c.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
              Box(
                modifier = Modifier.size(22.dp).clip(CircleShape).background(c),
                contentAlignment = Alignment.Center
              ) {
                Text(m.type.symbol, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
              }
              Column {
                Text("${m.zoneLabel} • ${m.type.label}", style = MaterialTheme.typography.labelLarge)
                if (m.note.isNotBlank()) {
                  Text(m.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }
            Text(
              "Remover",
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.labelMedium,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onRemoveMarker(m.id) }
                .padding(horizontal = 8.dp, vertical = 6.dp)
            )
          }
        }
      }
    }
  }
}
