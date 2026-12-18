package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
  private val ptBr = Locale("pt", "BR")
  private val currencyFormat = NumberFormat.getCurrencyInstance(ptBr)
  private val numberFormat = NumberFormat.getIntegerInstance(ptBr)
  private val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", ptBr)
  private val dateFormat = SimpleDateFormat("dd/MM/yyyy", ptBr)
  private val shortDateFormat = SimpleDateFormat("dd/MM", ptBr)
  private val timeFormat = SimpleDateFormat("HH:mm", ptBr)

  fun brl(value: Double): String = currencyFormat.format(value)

  fun km(value: Int): String = "${numberFormat.format(value)} km"

  fun qty(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(ptBr, "%.2f", value)

  fun dateTime(millis: Long): String = dateTimeFormat.format(Date(millis))
  fun date(millis: Long): String = dateFormat.format(Date(millis))
  fun shortDate(millis: Long): String = shortDateFormat.format(Date(millis))
  fun time(millis: Long): String = timeFormat.format(Date(millis))

  fun formatPlate(raw: String): String {
    val clean = raw.uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9]"), "").take(7)
    return if (clean.length == 7 && clean[4].isDigit()) {
      "${clean.substring(0, 3)}-${clean.substring(3)}"
    } else clean
  }

  fun isMercosulPlate(raw: String): Boolean {
    val clean = raw.uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9]"), "")
    return clean.length == 7 && clean[4].isLetter()
  }

  fun formatPhone(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when {
      digits.length == 11 -> "(${digits.substring(0, 2)}) ${digits.substring(2, 7)}-${digits.substring(7)}"
      digits.length == 10 -> "(${digits.substring(0, 2)}) ${digits.substring(2, 6)}-${digits.substring(6)}"
      else -> raw
    }
  }

  fun whatsappDigits(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return if (digits.startsWith("55") && digits.length >= 12) digits else "55$digits"
  }

  fun formatDocument(raw: String): String {
    val d = raw.filter { it.isDigit() }
    return when {
      d.length == 11 -> "${d.substring(0, 3)}.${d.substring(3, 6)}.${d.substring(6, 9)}-${d.substring(9)}"
      d.length == 14 -> "${d.substring(0, 2)}.${d.substring(2, 5)}.${d.substring(5, 8)}/${d.substring(8, 12)}-${d.substring(12)}"
      else -> raw
    }
  }

  fun parseDouble(raw: String): Double {
    val normalized = raw.trim().replace("R$", "").replace(" ", "").replace(",", ".")
    return normalized.toDoubleOrNull() ?: 0.0
  }
}
