package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.RecoveryChannel
import com.example.data.local.CustomerEntity
import com.example.data.local.JsonCodec
import com.example.data.local.RescueOrderEntity
import com.example.data.local.RescueOrderStatus
import com.example.data.local.ServiceOrderFull
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopEntity
import com.example.data.local.WorkshopSettingsEntity
import com.example.data.model.OsItemType
import com.example.data.model.OsStatus
import java.io.File
import java.io.FileOutputStream

enum class CustomerReportType(val label: String, val shortLabel: String, val description: String) {
  HISTORICO_COMPLETO(
    "Relatório Completo",
    "Completo",
    "Resumo geral, veículos, todas as OS e total investido"
  ),
  ORCAMENTOS_PENDENTES(
    "Orçamentos e OS Abertas",
    "Abertas",
    "Somente ordens em andamento, aguardando peça ou aprovação"
  ),
  VEICULOS_MANUTENCAO(
    "Histórico por Veículo",
    "Veículos",
    "KM atual, peças trocadas e próxima revisão recomendada"
  ),
  FINANCEIRO_CLIENTE(
    "Extrato Financeiro",
    "Financeiro",
    "Valores entregues, em aberto, pendentes e descontos"
  )
}

object ExportHelper {
  fun buildOsTextSummary(full: ServiceOrderFull, settings: WorkshopSettingsEntity): String {
    val status = runCatching { OsStatus.valueOf(full.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
    val sb = StringBuilder()
    sb.appendLine("*${settings.tradeName.uppercase()}*")
    sb.appendLine("CNPJ: ${settings.cnpj} | Tel: ${Formatters.formatPhone(settings.phone)}")
    sb.appendLine("--------------------------------")
    sb.appendLine("*OS #${full.order.orderNumber}* — ${status.label}")
    sb.appendLine("Entrada: ${Formatters.dateTime(full.order.entryDate)}")
    sb.appendLine("Previsão: ${Formatters.dateTime(full.order.estimatedDelivery)}")
    sb.appendLine()
    sb.appendLine("*Cliente:* ${full.customer?.name ?: "Não informado"}")
    full.customer?.phone?.takeIf { it.isNotBlank() }?.let { sb.appendLine("Tel: ${Formatters.formatPhone(it)}") }
    full.vehicle?.let {
      sb.appendLine("*Veículo:* ${it.brand} ${it.model} (${it.year}) • Placa ${Formatters.formatPlate(it.plate)}")
      sb.appendLine("KM Entrada: ${Formatters.km(full.order.entryKm)} | Combustível: ${full.order.fuelLevelPercent}%")
    }
    full.mechanic?.let {
      sb.appendLine("*Mecânico Responsável:* ${it.name} (${it.specialty})")
    }
    if (full.order.customerComplaint.isNotBlank()) {
      sb.appendLine()
      sb.appendLine("*Relato do Cliente:* ${full.order.customerComplaint}")
    }
    if (full.order.technicalDiagnosis.isNotBlank()) {
      sb.appendLine("*Diagnóstico Técnico:* ${full.order.technicalDiagnosis}")
    }
    sb.appendLine()
    sb.appendLine("*Itens / Serviços:*")
    if (full.items.isEmpty()) {
      sb.appendLine("• Nenhum item adicionado")
    } else {
      full.items.forEach { item ->
        val tag = if (item.itemType == OsItemType.SERVICO.name) "MO" else if (item.suppliedByCustomer) "PEÇA CLIENTE" else "PEÇA"
        sb.appendLine("• [$tag] ${item.description} (${Formatters.qty(item.quantity)}x) = ${Formatters.brl(item.subtotal)}")
      }
    }
    sb.appendLine()
    if (full.order.generalDiscount > 0) {
      sb.appendLine("Subtotal: ${Formatters.brl(full.itemsSubtotal)}")
      sb.appendLine("Desconto: -${Formatters.brl(full.order.generalDiscount)}")
    }
    sb.appendLine("*TOTAL GERAL: ${Formatters.brl(full.total)}*")
    sb.appendLine()
    sb.appendLine("*Garantia (${full.order.warrantyDays} dias):* ${full.order.warrantyText}")
    if (full.order.excludeClientPartWarranty) {
      sb.appendLine("_Obs.: Peças fornecidas pelo próprio cliente não possuem garantia da oficina._")
    }
    return sb.toString().trimEnd()
  }

  fun filterCustomerOrders(
    customerId: Long,
    allOrders: List<ServiceOrderFull>,
    periodDays: Int?
  ): List<ServiceOrderFull> {
    val now = System.currentTimeMillis()
    val cutoff = periodDays?.let { now - it * 86_400_000L }
    return allOrders
      .filter { it.order.customerId == customerId }
      .filter { cutoff == null || it.order.entryDate >= cutoff }
      .sortedByDescending { it.order.entryDate }
  }

  fun buildCustomerReportText(
    customer: CustomerEntity,
    vehicles: List<VehicleEntity>,
    allOrders: List<ServiceOrderFull>,
    settings: WorkshopSettingsEntity,
    reportType: CustomerReportType,
    periodDays: Int? = null
  ): String {
    val customerOrders = filterCustomerOrders(customer.id, allOrders, periodDays)
    val nonCancelled = customerOrders.filter { it.order.status != OsStatus.CANCELADO.name }
    val openOrders = nonCancelled.filter {
      runCatching { OsStatus.valueOf(it.order.status).isOpen }.getOrDefault(true)
    }
    val deliveredOrders = nonCancelled.filter { it.order.status == OsStatus.PRONTO_ENTREGUE.name }
    val pendingQuotes = nonCancelled.filter { it.order.status == OsStatus.ORCAMENTO.name }

    val periodLabel = when (periodDays) {
      7 -> "Últimos 7 dias"
      30 -> "Últimos 30 dias"
      90 -> "Últimos 90 dias"
      else -> "Todo o histórico"
    }

    val sb = StringBuilder()
    sb.appendLine("*${settings.tradeName.uppercase()}*")
    if (settings.cnpj.isNotBlank() || settings.phone.isNotBlank()) {
      sb.appendLine("CNPJ: ${settings.cnpj.ifBlank { "-" }} | Tel: ${Formatters.formatPhone(settings.phone)}")
    }
    sb.appendLine("━━━━━━━━━━━━━━━━━━━━")
    sb.appendLine("*${reportType.label.uppercase()}*")
    sb.appendLine("Período: $periodLabel • Emitido em ${Formatters.date(System.currentTimeMillis())}")
    sb.appendLine()
    sb.appendLine("Olá, *${customer.name}*!")
    sb.appendLine("Segue o relatório individual dos seus atendimentos:")
    if (customer.document.isNotBlank()) {
      sb.appendLine("Doc.: ${Formatters.formatDocument(customer.document)}")
    }
    sb.appendLine()

    when (reportType) {
      CustomerReportType.HISTORICO_COMPLETO -> {
        val totalInvested = nonCancelled.sumOf { it.total }
        sb.appendLine("*RESUMO GERAL*")
        sb.appendLine("• Total de OS: ${nonCancelled.size} (${deliveredOrders.size} concluída(s) / ${openOrders.size} em aberto)")
        sb.appendLine("• Veículos cadastrados: ${vehicles.size}")
        sb.appendLine("• Total acumulado: *${Formatters.brl(totalInvested)}*")
        if (vehicles.isNotEmpty()) {
          sb.appendLine()
          sb.appendLine("*SEUS VEÍCULOS*")
          vehicles.forEach { v ->
            sb.appendLine("• ${v.brand} ${v.model} (${v.year}) — Placa *${Formatters.formatPlate(v.plate)}* • ${Formatters.km(v.currentKm)}")
          }
        }
        sb.appendLine()
        sb.appendLine("*ORDENS DE SERVIÇO*")
        if (customerOrders.isEmpty()) {
          sb.appendLine("• Nenhuma OS registrada neste período.")
        } else {
          customerOrders.forEach { full ->
            val st = runCatching { OsStatus.valueOf(full.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
            val plate = full.vehicle?.let { Formatters.formatPlate(it.plate) } ?: "Sem placa"
            sb.appendLine("• *OS #${full.order.orderNumber}* [$plate] — ${st.shortLabel}")
            sb.appendLine("  Data: ${Formatters.date(full.order.entryDate)} | KM: ${Formatters.km(full.order.entryKm)} | Total: *${Formatters.brl(full.total)}*")
            full.mechanic?.let { sb.appendLine("  Mecânico: ${it.name}") }
            if (full.items.isNotEmpty()) {
              val summaryItems = full.items.take(4).joinToString(", ") { it.description }
              val extra = if (full.items.size > 4) " (+${full.items.size - 4} itens)" else ""
              sb.appendLine("  Itens: $summaryItems$extra")
            }
          }
        }
      }

      CustomerReportType.ORCAMENTOS_PENDENTES -> {
        sb.appendLine("*ORÇAMENTOS E OS EM ANDAMENTO*")
        if (openOrders.isEmpty()) {
          sb.appendLine("• Não há orçamentos ou OS em aberto neste período. Tudo em dia!")
        } else {
          openOrders.forEach { full ->
            val st = runCatching { OsStatus.valueOf(full.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
            val vehicleDesc = full.vehicle?.let { "${it.brand} ${it.model} (${Formatters.formatPlate(it.plate)})" } ?: "Veículo não vinculado"
            sb.appendLine()
            sb.appendLine("*OS #${full.order.orderNumber}* — ${st.label}")
            sb.appendLine("Veículo: $vehicleDesc")
            sb.appendLine("Previsão: ${Formatters.dateTime(full.order.estimatedDelivery)}")
            if (full.order.technicalDiagnosis.isNotBlank()) {
              sb.appendLine("Diagnóstico: ${full.order.technicalDiagnosis}")
            }
            full.items.forEach { item ->
              val tag = if (item.itemType == OsItemType.SERVICO.name) "MO" else "PEÇA"
              sb.appendLine("  - [$tag] ${item.description} (${Formatters.qty(item.quantity)}x): ${Formatters.brl(item.subtotal)}")
            }
            sb.appendLine("Subtotal OS: *${Formatters.brl(full.total)}*")
          }
          sb.appendLine()
          sb.appendLine("*TOTAL EM ABERTO: ${Formatters.brl(openOrders.sumOf { it.total })}*")
          if (pendingQuotes.isNotEmpty()) {
            sb.appendLine("_Responda esta mensagem para aprovar seu(s) orçamento(s)!_")
          }
        }
      }

      CustomerReportType.VEICULOS_MANUTENCAO -> {
        sb.appendLine("*HISTÓRICO TÉCNICO POR VEÍCULO*")
        if (vehicles.isEmpty()) {
          sb.appendLine("• Nenhum veículo cadastrado para este cliente.")
        } else {
          vehicles.forEach { v ->
            val vOrders = customerOrders.filter { it.order.vehicleId == v.id && it.order.status != OsStatus.CANCELADO.name }
            sb.appendLine()
            sb.appendLine("*${v.brand} ${v.model} (${v.year})*")
            sb.appendLine("Placa: *${Formatters.formatPlate(v.plate)}* • Cor: ${v.color} • ${v.fuelType}")
            sb.appendLine("KM Atual: ${Formatters.km(v.currentKm)} | Próx. revisão sugerida: ${Formatters.km(v.currentKm + 10_000)}")
            if (vOrders.isEmpty()) {
              sb.appendLine("  • Sem manutenções neste período.")
            } else {
              vOrders.forEach { full ->
                val partsReplaced = full.items.filter { it.itemType == OsItemType.PECA.name }
                sb.appendLine("  • ${Formatters.date(full.order.entryDate)} (OS #${full.order.orderNumber} • ${Formatters.km(full.order.entryKm)}): ${Formatters.brl(full.total)}")
                if (partsReplaced.isNotEmpty()) {
                  sb.appendLine("    Peças: ${partsReplaced.joinToString(", ") { it.description }}")
                }
              }
            }
          }
        }
      }

      CustomerReportType.FINANCEIRO_CLIENTE -> {
        val deliveredTotal = deliveredOrders.sumOf { it.total }
        val inProgressTotal = openOrders.filter { it.order.status != OsStatus.ORCAMENTO.name }.sumOf { it.total }
        val quotesTotal = pendingQuotes.sumOf { it.total }
        val discountTotal = nonCancelled.sumOf { os -> os.order.generalDiscount + os.items.sumOf { it.discount } }
        sb.appendLine("*EXTRATO DE SERVIÇOS E VALORES*")
        sb.appendLine("• Serviços concluídos/entregues: *${Formatters.brl(deliveredTotal)}*")
        sb.appendLine("• OS em execução/aprovadas: *${Formatters.brl(inProgressTotal)}*")
        sb.appendLine("• Orçamentos pendentes: *${Formatters.brl(quotesTotal)}*")
        if (discountTotal > 0) {
          sb.appendLine("• Descontos concedidos: -${Formatters.brl(discountTotal)}")
        }
        sb.appendLine()
        sb.appendLine("*DETALHAMENTO*")
        if (nonCancelled.isEmpty()) {
          sb.appendLine("• Nenhum lançamento neste período.")
        } else {
          nonCancelled.forEach { full ->
            val st = runCatching { OsStatus.valueOf(full.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
            sb.appendLine("• OS #${full.order.orderNumber} (${Formatters.shortDate(full.order.entryDate)}) — ${st.shortLabel}: *${Formatters.brl(full.total)}*")
          }
        }
        sb.appendLine()
        sb.appendLine("*TOTAL DO PERÍODO: ${Formatters.brl(nonCancelled.sumOf { it.total })}*")
      }
    }

    sb.appendLine()
    sb.appendLine("━━━━━━━━━━━━━━━━━━━━")
    if (settings.address.isNotBlank()) sb.appendLine(settings.address)
    sb.appendLine("Dúvidas? Fale conosco pelo WhatsApp: ${Formatters.formatPhone(settings.phone)}")
    return sb.toString().trimEnd()
  }

  fun dispatchRecoveryCode(
    context: Context,
    channel: RecoveryChannel,
    destination: String,
    fullName: String,
    code: String
  ): Boolean {
    val message = buildString {
      appendLine("AutoGest — Recuperação de Senha")
      appendLine()
      appendLine("Olá, $fullName!")
      appendLine("Seu código de verificação é: $code")
      appendLine("Este código expira em 10 minutos.")
      appendLine("Se você não solicitou, ignore esta mensagem.")
    }.trimEnd()

    return when (channel) {
      RecoveryChannel.EMAIL -> {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
          data = Uri.parse("mailto:${Uri.encode(destination)}")
          putExtra(Intent.EXTRA_EMAIL, arrayOf(destination))
          putExtra(Intent.EXTRA_SUBJECT, "Código de recuperação — AutoGest")
          putExtra(Intent.EXTRA_TEXT, message)
        }
        runCatching { context.startActivity(intent); true }.getOrDefault(false)
      }
      RecoveryChannel.SMS -> {
        val digits = destination.filter { it.isDigit() }
        val intent = Intent(Intent.ACTION_SENDTO).apply {
          data = Uri.parse("smsto:$digits")
          putExtra("sms_body", message)
        }
        runCatching { context.startActivity(intent); true }.getOrDefault(false)
      }
      RecoveryChannel.WHATSAPP -> {
        val cleanPhone = destination.filter { it.isDigit() }
        val waUri = Uri.parse("https://wa.me/${Formatters.whatsappDigits(cleanPhone)}?text=${Uri.encode(message)}")
        val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in waPackages) {
          val direct = Intent(Intent.ACTION_VIEW, waUri).apply { setPackage(pkg) }
          if (runCatching { context.startActivity(direct) }.isSuccess) return true
        }
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, waUri)); true }.getOrDefault(false)
      }
    }
  }

  fun shareViaWhatsApp(context: Context, phone: String?, message: String) {
    val cleanPhone = phone?.filter { it.isDigit() }.orEmpty()
    val hasPhone = cleanPhone.length >= 10
    val waUri = if (hasPhone) {
      Uri.parse("https://wa.me/${Formatters.whatsappDigits(cleanPhone)}?text=${Uri.encode(message)}")
    } else null

    val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
    for (pkg in waPackages) {
      val directIntent = if (waUri != null) {
        Intent(Intent.ACTION_VIEW, waUri).apply { setPackage(pkg) }
      } else {
        Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_TEXT, message)
          setPackage(pkg)
        }
      }
      if (runCatching { context.startActivity(directIntent) }.isSuccess) {
        return
      }
    }

    // Fallback: open wa.me in browser or system share sheet
    val fallbackIntent = if (waUri != null) {
      Intent(Intent.ACTION_VIEW, waUri)
    } else {
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
      }
    }
    runCatching {
      context.startActivity(Intent.createChooser(fallbackIntent, "Enviar via WhatsApp"))
    }.onFailure {
      Toast.makeText(context, "Nenhum aplicativo disponível para envio.", Toast.LENGTH_SHORT).show()
    }
  }

