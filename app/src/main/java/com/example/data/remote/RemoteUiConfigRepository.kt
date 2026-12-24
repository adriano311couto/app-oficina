package com.example.data.remote

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class RemoteUiSnapshot(
  val config: AppUiConfig,
  val status: RemoteUiSyncStatus,
  val isNewRemoteUpdate: Boolean
)

class RemoteUiConfigRepository(
  context: Context,
  private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
    context.applicationContext.getString(R.string.firestore_database_id)
  )
) {
  private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
    PREFS_NAME,
    Context.MODE_PRIVATE
  )
  private val docRef = db.collection(AppUiConfig.COLLECTION_PATH).document(AppUiConfig.GLOBAL_DOC_ID)

  fun loadCachedConfig(): AppUiConfig {
    if (!prefs.contains(KEY_VERSION)) return AppUiConfig()
    return AppUiConfig(
      configVersion = prefs.getInt(KEY_VERSION, 1).coerceAtLeast(1),
      appName = prefs.getString(KEY_APP_NAME, "AutoGest") ?: "AutoGest",
      tagline = prefs.getString(KEY_TAGLINE, "PLATAFORMA MULTI-OFICINAS") ?: "PLATAFORMA MULTI-OFICINAS",
      primaryColorHex = prefs.getString(KEY_PRIMARY_HEX, "#EA580C") ?: "#EA580C",
      secondaryColorHex = prefs.getString(KEY_SECONDARY_HEX, "#0284C7") ?: "#0284C7",
      defaultThemeMode = prefs.getString(KEY_THEME_MODE, "SYSTEM") ?: "SYSTEM",
      announcementEnabled = prefs.getBoolean(KEY_ANNOUNCEMENT_ENABLED, false),
      announcementTitle = prefs.getString(KEY_ANNOUNCEMENT_TITLE, "").orEmpty(),
      announcementMessage = prefs.getString(KEY_ANNOUNCEMENT_MESSAGE, "").orEmpty(),
      announcementSeverity = prefs.getString(KEY_ANNOUNCEMENT_SEVERITY, "INFO") ?: "INFO",
      maintenanceMode = prefs.getBoolean(KEY_MAINTENANCE_MODE, false),
      maintenanceMessage = prefs.getString(KEY_MAINTENANCE_MESSAGE, "").orEmpty(),
      loginNoticeText = prefs.getString(KEY_LOGIN_NOTICE, "Ambiente seguro com acesso exclusivo para usuários autorizados pelo Administrador.").orEmpty(),
      showWorkshopBadge = prefs.getBoolean(KEY_SHOW_BADGE, true),
      lastChangeSummary = prefs.getString(KEY_SUMMARY, "Configuração sincronizada").orEmpty(),
      updatedByName = prefs.getString(KEY_UPDATED_BY, "Administrador").orEmpty(),
      updatedByUid = prefs.getString(KEY_UPDATED_BY_UID, "").orEmpty()
    )
  }

  private fun saveCachedConfig(config: AppUiConfig, updatedMillis: Long?) {
    prefs.edit {
      putInt(KEY_VERSION, config.configVersion)
      putString(KEY_APP_NAME, config.appName)
      putString(KEY_TAGLINE, config.tagline)
      putString(KEY_PRIMARY_HEX, config.primaryColorHex)
      putString(KEY_SECONDARY_HEX, config.secondaryColorHex)
      putString(KEY_THEME_MODE, config.defaultThemeMode)
      putBoolean(KEY_ANNOUNCEMENT_ENABLED, config.announcementEnabled)
      putString(KEY_ANNOUNCEMENT_TITLE, config.announcementTitle)
      putString(KEY_ANNOUNCEMENT_MESSAGE, config.announcementMessage)
      putString(KEY_ANNOUNCEMENT_SEVERITY, config.announcementSeverity)
      putBoolean(KEY_MAINTENANCE_MODE, config.maintenanceMode)
      putString(KEY_MAINTENANCE_MESSAGE, config.maintenanceMessage)
      putString(KEY_LOGIN_NOTICE, config.loginNoticeText)
      putBoolean(KEY_SHOW_BADGE, config.showWorkshopBadge)
      putString(KEY_SUMMARY, config.lastChangeSummary)
      putString(KEY_UPDATED_BY, config.updatedByName)
      putString(KEY_UPDATED_BY_UID, config.updatedByUid)
      if (updatedMillis != null) putLong(KEY_UPDATED_AT_MILLIS, updatedMillis)
    }
  }

  fun getCachedUpdatedAtMillis(): Long? =
    if (prefs.contains(KEY_UPDATED_AT_MILLIS)) prefs.getLong(KEY_UPDATED_AT_MILLIS, 0L).takeIf { it > 0L } else null

  fun observeGlobalConfig(): Flow<RemoteUiSnapshot> {
    var lastKnownVersion = if (prefs.contains(KEY_VERSION)) prefs.getInt(KEY_VERSION, 0) else 0
    return docRef.snapshots()
      .map { snapshot ->
        if (!snapshot.exists()) {
          val cached = loadCachedConfig()
          RemoteUiSnapshot(
            config = cached,
            status = RemoteUiSyncStatus.Synced(
              version = cached.configVersion,
              fromCloud = false,
              lastUpdatedMillis = getCachedUpdatedAtMillis()
            ),
            isNewRemoteUpdate = false
          )
        } else {
          val remote = AppUiConfig.fromSnapshot(snapshot)
          val millis = remote.updatedAt?.toDate()?.time
          val isNew = lastKnownVersion in 1 until remote.configVersion
          lastKnownVersion = remote.configVersion
          saveCachedConfig(remote, millis)
          RemoteUiSnapshot(
            config = remote,
            status = RemoteUiSyncStatus.Synced(
              version = remote.configVersion,
              fromCloud = true,
              lastUpdatedMillis = millis
            ),
            isNewRemoteUpdate = isNew
          )
        }
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception) ?: error
        handleFirestoreError(exceptionToLog, OperationType.GET, AppUiConfig.FULL_DOC_PATH)
        val cached = loadCachedConfig()
        emit(
          RemoteUiSnapshot(
            config = cached,
            status = RemoteUiSyncStatus.Error(
              "Sem conexão com a nuvem no momento. Usando configuração local v${cached.configVersion}."
            ),
            isNewRemoteUpdate = false
          )
        )
      }
  }

  private fun requireUserId(): String =
    Firebase.auth.currentUser?.uid
      ?: throw IllegalStateException("Conecte a conta Google do Administrador antes de publicar atualizações.")

  suspend fun publishGlobalConfig(
    draft: AppUiConfig,
    adminDisplayName: String
  ): Result<AppUiConfig> {
    return try {
      val uid = requireUserId()
      val clean = draft.copy(
        updatedByName = adminDisplayName.ifBlank { Firebase.auth.currentUser?.displayName ?: "Administrador" }
      ).normalized()

      require(clean.appName.isNotBlank()) { "Informe o nome do aplicativo." }
      require(clean.appName.length <= 40) { "O nome do aplicativo deve ter no máximo 40 caracteres." }

      val publishedVersion = db.runTransaction { tx ->
        val existing = tx.get(docRef)
        if (!existing.exists()) {
          val nextVersion = 1
          tx.set(docRef, clean.toCreateMap(adminUid = uid, version = nextVersion))
          nextVersion
        } else {
          val currentVersion = (existing.get("configVersion") as? Number)?.toInt() ?: 0
          val nextVersion = (currentVersion + 1).coerceAtLeast(1)
          tx.update(docRef, clean.toUpdateMap(adminUid = uid, version = nextVersion))
          nextVersion
        }
      }.await()

      val published = clean.copy(
        configVersion = publishedVersion,
        updatedByUid = uid
      )
      saveCachedConfig(published, System.currentTimeMillis())
      Result.success(published)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, AppUiConfig.FULL_DOC_PATH)
      val msg = when {
        e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
          "Acesso negado: conecte a conta Google autorizada do Administrador (${AppUiConfig.ADMIN_BOOTSTRAP_EMAIL}) para publicar."
        e is IllegalStateException || e is IllegalArgumentException ->
          e.message ?: "Dados inválidos para publicação."
        else ->
          e.localizedMessage ?: "Falha ao publicar atualização na nuvem."
      }
      Result.failure(Exception(msg, e))
    }
  }

  companion object {
    private const val PREFS_NAME = "autogest_remote_ui_cache"
    private const val KEY_VERSION = "config_version"
    private const val KEY_APP_NAME = "app_name"
    private const val KEY_TAGLINE = "tagline"
    private const val KEY_PRIMARY_HEX = "primary_hex"
    private const val KEY_SECONDARY_HEX = "secondary_hex"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_ANNOUNCEMENT_ENABLED = "announcement_enabled"
    private const val KEY_ANNOUNCEMENT_TITLE = "announcement_title"
    private const val KEY_ANNOUNCEMENT_MESSAGE = "announcement_message"
    private const val KEY_ANNOUNCEMENT_SEVERITY = "announcement_severity"
    private const val KEY_MAINTENANCE_MODE = "maintenance_mode"
    private const val KEY_MAINTENANCE_MESSAGE = "maintenance_message"
    private const val KEY_LOGIN_NOTICE = "login_notice"
    private const val KEY_SHOW_BADGE = "show_badge"
    private const val KEY_SUMMARY = "last_summary"
    private const val KEY_UPDATED_BY = "updated_by_name"
    private const val KEY_UPDATED_BY_UID = "updated_by_uid"
    private const val KEY_UPDATED_AT_MILLIS = "updated_at_millis"
  }
}
