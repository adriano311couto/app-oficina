package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CustomerEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopSettingsEntity
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.util.CustomerReportType
import com.example.util.ExportHelper
import com.example.util.Formatters

@Composable
fun CustomerWhatsAppReportDialog(
  customer: CustomerEntity,
  vehicles: List<VehicleEntity>,
  allOrders: List<ServiceOrderFull>,
  settings: WorkshopSettingsEntity,
  initialReportType: CustomerReportType = CustomerReportType.HISTORICO_COMPLETO,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current

  var reportType by remember { mutableStateOf(initialReportType) }
  var periodDays by remember { mutableStateOf<Int?>(null) }

  val filteredOrders = remember(customer.id, allOrders, periodDays) {
    ExportHelper.filterCustomerOrders(customer.id, allOrders, periodDays)
  }

  val reportMessage = remember(customer, vehicles, allOrders, settings, reportType, periodDays) {
    ExportHelper.buildCustomerReportText(
      customer = customer,
      vehicles = vehicles,
      allOrders = allOrders,
      settings = settings,
      reportType = reportType,
      periodDays = periodDays
    )
  }

  val cleanPhone = customer.phone.filter { it.isDigit() }
  val hasValidPhone = cleanPhone.length >= 10

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = EmeraldOk.copy(alpha = 0.14f),
          modifier = Modifier.size(38.dp)
        ) {
          Icon(
            Icons.Filled.Chat,
            contentDescription = null,
            tint = EmeraldOk,
            modifier = Modifier.padding(8.dp)
          )
        }
        Column {
          Text(
            "Relatório WhatsApp",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Text(
            "${customer.name} • ${filteredOrders.size} OS",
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (!hasValidPhone) {
          Surface(
            color = AmberWarn.copy(alpha = 0.12f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(18.dp))
              Text(
                "Telefone incompleto. O compartilhamento abrirá o seletor de contatos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }
        } else {
          Text(
            "Destino: ${Formatters.formatPhone(customer.phone)}",
            style = MaterialTheme.typography.labelMedium,
            color = EmeraldOk,
            fontWeight = FontWeight.SemiBold
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Tipo de Relatório", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            CustomerReportType.entries.forEach { type ->
              FilterChip(
                selected = reportType == type,
                onClick = { reportType = type },
                label = { Text(type.shortLabel) },
                modifier = Modifier.testTag("wa_report_type_${type.name.lowercase()}")
              )
            }
          }
          Text(
            reportType.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Período", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            listOf(
              null to "Tudo",
              7 to "7 dias",
              30 to "30 dias",
              90 to "90 dias"
            ).forEach { (days, label) ->
              FilterChip(
                selected = periodDays == days,
                onClick = { periodDays = days },
                label = { Text(label) }
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Pré-visualização", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          TextButton(
            onClick = {
              clipboard.setText(AnnotatedString(reportMessage))
              Toast.makeText(context, "Relatório copiado!", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.testTag("wa_copy_report_button")
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Copiar", fontSize = 12.sp)
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = EmeraldOk.copy(alpha = 0.08f),
          border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 220.dp)
              .verticalScroll(rememberScrollState())
              .padding(12.dp)
          ) {
            Text(
              text = reportMessage.replace("*", "").replace("_", ""),
              style = MaterialTheme.typography.bodySmall,
              lineHeight = 17.sp
            )
          }
        }

        Spacer(Modifier.height(2.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = {
              ExportHelper.exportCustomerReportPdf(
                context = context,
                customer = customer,
                vehicles = vehicles,
                allOrders = allOrders,
                settings = settings,
                reportType = reportType,
                periodDays = periodDays
              )
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("wa_send_pdf_button")
          ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("PDF", fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = {
              ExportHelper.shareViaWhatsApp(
                context = context,
                phone = customer.phone,
                message = reportMessage
              )
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = EmeraldOk,
              contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1.6f)
              .height(48.dp)
              .testTag("wa_send_now_button")
          ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Enviar WhatsApp", fontWeight = FontWeight.Bold)
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Fechar") }
    }
  )
}
