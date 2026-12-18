package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WorkshopEntity
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RubyCrit
import com.example.util.ExportHelper
import com.example.util.Formatters

@Composable
fun WorkshopInvoiceDialog(
  workshop: WorkshopEntity,
  isAdmin: Boolean,
  onRenew30Days: (() -> Unit)? = null,
  onExpireNow: (() -> Unit)? = null,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val expired = workshop.isSubscriptionExpired()
  val days = workshop.daysUntilDue()
  val statusColor = when {
    expired -> RubyCrit
    days <= 7L -> AmberWarn
    else -> EmeraldOk
  }
  val statusTitle = when {
    expired -> "MENSALIDADE VENCIDA"
    days <= 7L -> "VENCIMENTO PRÓXIMO"
    else -> "ASSINATURA ATIVA"
  }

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
            .background(statusColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            Icons.Filled.ReceiptLong,
            contentDescription = null,
            tint = statusColor,
            modifier = Modifier.size(22.dp)
          )
        }
        Column {
          Text(
            "Nota ${workshop.invoiceCode()}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black
          )
          Text(
            "Mensalidade de Reativação / Uso",
            style = MaterialTheme.typography.bodySmall,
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Highlighted Fee + Countdown card
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = statusColor.copy(alpha = 0.10f),
          border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text(
              statusTitle,
              color = statusColor,
              fontSize = 11.sp,
              fontWeight = FontWeight.Black,
              letterSpacing = 0.8.sp
            )
            Text(
              text = "${Formatters.brl(workshop.monthlyFee)} / mês",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Black,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = workshop.subscriptionStatusLabel(),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = statusColor
            )
          }
        }

        // Invoice Details
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          InvoiceDetailRow("Oficina", workshop.tradeName)
          if (workshop.cnpj.isNotBlank()) InvoiceDetailRow("CNPJ", workshop.cnpj)
          InvoiceDetailRow("Plano", workshop.plan)
          InvoiceDetailRow("Última Renovação", if (workshop.lastRenewedAt > 0L) Formatters.date(workshop.lastRenewedAt) else "-")
          InvoiceDetailRow("Data de Vencimento", Formatters.date(workshop.subscriptionDueDate))
          InvoiceDetailRow("Status da Conta", if (workshop.active && !expired) "Liberada" else "Bloqueada")
        }

        HorizontalDivider()

        // Admin-only renewal notice
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = RacingOrange, modifier = Modifier.size(18.dp))
            Text(
              "A renovação e reativação da conta (30 dias) são feitas exclusivamente pelo Administrador da plataforma.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        // Share / PDF buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = { ExportHelper.exportWorkshopInvoicePdf(context, workshop) },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1f)
              .height(46.dp)
              .testTag("invoice_pdf_button")
          ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(5.dp))
            Text("PDF", fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = {
              val msg = ExportHelper.buildWorkshopInvoiceText(workshop)
              ExportHelper.shareViaWhatsApp(context, workshop.phone, msg)
            },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1.3f)
              .height(46.dp)
              .testTag("invoice_whatsapp_button")
          ) {
            Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(5.dp))
            Text("Enviar Nota", fontWeight = FontWeight.Bold)
          }
        }

        // Admin-exclusive renewal controls
        if (isAdmin && onRenew30Days != null) {
          Spacer(Modifier.height(2.dp))
          Button(
            onClick = {
              onRenew30Days()
              onDismiss()
            },
            colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("invoice_admin_renew_button")
          ) {
            Icon(Icons.Filled.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Renovar +30 dias (Admin)", fontWeight = FontWeight.Bold)
          }
          if (!expired && onExpireNow != null) {
            TextButton(
              onClick = {
                onExpireNow()
                onDismiss()
              },
              modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("invoice_admin_expire_button")
            ) {
              Text("Marcar como vencida", color = RubyCrit, fontSize = 12.sp)
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Fechar") }
    }
  )
}

@Composable
private fun InvoiceDetailRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
  }
}
