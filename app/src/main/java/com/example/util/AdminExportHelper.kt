package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.graphics.toColorInt
import androidx.core.net.toUri
import com.example.data.local.AuditLogEntity
import com.example.data.local.FinancialTransactionEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.UserEntity
import com.example.data.local.WorkshopEntity
import com.example.data.model.OsStatus
import com.example.data.model.UserRole
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object AdminExportHelper {

  fun buildOnboardingMessage(
    appName: String,
    workshopName: String,
    fullName: String,
    username: String,
    tempPassword: String,
    roleLabel: String,
    mustChangePassword: Boolean
  ): String = buildString {
    appendLine("*$appName — Credenciais de Acesso*")
    appendLine("Unidade: $workshopName")
    appendLine("━━━━━━━━━━━━━━━━━━━━")
    appendLine("Olá, *$fullName*!")
    appendLine("Seu acesso foi liberado com o perfil *$roleLabel*.")
    appendLine()
    appendLine("• *Login:* $username")
    appendLine("• *Senha temporária:* $tempPassword")
    if (mustChangePassword) {
      appendLine()
      appendLine("_Por segurança, será solicitada a troca desta senha no seu primeiro acesso._")
    }
  }.trimEnd()

  fun copyToClipboard(context: Context, label: String, text: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cb?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copiado!", Toast.LENGTH_SHORT).show()
  }

  fun sendCredentialsEmail(context: Context, email: String, subject: String, body: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
      data = "mailto:${Uri.encode(email.trim())}".toUri()
      putExtra(Intent.EXTRA_EMAIL, arrayOf(email.trim()))
      putExtra(Intent.EXTRA_SUBJECT, subject)
      putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching { context.startActivity(intent) }
      .onFailure {
        val share = Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_SUBJECT, subject)
          putExtra(Intent.EXTRA_TEXT, body)
        }
        runCatching { context.startActivity(Intent.createChooser(share, "Enviar credenciais")) }
          .onFailure { Toast.makeText(context, "Nenhum app de e-mail disponível.", Toast.LENGTH_SHORT).show() }
      }
  }

  fun shareTextFile(context: Context, fileName: String, content: String, mimeType: String, chooserTitle: String) {
    runCatching {
      val dir = File(context.cacheDir, "exports").apply { mkdirs() }
      val file = File(dir, fileName)
      file.writeText(content, Charsets.UTF_8)
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, fileName)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(intent, chooserTitle))
    }.onFailure {
      Toast.makeText(context, "Erro ao exportar arquivo: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
  }

  private fun csvCell(raw: String): String {
    val escaped = raw.replace("\"", "\"\"")
    return "\"$escaped\""
  }

  fun buildUsersCsv(users: List<UserEntity>, workshops: List<WorkshopEntity>): String {
    val wsMap = workshops.associateBy { it.id }
    val sb = StringBuilder()
    sb.appendLine("Matricula;Nome;Login;CPF;Cargo;Perfil;Unidade;WhatsApp;Email;LimiteDesconto%;VerFinanceiro;Ativo;TrocaSenhaPendente;UltimoAcesso")
    users.forEach { u ->
      val role = UserRole.fromRaw(u.role)
      val unit = u.workshopId?.let { wsMap[it]?.tradeName ?: "Unidade #$it" } ?: "Global"
      val lastLogin = u.lastLoginAt?.let { Formatters.dateTime(it) } ?: "Nunca"
      sb.appendLine(
        listOf(
          csvCell(u.employeeCode),
          csvCell(u.fullName),
          csvCell(u.username),
          csvCell(u.cpf),
          csvCell(u.jobTitle.ifBlank { role.label }),
          csvCell(role.label),
          csvCell(unit),
          csvCell(Formatters.formatPhone(u.phone)),
          csvCell(u.email),
          csvCell(u.maxDiscountPercent.toInt().toString()),
          csvCell(if (u.canViewFinancials) "Sim" else "Nao"),
          csvCell(if (u.active) "Ativo" else "Bloqueado"),
          csvCell(if (u.mustChangePassword) "Sim" else "Nao"),
          csvCell(lastLogin)
        ).joinToString(";")
      )
    }
    return sb.toString()
  }

  fun buildAuditCsv(logs: List<AuditLogEntity>): String {
    val sb = StringBuilder()
    sb.appendLine("DataHora;Usuario;Perfil;Acao;Modulo;Alvo;Detalhes;Dispositivo")
    logs.forEach { l ->
      sb.appendLine(
        listOf(
          csvCell(Formatters.dateTime(l.timestamp)),
          csvCell(l.actorName),
          csvCell(l.actorRole),
          csvCell(l.action),
          csvCell(l.module),
          csvCell(l.targetLabel),
          csvCell(l.details),
          csvCell(l.deviceInfo)
        ).joinToString(";")
      )
    }
    return sb.toString()
  }

  fun buildOrdersCsv(orders: List<ServiceOrderFull>, workshops: List<WorkshopEntity>): String {
    val wsMap = workshops.associateBy { it.id }
    val sb = StringBuilder()
    sb.appendLine("Unidade;OS;Status;Cliente;Placa;Mecanico;Entrada;TotalBRL;DescontoBRL")
    orders.forEach { f ->
      val st = runCatching { OsStatus.valueOf(f.order.status).shortLabel }.getOrDefault(f.order.status)
      val unit = wsMap[f.order.workshopId]?.tradeName ?: "Unidade #${f.order.workshopId}"
      sb.appendLine(
        listOf(
          csvCell(unit),
          csvCell("#${f.order.orderNumber}"),
          csvCell(st),
          csvCell(f.customer?.name ?: "-"),
          csvCell(f.vehicle?.let { Formatters.formatPlate(it.plate) } ?: "-"),
          csvCell(f.mechanic?.name ?: "-"),
          csvCell(Formatters.dateTime(f.order.entryDate)),
          csvCell(String.format(Locale.US, "%.2f", f.total)),
          csvCell(String.format(Locale.US, "%.2f", f.order.generalDiscount))
        ).joinToString(";")
      )
    }
    return sb.toString()
  }

  fun exportExecutivePdf(
    context: Context,
    appName: String,
    workshops: List<WorkshopEntity>,
    users: List<UserEntity>,
    orders: List<ServiceOrderFull>,
    transactions: List<FinancialTransactionEntity>,
    logs: List<AuditLogEntity>
  ) {
    runCatching {
      val pdf = PdfDocument()
      val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
      var page = pdf.startPage(pageInfo)
      var canvas = page.canvas

      val headerPaint = Paint().apply { color = "#0F172A".toColorInt() }
      val accentPaint = Paint().apply { color = "#EA580C".toColorInt() }
      val whiteTitle = Paint().apply {
        color = Color.WHITE
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val whiteSub = Paint().apply { color = "#CBD5E1".toColorInt(); textSize = 9.5f }
      val bold = Paint().apply {
        color = "#0F172A".toColorInt()
        textSize = 10.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val body = Paint().apply { color = "#1E293B".toColorInt(); textSize = 9.5f }
      val muted = Paint().apply { color = "#64748B".toColorInt(); textSize = 8.5f }
      val line = Paint().apply { color = "#CBD5E1".toColorInt(); strokeWidth = 1f }

      fun drawHeader() {
        canvas.drawRect(0f, 0f, 595f, 82f, headerPaint)
        canvas.drawRect(0f, 82f, 595f, 88f, accentPaint)
        canvas.drawText("$appName — RELATÓRIO GERENCIAL", 36f, 38f, whiteTitle)
        canvas.drawText("Emitido em ${Formatters.dateTime(System.currentTimeMillis())} • ${workshops.size} unidade(s) • ${users.size} usuário(s)", 36f, 58f, whiteSub)
      }

      drawHeader()
      var y = 114f

      val grossRev = transactions.filter { it.type == "RECEITA" && it.status == "PAGO" }.sumOf { it.amount }
      val expenses = transactions.filter { it.type == "DESPESA" && it.status == "PAGO" }.sumOf { it.amount }
      val netRev = grossRev - expenses
      val openOs = orders.count { runCatching { OsStatus.valueOf(it.order.status).isOpen }.getOrDefault(true) }
      val doneOs = orders.count { it.order.status == OsStatus.PRONTO_ENTREGUE.name }

      canvas.drawText("RESUMO EXECUTIVO CONSOLIDADO", 36f, y, bold); y += 16f
      canvas.drawText("Faturamento Bruto (Pago): ${Formatters.brl(grossRev)}", 36f, y, body)
      canvas.drawText("Despesas Pagas: ${Formatters.brl(expenses)}", 310f, y, body); y += 15f
      canvas.drawText("Resultado Líquido: ${Formatters.brl(netRev)}", 36f, y, bold)
      canvas.drawText("OS Abertas: $openOs  |  Finalizadas: $doneOs", 310f, y, body); y += 20f
      canvas.drawLine(36f, y, 559f, y, line); y += 18f

      canvas.drawText("UNIDADES E FILIAIS (${workshops.size})", 36f, y, bold); y += 15f
      workshops.forEach { ws ->
        val tag = if (ws.isHeadquarters) "[MATRIZ]" else "[FILIAL]"
        canvas.drawText("$tag ${ws.tradeName} — ${if (ws.active) "Ativa" else "Suspensa"} (${Formatters.brl(ws.monthlyFee)}/mês)", 40f, y, body)
        y += 14f
      }
      y += 10f
      canvas.drawLine(36f, y, 559f, y, line); y += 18f

      canvas.drawText("USUÁRIOS E PERMISSÕES (${users.size})", 36f, y, bold); y += 15f
      users.take(16).forEach { u ->
        if (y > 760f) {
          pdf.finishPage(page); page = pdf.startPage(pageInfo); canvas = page.canvas; drawHeader(); y = 114f
        }
        val role = UserRole.fromRaw(u.role).shortLabel
        canvas.drawText(
          "• ${u.fullName} (@${u.username}) — $role • Alçada ${u.maxDiscountPercent.toInt()}% • ${if (u.active) "Ativo" else "Bloqueado"}",
          40f, y, muted
        )
        y += 13f
      }
      y += 10f
      canvas.drawLine(36f, y, 559f, y, line); y += 18f

      canvas.drawText("ÚLTIMOS REGISTROS DE AUDITORIA (${minOf(logs.size, 20)})", 36f, y, bold); y += 15f
      logs.take(20).forEach { log ->
        if (y > 780f) {
          pdf.finishPage(page); page = pdf.startPage(pageInfo); canvas = page.canvas; drawHeader(); y = 114f
        }
        canvas.drawText(
          "${Formatters.dateTime(log.timestamp)} | ${log.actorName} | ${log.action} | ${log.targetLabel}".take(96),
          40f, y, muted
        )
        y += 12f
      }

      pdf.finishPage(page)
      val dir = File(context.cacheDir, "exports").apply { mkdirs() }
      val file = File(dir, "Relatorio_Admin_AutoGest.pdf")
      FileOutputStream(file).use { pdf.writeTo(it) }
      pdf.close()

      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val share = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Relatório Gerencial — $appName")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(share, "Compartilhar Relatório PDF"))
    }.onFailure {
      Toast.makeText(context, "Erro ao gerar PDF gerencial: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
  }
}