  fun exportCustomerReportPdf(
    context: Context,
    customer: CustomerEntity,
    vehicles: List<VehicleEntity>,
    allOrders: List<ServiceOrderFull>,
    settings: WorkshopSettingsEntity,
    reportType: CustomerReportType,
    periodDays: Int? = null
  ) {
    runCatching {
      val customerOrders = filterCustomerOrders(customer.id, allOrders, periodDays)
      val nonCancelled = customerOrders.filter { it.order.status != OsStatus.CANCELADO.name }
      val periodLabel = when (periodDays) {
        7 -> "Últimos 7 dias"
        30 -> "Últimos 30 dias"
        90 -> "Últimos 90 dias"
        else -> "Todo o histórico"
      }

      val pdf = PdfDocument()
      val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
      var page = pdf.startPage(pageInfo)
      var canvas = page.canvas

      val headerBarPaint = Paint().apply { color = Color.parseColor("#0F172A") }
      val accentBarPaint = Paint().apply { color = Color.parseColor("#059669") }
      val whiteTitle = Paint().apply {
        color = Color.WHITE
        textSize = 17f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val whiteSub = Paint().apply {
        color = Color.parseColor("#CBD5E1")
        textSize = 9.5f
      }
      val boldPaint = Paint().apply {
        color = Color.parseColor("#0F172A")
        textSize = 10.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val bodyPaint = Paint().apply {
        color = Color.parseColor("#1E293B")
        textSize = 10f
      }
      val mutedPaint = Paint().apply {
        color = Color.parseColor("#64748B")
        textSize = 9f
      }
      val accentPaint = Paint().apply {
        color = Color.parseColor("#059669")
        textSize = 11.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val linePaint = Paint().apply {
        color = Color.parseColor("#CBD5E1")
        strokeWidth = 1f
      }

      fun drawHeader() {
        canvas.drawRect(0f, 0f, 595f, 84f, headerBarPaint)
        canvas.drawRect(0f, 84f, 595f, 90f, accentBarPaint)
        canvas.drawText(settings.tradeName, 36f, 36f, whiteTitle)
        canvas.drawText("CNPJ: ${settings.cnpj} • ${Formatters.formatPhone(settings.phone)}", 36f, 54f, whiteSub)
        canvas.drawText(settings.address, 36f, 70f, whiteSub)
        canvas.drawText("RELATÓRIO DO CLIENTE", 390f, 40f, Paint(whiteTitle).apply { textSize = 12f; color = Color.parseColor("#34D399") })
        canvas.drawText(periodLabel, 390f, 58f, whiteSub)
      }

      drawHeader()
      var y = 118f
      canvas.drawText(reportType.label.uppercase(), 36f, y, accentPaint)
      canvas.drawText("Emitido em ${Formatters.dateTime(System.currentTimeMillis())}", 395f, y, mutedPaint)
      y += 18f
      canvas.drawLine(36f, y, 559f, y, linePaint)
      y += 18f

      canvas.drawText("CLIENTE", 36f, y, boldPaint)
      y += 15f
      canvas.drawText("${customer.name}  |  ${if (customer.isCompany) "PJ" else "PF"}  |  Doc: ${Formatters.formatDocument(customer.document)}", 36f, y, bodyPaint)
      y += 14f
      canvas.drawText("WhatsApp: ${Formatters.formatPhone(customer.phone)}  |  E-mail: ${customer.email.ifBlank { "-" }}", 36f, y, bodyPaint)
      y += 18f

      if (vehicles.isNotEmpty()) {
        canvas.drawText("VEÍCULOS VINCULADOS (${vehicles.size})", 36f, y, boldPaint)
        y += 14f
        vehicles.forEach { v ->
          canvas.drawText(
            "• ${Formatters.formatPlate(v.plate)} — ${v.brand} ${v.model} (${v.year}) • ${v.color} • ${Formatters.km(v.currentKm)}",
            44f,
            y,
            bodyPaint
          )
          y += 14f
        }
        y += 6f
      }

      canvas.drawLine(36f, y, 559f, y, linePaint)
      y += 18f
      canvas.drawText("RESUMO FINANCEIRO", 36f, y, boldPaint)
      y += 16f
      val totalVal = nonCancelled.sumOf { it.total }
      val deliveredVal = nonCancelled.filter { it.order.status == OsStatus.PRONTO_ENTREGUE.name }.sumOf { it.total }
      val openVal = nonCancelled.filter { runCatching { OsStatus.valueOf(it.order.status).isOpen }.getOrDefault(true) }.sumOf { it.total }
      canvas.drawText("Total de OS: ${nonCancelled.size}", 36f, y, bodyPaint)
      canvas.drawText("Entregue: ${Formatters.brl(deliveredVal)}", 165f, y, bodyPaint)
      canvas.drawText("Em aberto: ${Formatters.brl(openVal)}", 315f, y, bodyPaint)
      canvas.drawText("Total: ${Formatters.brl(totalVal)}", 455f, y, accentPaint)
      y += 20f
      canvas.drawLine(36f, y, 559f, y, linePaint)
      y += 18f

      val ordersToShow = when (reportType) {
        CustomerReportType.ORCAMENTOS_PENDENTES ->
          nonCancelled.filter { runCatching { OsStatus.valueOf(it.order.status).isOpen }.getOrDefault(true) }
        else -> customerOrders
      }

      canvas.drawText("HISTÓRICO DE ORDENS DE SERVIÇO (${ordersToShow.size})", 36f, y, boldPaint)
      y += 16f

      if (ordersToShow.isEmpty()) {
        canvas.drawText("Nenhuma ordem de serviço encontrada para este filtro.", 36f, y, mutedPaint)
      } else {
        ordersToShow.forEach { full ->
          if (y > 760f) {
            pdf.finishPage(page)
            page = pdf.startPage(pageInfo)
            canvas = page.canvas
            drawHeader()
            y = 118f
          }
          val st = runCatching { OsStatus.valueOf(full.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
          val plate = full.vehicle?.let { Formatters.formatPlate(it.plate) } ?: "-"
          canvas.drawText("OS #${full.order.orderNumber}  [$plate]  —  ${st.label}", 36f, y, boldPaint)
          canvas.drawText(Formatters.brl(full.total), 485f, y, boldPaint)
          y += 14f
          canvas.drawText(
            "Data: ${Formatters.date(full.order.entryDate)}  |  KM: ${Formatters.km(full.order.entryKm)}" +
              (full.mechanic?.let { "  |  Mecânico: ${it.name}" } ?: ""),
            44f,
            y,
            mutedPaint
          )
          y += 13f
          if (full.items.isNotEmpty()) {
            val itemsLine = "Itens: " + full.items.joinToString(", ") { "${it.description} (${Formatters.qty(it.quantity)}x)" }
            y = drawWrappedText(canvas, itemsLine, 44f, y, 505f, mutedPaint)
          }
          y += 8f
          canvas.drawLine(36f, y, 559f, y, Paint(linePaint).apply { color = Color.parseColor("#E2E8F0") })
          y += 14f
        }
      }

      // Footer
      canvas.drawText(
        "Documento gerado por ${settings.tradeName} • ${Formatters.formatPhone(settings.phone)}",
        36f,
        812f,
        mutedPaint
      )

      pdf.finishPage(page)
      val safeName = customer.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)
      val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
      val pdfFile = File(exportDir, "Relatorio_${safeName}.pdf")
      FileOutputStream(pdfFile).use { pdf.writeTo(it) }
      pdf.close()

      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
      val caption = "Olá ${customer.name}, segue o ${reportType.label} da ${settings.tradeName}."
      sharePdfViaWhatsApp(context, uri, caption, "Enviar Relatório PDF • ${customer.name}")
    }.onFailure {
      Toast.makeText(context, "Erro ao gerar PDF do cliente: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
  }

  private fun sharePdfViaWhatsApp(context: Context, uri: Uri, caption: String, chooserTitle: String) {
    val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
    for (pkg in waPackages) {
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, caption)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        setPackage(pkg)
      }
      if (runCatching { context.startActivity(intent) }.isSuccess) {
        return
      }
    }
    val fallback = Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_TEXT, caption)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(fallback, chooserTitle))
  }

  fun exportOsPdf(context: Context, full: ServiceOrderFull, settings: WorkshopSettingsEntity) {
    runCatching {
      val pdf = PdfDocument()
      val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
      val page = pdf.startPage(pageInfo)
      val canvas = page.canvas

      val titlePaint = Paint().apply {
        color = Color.parseColor("#0F172A")
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val orangePaint = Paint().apply {
        color = Color.parseColor("#EA580C")
        textSize = 12f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val headerBarPaint = Paint().apply { color = Color.parseColor("#0F172A") }
      val accentBarPaint = Paint().apply { color = Color.parseColor("#EA580C") }
      val bodyPaint = Paint().apply {
        color = Color.parseColor("#1E293B")
        textSize = 10.5f
      }
      val mutedPaint = Paint().apply {
        color = Color.parseColor("#64748B")
        textSize = 9.5f
      }
      val boldPaint = Paint().apply {
        color = Color.parseColor("#0F172A")
        textSize = 10.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val linePaint = Paint().apply {
        color = Color.parseColor("#CBD5E1")
        strokeWidth = 1f
      }

      // Header band
      canvas.drawRect(0f, 0f, 595f, 88f, headerBarPaint)
      canvas.drawRect(0f, 88f, 595f, 94f, accentBarPaint)
      val whiteTitle = Paint(titlePaint).apply { color = Color.WHITE }
      val whiteSub = Paint(mutedPaint).apply { color = Color.parseColor("#CBD5E1") }

      canvas.drawText(settings.tradeName, 36f, 38f, whiteTitle)
      canvas.drawText("CNPJ: ${settings.cnpj} • ${Formatters.formatPhone(settings.phone)}", 36f, 56f, whiteSub)
      canvas.drawText(settings.address, 36f, 72f, whiteSub)
      canvas.drawText("OS #${full.order.orderNumber}", 480f, 44f, Paint(whiteTitle).apply { textSize = 20f; color = Color.parseColor("#F97316") })

      var y = 122f
      val status = runCatching { OsStatus.valueOf(full.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
      canvas.drawText("STATUS: ${status.label.uppercase()}", 36f, y, orangePaint)
      canvas.drawText("Entrada: ${Formatters.dateTime(full.order.entryDate)}   Previsão: ${Formatters.dateTime(full.order.estimatedDelivery)}", 240f, y, mutedPaint)
      y += 22f
      canvas.drawLine(36f, y, 559f, y, linePaint)
      y += 20f

      canvas.drawText("DADOS DO CLIENTE E VEÍCULO", 36f, y, boldPaint)
      y += 16f
      canvas.drawText("Cliente: ${full.customer?.name ?: "-"}  |  Doc: ${Formatters.formatDocument(full.customer?.document.orEmpty())}", 36f, y, bodyPaint)
      y += 15f
      canvas.drawText("Telefone: ${Formatters.formatPhone(full.customer?.phone.orEmpty())}  |  E-mail: ${full.customer?.email.orEmpty()}", 36f, y, bodyPaint)
      y += 15f
      full.vehicle?.let { v ->
        canvas.drawText("Veículo: ${v.brand} ${v.model} (${v.year}) - Cor: ${v.color}  |  Placa: ${Formatters.formatPlate(v.plate)}", 36f, y, bodyPaint)
        y += 15f
        canvas.drawText("Combustível veículo: ${v.fuelType}  |  KM: ${Formatters.km(full.order.entryKm)}  |  Nível tanque: ${full.order.fuelLevelPercent}%", 36f, y, bodyPaint)
        y += 15f
      }
      full.mechanic?.let { m ->
        canvas.drawText("Mecânico Responsável: ${m.name}  |  Especialidade: ${m.specialty}", 36f, y, boldPaint)
        y += 15f
      }
      y += 3f
      canvas.drawLine(36f, y, 559f, y, linePaint)
      y += 20f

      if (full.order.customerComplaint.isNotBlank()) {
        canvas.drawText("RELATO DO CLIENTE:", 36f, y, boldPaint)
        y += 15f
        y = drawWrappedText(canvas, full.order.customerComplaint, 36f, y, 520f, bodyPaint)
        y += 10f
      }
      if (full.order.technicalDiagnosis.isNotBlank()) {
        canvas.drawText("DIAGNÓSTICO TÉCNICO:", 36f, y, boldPaint)
        y += 15f
        y = drawWrappedText(canvas, full.order.technicalDiagnosis, 36f, y, 520f, bodyPaint)
        y += 10f
      }

      val damages = JsonCodec.decodeDamages(full.order.damagesJson)
      if (damages.isNotEmpty()) {
        canvas.drawText("AVARIAS REGISTRADAS NA VISTORIA (${damages.size}):", 36f, y, boldPaint)
        y += 14f
        damages.take(5).forEach {
          canvas.drawText("• ${it.zoneLabel}: ${it.type.label} ${if (it.note.isNotBlank()) "- ${it.note}" else ""}", 44f, y, mutedPaint)
          y += 13f
        }
        y += 6f
      }

      canvas.drawLine(36f, y, 559f, y, linePaint)
      y += 20f
      canvas.drawText("SERVIÇOS E PEÇAS", 36f, y, boldPaint)
      canvas.drawText("QTD", 370f, y, boldPaint)
      canvas.drawText("UNIT.", 420f, y, boldPaint)
      canvas.drawText("SUBTOTAL", 495f, y, boldPaint)
      y += 12f
      canvas.drawLine(36f, y, 559f, y, linePaint)
      y += 16f

      full.items.forEach { item ->
        if (y > 700f) return@forEach
        val tag = if (item.itemType == OsItemType.SERVICO.name) "[MO]" else if (item.suppliedByCustomer) "[CLI]" else "[PEÇA]"
        val desc = "$tag ${item.description}".take(54)
        canvas.drawText(desc, 36f, y, bodyPaint)
        canvas.drawText(Formatters.qty(item.quantity), 372f, y, bodyPaint)
        canvas.drawText(Formatters.brl(item.unitPrice), 416f, y, bodyPaint)
        canvas.drawText(Formatters.brl(item.subtotal), 492f, y, boldPaint)
        y += 16f
      }

      y += 8f
      canvas.drawLine(36f, y, 559f, y, linePaint)
      y += 18f
      if (full.order.generalDiscount > 0) {
        canvas.drawText("Desconto Geral:", 390f, y, bodyPaint)
        canvas.drawText("-${Formatters.brl(full.order.generalDiscount)}", 490f, y, bodyPaint)
        y += 16f
      }
      canvas.drawText("TOTAL GERAL:", 380f, y, Paint(titlePaint).apply { textSize = 13f })
      canvas.drawText(Formatters.brl(full.total), 482f, y, Paint(orangePaint).apply { textSize = 13f })
      y += 30f

      canvas.drawText("TERMOS E GARANTIA (${full.order.warrantyDays} dias)", 36f, y, boldPaint)
      y += 14f
      y = drawWrappedText(canvas, full.order.warrantyText, 36f, y, 520f, mutedPaint)
      if (full.order.excludeClientPartWarranty) {
        y += 6f
        y = drawWrappedText(
          canvas,
          "Atenção: Peças e insumos fornecidos diretamente pelo cliente NÃO possuem garantia da oficina.",
          36f, y, 520f, Paint(mutedPaint).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC) }
        )
      }

      // Signatures
      val sigY = 785f
      canvas.drawLine(50f, sigY, 240f, sigY, linePaint)
      canvas.drawText("Assinatura do Cliente", 95f, sigY + 14f, mutedPaint)
      canvas.drawLine(355f, sigY, 545f, sigY, linePaint)
      canvas.drawText("Responsável Técnico", 400f, sigY + 14f, mutedPaint)

      pdf.finishPage(page)
      val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
      val pdfFile = File(exportDir, "OS_${full.order.orderNumber}.pdf")
      FileOutputStream(pdfFile).use { pdf.writeTo(it) }
      pdf.close()

      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
      val share = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "OS #${full.order.orderNumber} - ${settings.tradeName}")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(share, "Compartilhar / Imprimir PDF"))
    }.onFailure {
      Toast.makeText(context, "Erro ao gerar PDF: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
  }

  fun buildWorkshopInvoiceText(workshop: WorkshopEntity): String {
    val expired = workshop.isSubscriptionExpired()
    val status = when {
      expired -> "VENCIDA (Conta Bloqueada)"
      workshop.daysUntilDue() <= 7L -> "A VENCER (${workshop.subscriptionStatusLabel()})"
      else -> "ATIVA (${workshop.subscriptionStatusLabel()})"
    }
    return buildString {
      appendLine("*AUTOGEST — NOTA DE MENSALIDADE*")
      appendLine("Nota: *${workshop.invoiceCode()}*")
      appendLine("━━━━━━━━━━━━━━━━━━━━")
      appendLine("*Oficina:* ${workshop.tradeName}")
      if (workshop.cnpj.isNotBlank()) appendLine("CNPJ: ${workshop.cnpj}")
      appendLine("Plano: ${workshop.plan}")
      appendLine()
      appendLine("*Valor Mensal: ${Formatters.brl(workshop.monthlyFee)}*")
      appendLine("Última Renovação: ${if (workshop.lastRenewedAt > 0L) Formatters.date(workshop.lastRenewedAt) else "-"}")
      appendLine("Vencimento: *${Formatters.date(workshop.subscriptionDueDate)}*")
      appendLine("Status: *$status*")
      appendLine()
      appendLine("_A renovação e reativação da conta (+30 dias) são realizadas exclusivamente pelo Administrador da plataforma._")
    }.trimEnd()
  }

  fun exportWorkshopInvoicePdf(context: Context, workshop: WorkshopEntity) {
    runCatching {
      val pdf = PdfDocument()
      val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
      val page = pdf.startPage(pageInfo)
      val canvas = page.canvas

      val expired = workshop.isSubscriptionExpired()
      val accentHex = when {
        expired -> "#DC2626"
        workshop.daysUntilDue() <= 7L -> "#D97706"
        else -> "#059669"
      }

      val headerPaint = Paint().apply { color = Color.parseColor("#0F172A") }
      val accentPaint = Paint().apply { color = Color.parseColor(accentHex) }
      val whiteTitle = Paint().apply {
        color = Color.WHITE
        textSize = 20f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val whiteSub = Paint().apply {
        color = Color.parseColor("#CBD5E1")
        textSize = 10f
      }
      val boldPaint = Paint().apply {
        color = Color.parseColor("#0F172A")
        textSize = 12f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val bodyPaint = Paint().apply {
        color = Color.parseColor("#1E293B")
        textSize = 11f
      }
      val mutedPaint = Paint().apply {
        color = Color.parseColor("#64748B")
        textSize = 9.5f
      }
      val linePaint = Paint().apply {
        color = Color.parseColor("#CBD5E1")
        strokeWidth = 1f
      }

      canvas.drawRect(0f, 0f, 595f, 92f, headerPaint)
      canvas.drawRect(0f, 92f, 595f, 99f, accentPaint)
      canvas.drawText("AUTOGEST MULTI-OFICINAS", 36f, 40f, whiteTitle)
      canvas.drawText("NOTA DE COBRANÇA / MENSALIDADE DO APLICATIVO", 36f, 62f, whiteSub)
      canvas.drawText(workshop.invoiceCode(), 465f, 44f, Paint(whiteTitle).apply { textSize = 18f; color = Color.parseColor("#F97316") })
      canvas.drawText("Emitida em ${Formatters.date(System.currentTimeMillis())}", 435f, 64f, whiteSub)

      var y = 138f
      canvas.drawText("DADOS DA OFICINA ASSINANTE", 36f, y, boldPaint)
      y += 18f
      canvas.drawText("Nome Fantasia: ${workshop.tradeName}", 36f, y, bodyPaint); y += 16f
      if (workshop.legalName.isNotBlank()) { canvas.drawText("Razão Social: ${workshop.legalName}", 36f, y, bodyPaint); y += 16f }
      if (workshop.cnpj.isNotBlank()) { canvas.drawText("CNPJ: ${workshop.cnpj}", 36f, y, bodyPaint); y += 16f }
      if (workshop.phone.isNotBlank()) { canvas.drawText("Telefone / WhatsApp: ${Formatters.formatPhone(workshop.phone)}", 36f, y, bodyPaint); y += 16f }
      if (workshop.address.isNotBlank()) { canvas.drawText("Endereço: ${workshop.address}", 36f, y, bodyPaint); y += 16f }

      y += 10f
      canvas.drawLine(36f, y, 559f, y, linePaint)
      y += 28f

      canvas.drawText("DETALHES DA ASSINATURA", 36f, y, boldPaint)
      y += 20f
      canvas.drawText("Descrição: Licença mensal de uso do aplicativo AutoGest (Plano ${workshop.plan})", 36f, y, bodyPaint); y += 18f
      canvas.drawText("Última Renovação: ${if (workshop.lastRenewedAt > 0L) Formatters.date(workshop.lastRenewedAt) else "-"}", 36f, y, bodyPaint); y += 18f
      canvas.drawText("Vencimento: ${Formatters.date(workshop.subscriptionDueDate)}  (${workshop.subscriptionStatusLabel()})", 36f, y, Paint(boldPaint).apply { color = Color.parseColor(accentHex) }); y += 30f

      // Total Box
      val boxPaint = Paint().apply { color = Color.parseColor("#F1F5F9") }
      canvas.drawRect(36f, y, 559f, y + 66f, boxPaint)
      canvas.drawText("VALOR MENSAL PARA RENOVAÇÃO / REATIVAÇÃO", 54f, y + 26f, mutedPaint)
      canvas.drawText("${Formatters.brl(workshop.monthlyFee)} / mês", 54f, y + 50f, Paint(boldPaint).apply { textSize = 20f; color = Color.parseColor(accentHex) })
      y += 96f

      y = drawWrappedText(
        canvas,
        "IMPORTANTE: A renovação por +30 dias e a reativação da conta após o vencimento são realizadas exclusivamente pelo Administrador da plataforma AutoGest.",
        36f,
        y,
        520f,
        mutedPaint
      )

      canvas.drawText("AutoGest Plataforma Multi-Oficinas • Documento Informativo de Mensalidade", 36f, 808f, mutedPaint)

      pdf.finishPage(page)
      val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
      val pdfFile = File(exportDir, "${workshop.invoiceCode()}.pdf")
      FileOutputStream(pdfFile).use { pdf.writeTo(it) }
      pdf.close()

      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
      sharePdfViaWhatsApp(
        context = context,
        uri = uri,
        caption = "Nota ${workshop.invoiceCode()} — ${workshop.tradeName} (${Formatters.brl(workshop.monthlyFee)}/mês)",
        chooserTitle = "Compartilhar Nota ${workshop.invoiceCode()}"
      )
    }.onFailure {
      Toast.makeText(context, "Erro ao gerar PDF da nota: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
  }

  fun buildRescueOrderText(order: RescueOrderEntity, settings: WorkshopSettingsEntity): String {
    val status = runCatching { RescueOrderStatus.valueOf(order.status) }.getOrDefault(RescueOrderStatus.ABERTA)
    val parts = order.parts
    return buildString {
      appendLine("*${settings.tradeName.uppercase()}*")
      if (settings.cnpj.isNotBlank() || settings.phone.isNotBlank()) {
        appendLine("CNPJ: ${settings.cnpj.ifBlank { "-" }} | Tel: ${Formatters.formatPhone(settings.phone)}")
      }
      appendLine("━━━━━━━━━━━━━━━━━━━━")
      appendLine("*OS DE SOCORRO #SOC-${order.rescueNumber}* — ${status.label}")
      appendLine("Data: ${Formatters.dateTime(order.createdAt)}")
      appendLine()
      appendLine("*Cliente:* ${order.customerName}")
      if (order.customerPhone.isNotBlank()) appendLine("Tel: ${Formatters.formatPhone(order.customerPhone)}")
      if (order.vehicleInfo.isNotBlank()) appendLine("Veículo: ${order.vehicleInfo}")
      if (order.location.isNotBlank()) appendLine("Local: ${order.location}")
      appendLine()
      appendLine("*Defeito mencionado:* ${order.reportedDefect}")
      appendLine()
      appendLine("*DESLOCAMENTO (KM)*")
      appendLine("• Ida: ${Formatters.qty(order.kmOneWay)} km × ${Formatters.brl(order.kmRate)} = ${Formatters.brl(order.oneWayCost)}")
      if (order.roundTrip) {
        appendLine("• Volta: ${Formatters.qty(order.returnKm)} km × ${Formatters.brl(order.kmRate)} = ${Formatters.brl(order.returnCost)}")
      }
      appendLine("• Total KM (${if (order.roundTrip) "Ida + Volta" else "Somente Ida"}): *${Formatters.qty(order.totalKm)} km = ${Formatters.brl(order.displacementTotal)}*")
      appendLine()
      appendLine("*PEÇAS GASTAS*")
      if (parts.isEmpty()) {
        appendLine("• Nenhuma peça informada")
      } else {
        parts.forEach { p ->
          appendLine("• ${p.description} (${Formatters.qty(p.quantity)}x ${Formatters.brl(p.unitPrice)}) = ${Formatters.brl(p.subtotal)}")
        }
      }
      appendLine("Subtotal Peças: ${Formatters.brl(order.partsTotal)}")
      appendLine("Mão de Obra: ${Formatters.brl(order.laborCost)}")
      appendLine()
      appendLine("*TOTAL GERAL: ${Formatters.brl(order.grandTotal)}*")
      if (order.notes.isNotBlank()) {
        appendLine()
        appendLine("Obs.: ${order.notes}")
      }
    }.trimEnd()
  }

  fun exportRescueOrderPdf(
    context: Context,
    order: RescueOrderEntity,
    settings: WorkshopSettingsEntity
  ) {
    runCatching {
      val pdf = PdfDocument()
      val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
      var page = pdf.startPage(pageInfo)
      var canvas = page.canvas

      val headerBarPaint = Paint().apply { color = Color.parseColor("#0F172A") }
      val accentBarPaint = Paint().apply { color = Color.parseColor("#DC2626") }
      val whiteTitle = Paint().apply {
        color = Color.WHITE
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val whiteSub = Paint().apply {
        color = Color.parseColor("#CBD5E1")
        textSize = 9.5f
      }
      val redAccent = Paint().apply {
        color = Color.parseColor("#DC2626")
        textSize = 12f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val boldPaint = Paint().apply {
        color = Color.parseColor("#0F172A")
        textSize = 10.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val bodyPaint = Paint().apply {
        color = Color.parseColor("#1E293B")
        textSize = 10.5f
      }
      val mutedPaint = Paint().apply {
        color = Color.parseColor("#64748B")
        textSize = 9.5f
      }
      val linePaint = Paint().apply {
        color = Color.parseColor("#CBD5E1")
        strokeWidth = 1f
      }
      val boxPaint = Paint().apply { color = Color.parseColor("#F1F5F9") }
      val totalBoxPaint = Paint().apply { color = Color.parseColor("#FEF2F2") }

      fun drawHeader() {
        canvas.drawRect(0f, 0f, 595f, 88f, headerBarPaint)
        canvas.drawRect(0f, 88f, 595f, 94f, accentBarPaint)
        canvas.drawText(settings.tradeName, 36f, 36f, whiteTitle)
        canvas.drawText("CNPJ: ${settings.cnpj.ifBlank { "-" }} • ${Formatters.formatPhone(settings.phone)}", 36f, 54f, whiteSub)
        canvas.drawText(settings.address, 36f, 70f, whiteSub)
        canvas.drawText("SOCORRO", 455f, 34f, Paint(whiteTitle).apply { textSize = 13f; color = Color.parseColor("#FCA5A5") })
        canvas.drawText("#SOC-${order.rescueNumber}", 455f, 58f, Paint(whiteTitle).apply { textSize = 19f; color = Color.WHITE })
      }

      drawHeader()
      var y = 122f
      val status = runCatching { RescueOrderStatus.valueOf(order.status) }.getOrDefault(RescueOrderStatus.ABERTA)
      canvas.drawText("ORDEM DE SERVIÇO DE SOCORRO — ${status.label.uppercase()}", 36f, y, redAccent)
      canvas.drawText("Emitida em ${Formatters.dateTime(order.createdAt)}", 405f, y, mutedPaint)
      y += 18f
      canvas.drawLine(36f, y, 559f, y, linePaint)
      y += 20f

      canvas.drawText("DADOS DO ATENDIMENTO", 36f, y, boldPaint)
      y += 16f
      canvas.drawText("Cliente: ${order.customerName}", 36f, y, bodyPaint)
      if (order.customerPhone.isNotBlank()) {
        canvas.drawText("Telefone: ${Formatters.formatPhone(order.customerPhone)}", 340f, y, bodyPaint)
      }
      y += 15f
      if (order.vehicleInfo.isNotBlank()) {
        canvas.drawText("Veículo: ${order.vehicleInfo}", 36f, y, bodyPaint)
        y += 15f
      }
      if (order.location.isNotBlank()) {
        y = drawWrappedText(canvas, "Local do socorro: ${order.location}", 36f, y, 520f, bodyPaint)
      }
      y += 4f
      canvas.drawText("DEFEITO MENCIONADO:", 36f, y, boldPaint)
      y += 15f
      y = drawWrappedText(canvas, order.reportedDefect, 36f, y, 520f, bodyPaint)
      y += 10f

      // Displacement Box (Ida + Volta)
      val dispBoxHeight = if (order.roundTrip) 94f else 74f
      canvas.drawRect(36f, y, 559f, y + dispBoxHeight, boxPaint)
      var by = y + 18f
      canvas.drawText("CÁLCULO DE DESLOCAMENTO (${if (order.roundTrip) "IDA + VOLTA" else "SOMENTE IDA"})", 48f, by, boldPaint)
      by += 18f
      canvas.drawText("Ida:", 48f, by, bodyPaint)
      canvas.drawText("${Formatters.qty(order.kmOneWay)} km  ×  ${Formatters.brl(order.kmRate)}/km", 130f, by, bodyPaint)
      canvas.drawText(Formatters.brl(order.oneWayCost), 468f, by, boldPaint)
      by += 16f
      if (order.roundTrip) {
        canvas.drawText("Volta:", 48f, by, bodyPaint)
        canvas.drawText("${Formatters.qty(order.returnKm)} km  ×  ${Formatters.brl(order.kmRate)}/km", 130f, by, bodyPaint)
        canvas.drawText(Formatters.brl(order.returnCost), 468f, by, boldPaint)
        by += 16f
      }
      canvas.drawLine(48f, by - 6f, 547f, by - 6f, linePaint)
      by += 6f
      canvas.drawText("Total KM Rodado: ${Formatters.qty(order.totalKm)} km", 48f, by, boldPaint)
      canvas.drawText(Formatters.brl(order.displacementTotal), 468f, by, Paint(boldPaint).apply { color = Color.parseColor("#DC2626") })
      y += dispBoxHeight + 18f

      // Parts Table
      canvas.drawText("PEÇAS GASTAS NO SOCORRO", 36f, y, boldPaint)
      canvas.drawText("QTD", 370f, y, boldPaint)
      canvas.drawText("UNIT.", 420f, y, boldPaint)
      canvas.drawText("SUBTOTAL", 488f, y, boldPaint)
      y += 10f
      canvas.drawLine(36f, y, 559f, y, linePaint)
      y += 16f

      val parts = order.parts
      if (parts.isEmpty()) {
        canvas.drawText("Nenhuma peça utilizada neste atendimento.", 36f, y, mutedPaint)
        y += 16f
      } else {
        parts.forEach { part ->
          if (y > 670f) {
            pdf.finishPage(page)
            page = pdf.startPage(pageInfo)
            canvas = page.canvas
            drawHeader()
            y = 122f
          }
          canvas.drawText(part.description.take(54), 36f, y, bodyPaint)
          canvas.drawText(Formatters.qty(part.quantity), 372f, y, bodyPaint)
          canvas.drawText(Formatters.brl(part.unitPrice), 416f, y, bodyPaint)
          canvas.drawText(Formatters.brl(part.subtotal), 488f, y, boldPaint)
          y += 16f
        }
      }

      y += 8f
      canvas.drawLine(36f, y, 559f, y, linePaint)
      y += 20f

      // Totals Summary
      canvas.drawText("Subtotal Deslocamento (${Formatters.qty(order.totalKm)} km):", 270f, y, bodyPaint)
      canvas.drawText(Formatters.brl(order.displacementTotal), 480f, y, boldPaint)
      y += 16f
      canvas.drawText("Subtotal Peças Gastas:", 270f, y, bodyPaint)
      canvas.drawText(Formatters.brl(order.partsTotal), 480f, y, boldPaint)
      y += 16f
      canvas.drawText("Mão de Obra:", 270f, y, bodyPaint)
      canvas.drawText(Formatters.brl(order.laborCost), 480f, y, boldPaint)
      y += 14f

      canvas.drawRect(255f, y, 559f, y + 36f, totalBoxPaint)
      canvas.drawText("TOTAL GERAL:", 270f, y + 23f, Paint(boldPaint).apply { textSize = 13f })
      canvas.drawText(Formatters.brl(order.grandTotal), 460f, y + 23f, Paint(redAccent).apply { textSize = 14f })
      y += 54f

      if (order.notes.isNotBlank()) {
        canvas.drawText("OBSERVAÇÕES:", 36f, y, boldPaint)
        y += 14f
        y = drawWrappedText(canvas, order.notes, 36f, y, 520f, mutedPaint)
      }

      // Signatures
      val sigY = 785f
      canvas.drawLine(50f, sigY, 240f, sigY, linePaint)
      canvas.drawText("Assinatura do Cliente", 95f, sigY + 14f, mutedPaint)
      canvas.drawLine(355f, sigY, 545f, sigY, linePaint)
      canvas.drawText("Responsável pelo Socorro", 390f, sigY + 14f, mutedPaint)

      pdf.finishPage(page)
      val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
      val pdfFile = File(exportDir, "OS_Socorro_${order.rescueNumber}.pdf")
      FileOutputStream(pdfFile).use { pdf.writeTo(it) }
      pdf.close()

      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
      val share = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "OS de Socorro #SOC-${order.rescueNumber} — ${order.customerName} (${Formatters.brl(order.grandTotal)})")
        putExtra(Intent.EXTRA_SUBJECT, "OS de Socorro #SOC-${order.rescueNumber} - ${settings.tradeName}")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(share, "Compartilhar / Imprimir OS de Socorro PDF"))
    }.onFailure {
      Toast.makeText(context, "Erro ao gerar PDF de socorro: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
  }

  fun exportBackupJson(context: Context, jsonContent: String) {
    runCatching {
      val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
      val file = File(exportDir, "autogest_backup.json")
      file.writeText(jsonContent)
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val share = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Backup AutoGest")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(share, "Exportar Backup JSON"))
    }.onFailure {
      Toast.makeText(context, "Erro ao exportar backup.", Toast.LENGTH_SHORT).show()
    }
  }

  private fun drawWrappedText(
    canvas: android.graphics.Canvas,
    text: String,
    x: Float,
    startY: Float,
    maxWidth: Float,
    paint: Paint
  ): Float {
    var y = startY
    val words = text.split(" ")
    var line = ""
    words.forEach { word ->
      val test = if (line.isEmpty()) word else "$line $word"
      if (paint.measureText(test) > maxWidth) {
        canvas.drawText(line, x, y, paint)
        y += 14f
        line = word
      } else {
        line = test
      }
    }
    if (line.isNotEmpty()) {
      canvas.drawText(line, x, y, paint)
      y += 14f
    }
    return y
  }
}
