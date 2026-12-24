package com.example.data.remote

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt
import com.example.data.model.ThemeMode
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AnnouncementSeverity(val label: String) {
  INFO("Informativo"),
  WARNING("Aviso"),
  CRITICAL("Urgente");

  companion object {
    fun fromRaw(raw: String?): AnnouncementSeverity =
      entries.firstOrNull { it.name == raw } ?: INFO
  }
}

data class BrandColorPreset(
  val label: String,
  val primaryHex: String,
  val secondaryHex: String
)

object BrandColorPresets {
  val all = listOf(
    BrandColorPreset("Laranja Racing", "#EA580C", "#0284C7"),
    BrandColorPreset("Azul Aço", "#0284C7", "#EA580C"),
    BrandColorPreset("Verde Oficina", "#059669", "#0284C7"),
    BrandColorPreset("Violeta Pro", "#7C3AED", "#0284C7"),
    BrandColorPreset("Vermelho Rubi", "#DC2626", "#334155"),
    BrandColorPreset("Grafite", "#334155", "#EA580C")
  )
}

@Keep
@IgnoreExtraProperties
data class AppUiConfig(
  val configVersion: Int = 1,
  val appName: String = "AutoGest",
  val tagline: String = "PLATAFORMA MULTI-OFICINAS",
  val primaryColorHex: String = "#EA580C",
  val secondaryColorHex: String = "#0284C7",
  val defaultThemeMode: String = ThemeMode.SYSTEM.name,
  val announcementEnabled: Boolean = false,
  val announcementTitle: String = "",
  val announcementMessage: String = "",
  val announcementSeverity: String = AnnouncementSeverity.INFO.name,
  val maintenanceMode: Boolean = false,
  val maintenanceMessage: String = "Estamos realizando uma atualização programada. Voltamos em instantes.",
  val loginNoticeText: String = "Ambiente seguro com acesso exclusivo para usuários autorizados pelo Administrador.",
  val showWorkshopBadge: Boolean = true,
  val lastChangeSummary: String = "Configuração padrão inicial",
  val updatedByName: String = "Administrador",
  val updatedByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  val parsedThemeMode: ThemeMode
    get() = ThemeMode.entries.firstOrNull { it.name == defaultThemeMode } ?: ThemeMode.SYSTEM

  val parsedSeverity: AnnouncementSeverity
    get() = AnnouncementSeverity.fromRaw(announcementSeverity)

  val primaryColor: Color
    get() = parseHexColor(primaryColorHex, Color(0xFFEA580C))

  val secondaryColor: Color
    get() = parseHexColor(secondaryColorHex, Color(0xFF0284C7))

  fun normalized(): AppUiConfig = copy(
    appName = appName.trim().ifBlank { "AutoGest" }.take(40),
    tagline = tagline.trim().take(80),
    primaryColorHex = normalizeHex(primaryColorHex, "#EA580C"),
    secondaryColorHex = normalizeHex(secondaryColorHex, "#0284C7"),
    defaultThemeMode = ThemeMode.entries.firstOrNull { it.name == defaultThemeMode }?.name ?: ThemeMode.SYSTEM.name,
    announcementTitle = announcementTitle.trim().take(80),
    announcementMessage = announcementMessage.trim().take(300),
    announcementSeverity = AnnouncementSeverity.fromRaw(announcementSeverity).name,
    maintenanceMessage = maintenanceMessage.trim().take(300),
    loginNoticeText = loginNoticeText.trim().take(200),
    lastChangeSummary = lastChangeSummary.trim().ifBlank { "Atualização de interface" }.take(200),
    updatedByName = updatedByName.trim().ifBlank { "Administrador" }.take(80)
  )

  fun toCreateMap(adminUid: String, version: Int): Map<String, Any> {
    val clean = normalized()
    return mapOf(
      "configVersion" to version,
      "appName" to clean.appName,
      "tagline" to clean.tagline,
      "primaryColorHex" to clean.primaryColorHex,
      "secondaryColorHex" to clean.secondaryColorHex,
      "defaultThemeMode" to clean.defaultThemeMode,
      "announcementEnabled" to clean.announcementEnabled,
      "announcementTitle" to clean.announcementTitle,
      "announcementMessage" to clean.announcementMessage,
      "announcementSeverity" to clean.announcementSeverity,
      "maintenanceMode" to clean.maintenanceMode,
      "maintenanceMessage" to clean.maintenanceMessage,
      "loginNoticeText" to clean.loginNoticeText,
      "showWorkshopBadge" to clean.showWorkshopBadge,
      "lastChangeSummary" to clean.lastChangeSummary,
      "updatedByName" to clean.updatedByName,
      "updatedByUid" to adminUid,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun toUpdateMap(adminUid: String, version: Int): Map<String, Any> {
    val clean = normalized()
    return mapOf(
      "configVersion" to version,
      "appName" to clean.appName,
      "tagline" to clean.tagline,
      "primaryColorHex" to clean.primaryColorHex,
      "secondaryColorHex" to clean.secondaryColorHex,
      "defaultThemeMode" to clean.defaultThemeMode,
      "announcementEnabled" to clean.announcementEnabled,
      "announcementTitle" to clean.announcementTitle,
      "announcementMessage" to clean.announcementMessage,
      "announcementSeverity" to clean.announcementSeverity,
      "maintenanceMode" to clean.maintenanceMode,
      "maintenanceMessage" to clean.maintenanceMessage,
      "loginNoticeText" to clean.loginNoticeText,
      "showWorkshopBadge" to clean.showWorkshopBadge,
      "lastChangeSummary" to clean.lastChangeSummary,
      "updatedByName" to clean.updatedByName,
      "updatedByUid" to adminUid,
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  companion object {
    const val COLLECTION_PATH = "app_config"
    const val GLOBAL_DOC_ID = "global"
    const val FULL_DOC_PATH = "$COLLECTION_PATH/$GLOBAL_DOC_ID"
    const val ADMIN_BOOTSTRAP_EMAIL = "adriano311amanda@gmail.com"

    fun normalizeHex(raw: String, fallback: String): String {
      val trimmed = raw.trim().uppercase()
      val withHash = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
      return if (Regex("^#[0-9A-F]{6}$").matches(withHash)) withHash else fallback
    }

    fun parseHexColor(hex: String, fallback: Color): Color {
      val clean = normalizeHex(hex, "").removePrefix("#")
      if (clean.length != 6) return fallback
      return runCatching {
        Color("#$clean".toColorInt())
      }.getOrDefault(fallback)
    }

    fun fromSnapshot(snapshot: DocumentSnapshot): AppUiConfig {
      val data = snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return AppUiConfig()
      return AppUiConfig(
        configVersion = (data["configVersion"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1,
        appName = (data["appName"] as? String)?.ifBlank { "AutoGest" } ?: "AutoGest",
        tagline = (data["tagline"] as? String) ?: "PLATAFORMA MULTI-OFICINAS",
        primaryColorHex = normalizeHex((data["primaryColorHex"] as? String).orEmpty(), "#EA580C"),
        secondaryColorHex = normalizeHex((data["secondaryColorHex"] as? String).orEmpty(), "#0284C7"),
        defaultThemeMode = (data["defaultThemeMode"] as? String) ?: ThemeMode.SYSTEM.name,
        announcementEnabled = (data["announcementEnabled"] as? Boolean) ?: false,
        announcementTitle = (data["announcementTitle"] as? String).orEmpty(),
        announcementMessage = (data["announcementMessage"] as? String).orEmpty(),
        announcementSeverity = (data["announcementSeverity"] as? String) ?: AnnouncementSeverity.INFO.name,
        maintenanceMode = (data["maintenanceMode"] as? Boolean) ?: false,
        maintenanceMessage = (data["maintenanceMessage"] as? String)
          ?: "Estamos realizando uma atualização programada. Voltamos em instantes.",
        loginNoticeText = (data["loginNoticeText"] as? String)
          ?: "Ambiente seguro com acesso exclusivo para usuários autorizados pelo Administrador.",
        showWorkshopBadge = (data["showWorkshopBadge"] as? Boolean) ?: true,
        lastChangeSummary = (data["lastChangeSummary"] as? String) ?: "Configuração atualizada",
        updatedByName = (data["updatedByName"] as? String) ?: "Administrador",
        updatedByUid = (data["updatedByUid"] as? String).orEmpty(),
        createdAt = data["createdAt"] as? Timestamp,
        updatedAt = data["updatedAt"] as? Timestamp
      )
    }
  }
}

sealed class RemoteUiSyncStatus {
  data object Connecting : RemoteUiSyncStatus()
  data class Synced(val version: Int, val fromCloud: Boolean, val lastUpdatedMillis: Long?) : RemoteUiSyncStatus()
  data class Error(val message: String) : RemoteUiSyncStatus()
}
