package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AddonManifest
import com.example.data.model.CatalogDescriptor
import com.example.data.model.ContinueWatchingEntry
import com.example.data.model.DEFAULT_CORS_PROXY_PREFIX
import com.example.data.model.DeviceInterfaceMode
import com.example.data.model.ExtraDescriptor
import com.example.data.model.FavoriteItem
import com.example.data.model.InstalledAddon
import com.example.data.model.MAX_CONTINUE_WATCHING
import com.example.data.model.MAX_FAVORITES
import com.example.data.model.MAX_PROFILES
import com.example.data.model.PlayerAdvancedSettings
import com.example.data.model.ResourceDescriptor
import com.example.data.model.SubtitleBgPref
import com.example.data.model.SubtitleColorPref
import com.example.data.model.SubtitleSizePref
import com.example.data.model.ThemePreferences
import com.example.data.model.TvUiZoomLevel
import com.example.data.model.VideoQualityPref
import com.example.data.model.ViewingProfile
import com.example.ui.i18n.AppLanguage
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class CloudAppData(
    val language: AppLanguage,
    val useCorsProxy: Boolean,
    val corsProxyPrefix: String,
    val activeProfileId: String,
    val addons: List<InstalledAddon>,
    val profiles: List<ViewingProfile> = emptyList(),
    val favorites: List<FavoriteItem> = emptyList(),
    val continueWatching: List<ContinueWatchingEntry> = emptyList(),
    val themeColors: ThemePreferences? = null,
    val settings: PlayerAdvancedSettings? = null,
    val tvSyncTokens: List<String> = emptyList(),
    val syncId: String? = null,
    val clientUpdatedAtMs: Long = 0L,
    val clientOriginId: String? = null,
)

data class CloudSnapshot(
    val appData: CloudAppData?,
    val profiles: List<ViewingProfile>,
)

class CloudSyncRepository(context: Context) {

    private val databaseId: String = context.getString(R.string.firestore_database_id)
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)

    /** Unique per-instance origin tag so snapshot listeners ignore their own echoes. */
    val clientOriginId: String = "dev_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private val appDataDocId = "state"
    private val knownExistingAppDataUsers = mutableSetOf<String>()
    private val knownExistingProfileKeys = mutableSetOf<String>()
    private val knownExistingBridges = mutableSetOf<String>()
    private val knownExistingVaults = mutableSetOf<String>()

    private fun appDataDoc(uid: String) =
        firestore.collection("users").document(uid)
            .collection("appData").document(appDataDocId)

    private fun profilesCol(uid: String) =
        firestore.collection("users").document(uid)
            .collection("profiles")

    private fun profileDoc(uid: String, profileId: String) =
        profilesCol(uid).document(profileId)

    private fun bridgeDoc(syncToken: String) =
        firestore.collection("tv_bridges").document(syncToken)

    private fun vaultDoc(syncId: String) =
        firestore.collection("sync_vault").document(syncId)

    suspend fun loadCloudSnapshot(uid: String): Result<CloudSnapshot> {
        val appDataPath = "users/$uid/appData/$appDataDocId"
        val profilesPath = "users/$uid/profiles"
        return try {
            val appDataSnap = appDataDoc(uid).get().await()
            val appData = if (appDataSnap.exists()) {
                knownExistingAppDataUsers.add(uid)
                decodeAppData(appDataSnap)
            } else {
                knownExistingAppDataUsers.remove(uid)
                null
            }

            val profileSnaps = profilesCol(uid).get().await()
            val colProfiles = profileSnaps.documents.mapNotNull { doc ->
                knownExistingProfileKeys.add("$uid/${doc.id}")
                decodeProfile(doc)
            }.take(MAX_PROFILES)

            // Prefer full profiles inside appData when present; fall back to profiles subcollection.
            val mergedProfiles = if (colProfiles.isNotEmpty()) {
                colProfiles
            } else {
                appData?.profiles.orEmpty()
            }

            Result.success(CloudSnapshot(appData = appData, profiles = mergedProfiles))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val json = handleFirestoreError(e, OperationType.GET, "$appDataPath | $profilesPath")
            Result.failure(Exception("Erro ao sincronizar nuvem.", Exception(json, e)))
        }
    }

    suspend fun loadBridgeSnapshot(syncToken: String): Result<CloudAppData?> {
        val clean = syncToken.trim()
        if (clean.length < 32) return Result.failure(IllegalArgumentException("Token de sincronização inválido."))
        val path = "tv_bridges/$clean"
        return try {
            val snap = bridgeDoc(clean).get().await()
            if (!snap.exists()) {
                knownExistingBridges.remove(clean)
                Result.success(null)
            } else {
                knownExistingBridges.add(clean)
                Result.success(decodeAppData(snap))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val json = handleFirestoreError(e, OperationType.GET, path)
            Result.failure(Exception("Erro ao baixar dados sincronizados da TV.", Exception(json, e)))
        }
    }

    fun observeAppData(uid: String): Flow<CloudAppData> = callbackFlow {
        val path = "users/$uid/appData/$appDataDocId"
        val listener = appDataDoc(uid).addSnapshotListener { snap, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, path)
                return@addSnapshotListener
            }
            if (snap != null && snap.exists()) {
                knownExistingAppDataUsers.add(uid)
                val decoded = decodeAppData(snap)
                trySend(decoded)
            }
        }
        awaitClose { listener.remove() }
    }

    fun observeBridgeBundle(syncToken: String): Flow<CloudAppData> = callbackFlow {
        val clean = syncToken.trim()
        if (clean.length < 32) {
            close()
            return@callbackFlow
        }
        val path = "tv_bridges/$clean"
        val listener = bridgeDoc(clean).addSnapshotListener { snap, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, path)
                return@addSnapshotListener
            }
            if (snap != null && snap.exists()) {
                knownExistingBridges.add(clean)
                val decoded = decodeAppData(snap)
                trySend(decoded)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun loadSyncVaultSnapshot(syncId: String): Result<CloudAppData?> {
        val clean = syncId.trim()
        if (clean.length < 32) return Result.failure(IllegalArgumentException("Sync ID inválido."))
        val path = "sync_vault/$clean"
        return try {
            val snap = vaultDoc(clean).get().await()
            if (!snap.exists()) {
                knownExistingVaults.remove(clean)
                Result.success(null)
            } else {
                knownExistingVaults.add(clean)
                Result.success(decodeAppData(snap))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val json = handleFirestoreError(e, OperationType.GET, path)
            Result.failure(Exception("Erro ao baixar dados da nuvem.", Exception(json, e)))
        }
    }

    fun observeSyncVault(syncId: String): Flow<CloudAppData> = callbackFlow {
        val clean = syncId.trim()
        if (clean.length < 32) {
            close()
            return@callbackFlow
        }
        val path = "sync_vault/$clean"
        val listener = vaultDoc(clean).addSnapshotListener { snap, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, path)
                return@addSnapshotListener
            }
            if (snap != null && snap.exists()) {
                knownExistingVaults.add(clean)
                trySend(decodeAppData(snap))
            }
        }
        awaitClose { listener.remove() }
    }

    fun buildPairingPayloadMap(
        addons: List<InstalledAddon>,
        language: AppLanguage,
        useCorsProxy: Boolean,
        corsProxyPrefix: String,
        activeProfileId: String,
        profiles: List<ViewingProfile>,
        themePreferences: ThemePreferences,
        advancedSettings: PlayerAdvancedSettings,
        clientUpdatedAtMs: Long = System.currentTimeMillis(),
    ): Map<String, Any> {
        val safeProxy = corsProxyPrefix.trim().ifEmpty { DEFAULT_CORS_PROXY_PREFIX }.take(300)
        val safeLang = encodeLanguage(language)
        val safeActiveProfileId = activeProfileId.trim().take(64)
        val activeProfile = profiles.firstOrNull { it.id == safeActiveProfileId } ?: profiles.firstOrNull()
        return hashMapOf(
            "languageCode" to safeLang,
            "useCorsProxy" to useCorsProxy,
            "corsProxyPrefix" to safeProxy,
            "activeProfileId" to safeActiveProfileId,
            "addons" to addons.take(40).map { encodeAddon(it) },
            "profiles" to profiles.take(MAX_PROFILES).map { encodeEmbeddedProfile(it) },
            "favorites" to activeProfile?.favorites.orEmpty().take(MAX_FAVORITES).map { encodeFavorite(it) },
            "continueWatching" to activeProfile?.continueWatching.orEmpty().take(MAX_CONTINUE_WATCHING).map { encodeContinue(it) },
            "themeColors" to encodeThemeColors(themePreferences),
            "settings" to encodeSettings(advancedSettings),
            "clientUpdatedAtMs" to clientUpdatedAtMs,
            "clientOriginId" to clientOriginId,
        )
    }

    suspend fun saveAppData(
        uid: String,
        addons: List<InstalledAddon>,
        language: AppLanguage,
        useCorsProxy: Boolean,
        corsProxyPrefix: String,
        activeProfileId: String,
        profiles: List<ViewingProfile> = emptyList(),
        themePreferences: ThemePreferences? = null,
        advancedSettings: PlayerAdvancedSettings? = null,
        tvSyncTokens: List<String>? = null,
        syncId: String? = null,
        clientUpdatedAtMs: Long = System.currentTimeMillis(),
    ): Result<Unit> {
        val path = "users/$uid/appData/$appDataDocId"
        val docRef = appDataDoc(uid)
        val safeProxy = corsProxyPrefix.trim().ifEmpty { DEFAULT_CORS_PROXY_PREFIX }.take(300)
        val safeLang = encodeLanguage(language)
        val safeActiveProfileId = activeProfileId.trim().take(64)
        val activeProfile = profiles.firstOrNull { it.id == safeActiveProfileId } ?: profiles.firstOrNull()
        val effectiveTheme = themePreferences ?: activeProfile?.themePreferences ?: ThemePreferences()

        val encodedAddons = addons.take(40).map { encodeAddon(it) }
        val encodedProfiles = profiles.take(MAX_PROFILES).map { encodeEmbeddedProfile(it) }
        val encodedFavs = activeProfile?.favorites.orEmpty().take(MAX_FAVORITES).map { encodeFavorite(it) }
        val encodedCw = activeProfile?.continueWatching.orEmpty().take(MAX_CONTINUE_WATCHING).map { encodeContinue(it) }
        val encodedTheme = encodeThemeColors(effectiveTheme)
        val encodedSettings = advancedSettings?.let { encodeSettings(it) }

        return try {
            val exists = if (uid in knownExistingAppDataUsers) {
                true
            } else {
                docRef.get().await().exists().also {
                    if (it) knownExistingAppDataUsers.add(uid)
                }
            }

            if (exists) {
                val updates = hashMapOf<String, Any>(
                    "languageCode" to safeLang,
                    "useCorsProxy" to useCorsProxy,
                    "corsProxyPrefix" to safeProxy,
                    "activeProfileId" to safeActiveProfileId,
                    "addons" to encodedAddons,
                    "profiles" to encodedProfiles,
                    "favorites" to encodedFavs,
                    "continueWatching" to encodedCw,
                    "themeColors" to encodedTheme,
                    "clientUpdatedAtMs" to clientUpdatedAtMs,
                    "clientOriginId" to clientOriginId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (encodedSettings != null) updates["settings"] = encodedSettings
                if (tvSyncTokens != null) updates["tvSyncTokens"] = tvSyncTokens.distinct().take(8)
                syncId?.trim()?.takeIf { it.length >= 32 }?.let { updates["syncId"] = it.take(64) }
                docRef.update(updates).await()
            } else {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "languageCode" to safeLang,
                    "useCorsProxy" to useCorsProxy,
                    "corsProxyPrefix" to safeProxy,
                    "activeProfileId" to safeActiveProfileId,
                    "addons" to encodedAddons,
                    "profiles" to encodedProfiles,
                    "favorites" to encodedFavs,
                    "continueWatching" to encodedCw,
                    "themeColors" to encodedTheme,
                    "clientUpdatedAtMs" to clientUpdatedAtMs,
                    "clientOriginId" to clientOriginId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (encodedSettings != null) payload["settings"] = encodedSettings
                if (tvSyncTokens != null) payload["tvSyncTokens"] = tvSyncTokens.distinct().take(8)
                syncId?.trim()?.takeIf { it.length >= 32 }?.let { payload["syncId"] = it.take(64) }
                docRef.set(payload).await()
                knownExistingAppDataUsers.add(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val json = handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(Exception("Não foi possível salvar configurações na nuvem.", Exception(json, e)))
        }
    }

    suspend fun saveBridgeBundle(
        syncToken: String,
        uid: String,
        addons: List<InstalledAddon>,
        language: AppLanguage,
        useCorsProxy: Boolean,
        corsProxyPrefix: String,
        activeProfileId: String,
        profiles: List<ViewingProfile>,
        themePreferences: ThemePreferences,
        advancedSettings: PlayerAdvancedSettings,
        clientUpdatedAtMs: Long = System.currentTimeMillis(),
        allowCreate: Boolean = false,
    ): Result<Unit> {
        val clean = syncToken.trim()
        if (clean.length < 32) return Result.failure(IllegalArgumentException("Token inválido."))
        val path = "tv_bridges/$clean"
        val docRef = bridgeDoc(clean)
        val safeProxy = corsProxyPrefix.trim().ifEmpty { DEFAULT_CORS_PROXY_PREFIX }.take(300)
        val safeLang = encodeLanguage(language)
        val safeActiveProfileId = activeProfileId.trim().take(64)
        val activeProfile = profiles.firstOrNull { it.id == safeActiveProfileId } ?: profiles.firstOrNull()

        val encodedAddons = addons.take(40).map { encodeAddon(it) }
        val encodedProfiles = profiles.take(MAX_PROFILES).map { encodeEmbeddedProfile(it) }
        val encodedFavs = activeProfile?.favorites.orEmpty().take(MAX_FAVORITES).map { encodeFavorite(it) }
        val encodedCw = activeProfile?.continueWatching.orEmpty().take(MAX_CONTINUE_WATCHING).map { encodeContinue(it) }
        val encodedTheme = encodeThemeColors(themePreferences)
        val encodedSettings = encodeSettings(advancedSettings)

        return try {
            val exists = if (clean in knownExistingBridges) {
                true
            } else {
                docRef.get().await().exists().also {
                    if (it) knownExistingBridges.add(clean)
                }
            }

            if (exists) {
                val updates = hashMapOf<String, Any>(
                    "active" to true,
                    "languageCode" to safeLang,
                    "useCorsProxy" to useCorsProxy,
                    "corsProxyPrefix" to safeProxy,
                    "activeProfileId" to safeActiveProfileId,
                    "addons" to encodedAddons,
                    "profiles" to encodedProfiles,
                    "favorites" to encodedFavs,
                    "continueWatching" to encodedCw,
                    "themeColors" to encodedTheme,
                    "settings" to encodedSettings,
                    "clientUpdatedAtMs" to clientUpdatedAtMs,
                    "clientOriginId" to clientOriginId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
            } else if (allowCreate) {
                val payload = hashMapOf<String, Any>(
                    "uid" to uid,
                    "active" to true,
                    "languageCode" to safeLang,
                    "useCorsProxy" to useCorsProxy,
                    "corsProxyPrefix" to safeProxy,
                    "activeProfileId" to safeActiveProfileId,
                    "addons" to encodedAddons,
                    "profiles" to encodedProfiles,
                    "favorites" to encodedFavs,
                    "continueWatching" to encodedCw,
                    "themeColors" to encodedTheme,
                    "settings" to encodedSettings,
                    "clientUpdatedAtMs" to clientUpdatedAtMs,
                    "clientOriginId" to clientOriginId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                knownExistingBridges.add(clean)
            } else {
                return Result.failure(IllegalStateException("Ponte de sincronização da TV ainda não foi iniciada pelo celular."))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val json = handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(Exception("Não foi possível atualizar a ponte de sincronização.", Exception(json, e)))
        }
    }

    suspend fun saveSyncVaultBundle(
        syncId: String,
        ownerUid: String,
        addons: List<InstalledAddon>,
        language: AppLanguage,
        useCorsProxy: Boolean,
        corsProxyPrefix: String,
        activeProfileId: String,
        profiles: List<ViewingProfile>,
        themePreferences: ThemePreferences,
        advancedSettings: PlayerAdvancedSettings,
        clientUpdatedAtMs: Long = System.currentTimeMillis(),
        allowCreate: Boolean = false,
    ): Result<Unit> {
        val clean = syncId.trim()
        if (clean.length < 32) return Result.failure(IllegalArgumentException("Sync ID inválido."))
        val path = "sync_vault/$clean"
        val docRef = vaultDoc(clean)
        val safeProxy = corsProxyPrefix.trim().ifEmpty { DEFAULT_CORS_PROXY_PREFIX }.take(300)
        val safeLang = encodeLanguage(language)
        val safeActiveProfileId = activeProfileId.trim().take(64)
        val activeProfile = profiles.firstOrNull { it.id == safeActiveProfileId } ?: profiles.firstOrNull()

        val encodedAddons = addons.take(40).map { encodeAddon(it) }
        val encodedProfiles = profiles.take(MAX_PROFILES).map { encodeEmbeddedProfile(it) }
        val encodedFavs = activeProfile?.favorites.orEmpty().take(MAX_FAVORITES).map { encodeFavorite(it) }
        val encodedCw = activeProfile?.continueWatching.orEmpty().take(MAX_CONTINUE_WATCHING).map { encodeContinue(it) }
        val encodedTheme = encodeThemeColors(themePreferences)
        val encodedSettings = encodeSettings(advancedSettings)

        return try {
            val exists = if (clean in knownExistingVaults) {
                true
            } else {
                docRef.get().await().exists().also {
                    if (it) knownExistingVaults.add(clean)
                }
            }

            if (exists) {
                val updates = hashMapOf<String, Any>(
                    "active" to true,
                    "languageCode" to safeLang,
                    "useCorsProxy" to useCorsProxy,
                    "corsProxyPrefix" to safeProxy,
                    "activeProfileId" to safeActiveProfileId,
                    "addons" to encodedAddons,
                    "profiles" to encodedProfiles,
                    "favorites" to encodedFavs,
                    "continueWatching" to encodedCw,
                    "themeColors" to encodedTheme,
                    "settings" to encodedSettings,
                    "clientUpdatedAtMs" to clientUpdatedAtMs,
                    "clientOriginId" to clientOriginId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
            } else if (allowCreate) {
                val payload = hashMapOf<String, Any>(
                    "ownerUid" to ownerUid,
                    "active" to true,
                    "languageCode" to safeLang,
                    "useCorsProxy" to useCorsProxy,
                    "corsProxyPrefix" to safeProxy,
                    "activeProfileId" to safeActiveProfileId,
                    "addons" to encodedAddons,
                    "profiles" to encodedProfiles,
                    "favorites" to encodedFavs,
                    "continueWatching" to encodedCw,
                    "themeColors" to encodedTheme,
                    "settings" to encodedSettings,
                    "clientUpdatedAtMs" to clientUpdatedAtMs,
                    "clientOriginId" to clientOriginId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                knownExistingVaults.add(clean)
            } else {
                return Result.failure(IllegalStateException("Sincronização compartilhada ainda não iniciada."))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val json = handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(Exception("Não foi possível atualizar a sincronização na nuvem.", Exception(json, e)))
        }
    }

    suspend fun saveProfile(uid: String, profile: ViewingProfile): Result<Unit> {
        val safeId = sanitizeId(profile.id)
        val path = "users/$uid/profiles/$safeId"
        val docRef = profileDoc(uid, safeId)
        val key = "$uid/$safeId"
        val safeName = profile.name.trim().ifEmpty { "Perfil" }.take(30)
        val safeAvatar = profile.avatarId.trim().ifEmpty { "movie" }.take(30)
        val encodedFavorites = profile.favorites.take(MAX_FAVORITES).map { encodeFavorite(it) }
        val encodedContinue = profile.continueWatching.take(MAX_CONTINUE_WATCHING).map { encodeContinue(it) }

        return try {
            val exists = if (key in knownExistingProfileKeys) {
                true
            } else {
                docRef.get().await().exists().also {
                    if (it) knownExistingProfileKeys.add(key)
                }
            }

            if (exists) {
                val updates = hashMapOf<String, Any>(
                    "name" to safeName,
                    "avatarId" to safeAvatar,
                    "darkMode" to profile.themePreferences.isDarkMode,
                    "accentColorArgb" to profile.themePreferences.accentColorArgb,
                    "backgroundColorArgb" to profile.themePreferences.backgroundColorArgb,
                    "favorites" to encodedFavorites,
                    "continueWatching" to encodedContinue,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
            } else {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "name" to safeName,
                    "avatarId" to safeAvatar,
                    "darkMode" to profile.themePreferences.isDarkMode,
                    "accentColorArgb" to profile.themePreferences.accentColorArgb,
                    "backgroundColorArgb" to profile.themePreferences.backgroundColorArgb,
                    "favorites" to encodedFavorites,
                    "continueWatching" to encodedContinue,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                knownExistingProfileKeys.add(key)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val json = handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(Exception("Não foi possível salvar perfil na nuvem.", Exception(json, e)))
        }
    }

    suspend fun deleteProfile(uid: String, profileId: String): Result<Unit> {
        val safeId = sanitizeId(profileId)
        val path = "users/$uid/profiles/$safeId"
        return try {
            profileDoc(uid, safeId).delete().await()
            knownExistingProfileKeys.remove("$uid/$safeId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val json = handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(Exception("Não foi possível remover perfil da nuvem.", Exception(json, e)))
        }
    }

    suspend fun migrateGuestToCloud(
        uid: String,
        addons: List<InstalledAddon>,
        language: AppLanguage,
        useCorsProxy: Boolean,
        corsProxyPrefix: String,
        profiles: List<ViewingProfile>,
        activeProfileId: String,
        themePreferences: ThemePreferences? = null,
        advancedSettings: PlayerAdvancedSettings? = null,
        tvSyncTokens: List<String>? = null,
        syncId: String? = null,
    ): Result<Unit> {
        val appRes = saveAppData(
            uid = uid,
            addons = addons,
            language = language,
            useCorsProxy = useCorsProxy,
            corsProxyPrefix = corsProxyPrefix,
            activeProfileId = activeProfileId,
            profiles = profiles,
            themePreferences = themePreferences,
            advancedSettings = advancedSettings,
            tvSyncTokens = tvSyncTokens,
            syncId = syncId,
        )
        if (appRes.isFailure) return appRes

        for (profile in profiles.take(MAX_PROFILES)) {
            val pRes = saveProfile(uid, profile)
            if (pRes.isFailure) return pRes
        }
        return Result.success(Unit)
    }

    private fun encodeLanguage(language: AppLanguage): String = when (language) {
        AppLanguage.PT_BR -> "pt-BR"
        AppLanguage.EN -> "en"
        AppLanguage.ES -> "es"
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "profile_main" }.take(64)

    private fun encodeThemeColors(theme: ThemePreferences): Map<String, Any> = hashMapOf(
        "darkMode" to theme.isDarkMode,
        "accentColorArgb" to theme.accentColorArgb,
        "backgroundColorArgb" to theme.backgroundColorArgb,
    )

    private fun encodeSettings(s: PlayerAdvancedSettings): Map<String, Any> {
        val map = hashMapOf<String, Any>(
            "autoPlayNextEpisode" to s.autoPlayNextEpisode,
            "showSkipIntroButton" to s.showSkipIntroButton,
            "preferredQuality" to s.preferredQuality.name,
            "keepScreenOn" to s.keepScreenOn,
            "subtitleSize" to s.subtitleSize.name,
            "subtitleColor" to s.subtitleColor.name,
            "subtitleBackground" to s.subtitleBackground.name,
            "wifiOnlyDownloads" to s.wifiOnlyDownloads,
            "dataSaverMode" to s.dataSaverMode,
            "lockAdultContent" to s.lockAdultContent,
            "lockAddonManager" to s.lockAddonManager,
            "interfaceMode" to s.interfaceMode.name,
            "tvUiZoom" to s.tvUiZoom.name,
        )
        s.tvLowRamLiteMode?.let { map["tvLowRamLiteMode"] = it }
        s.parentalPin?.takeIf { it.length == 4 }?.let { map["parentalPin"] = it }
        return map
    }

    private fun encodeEmbeddedProfile(p: ViewingProfile): Map<String, Any> = hashMapOf(
        "id" to p.id,
        "name" to p.name.trim().ifEmpty { "Perfil" }.take(30),
        "avatarId" to p.avatarId.trim().ifEmpty { "movie" }.take(30),
        "darkMode" to p.themePreferences.isDarkMode,
        "accentColorArgb" to p.themePreferences.accentColorArgb,
        "backgroundColorArgb" to p.themePreferences.backgroundColorArgb,
        "favorites" to p.favorites.take(MAX_FAVORITES).map { encodeFavorite(it) },
        "continueWatching" to p.continueWatching.take(MAX_CONTINUE_WATCHING).map { encodeContinue(it) },
    )

    private fun encodeAddon(addon: InstalledAddon): Map<String, Any> = hashMapOf(
        "manifestUrl" to addon.manifestUrl,
        "baseUrl" to addon.baseUrl,
        "enabled" to addon.isEnabled,
        "defaultAddon" to addon.isDefault,
        "manifest" to encodeManifest(addon.manifest),
    )

    private fun encodeManifest(m: AddonManifest): Map<String, Any> {
        val map = hashMapOf<String, Any>(
            "id" to m.id,
            "name" to m.name,
            "version" to m.version,
            "description" to m.description,
            "types" to m.types,
            "idPrefixes" to m.idPrefixes,
            "resources" to m.resources.map { res ->
                hashMapOf<String, Any>(
                    "name" to res.name,
                    "types" to res.types,
                    "idPrefixes" to res.idPrefixes,
                )
            },
            "catalogs" to m.catalogs.map { cat ->
                hashMapOf<String, Any>(
                    "type" to cat.type,
                    "id" to cat.id,
                    "name" to cat.name,
                    "extra" to cat.extra.map { ex ->
                        hashMapOf<String, Any>(
                            "name" to ex.name,
                            "required" to ex.isRequired,
                        )
                    },
                )
            },
        )
        m.logo?.takeIf { it.isNotBlank() }?.let { map["logo"] = it }
        return map
    }

    private fun encodeFavorite(fav: FavoriteItem): Map<String, Any> {
        val map = hashMapOf<String, Any>(
            "mediaId" to fav.id,
            "type" to fav.type,
            "name" to fav.name,
        )
        fav.poster?.takeIf { it.isNotBlank() }?.let { map["poster"] = it }
        fav.background?.takeIf { it.isNotBlank() }?.let { map["background"] = it }
        fav.releaseInfo?.takeIf { it.isNotBlank() }?.let { map["releaseInfo"] = it }
        fav.imdbRating?.takeIf { it.isNotBlank() }?.let { map["imdbRating"] = it }
        return map
    }

    private fun encodeContinue(entry: ContinueWatchingEntry): Map<String, Any> {
        val map = hashMapOf<String, Any>(
            "entryKey" to entry.key,
            "mediaId" to entry.mediaId,
            "mediaType" to entry.mediaType,
            "title" to entry.title,
            "positionMs" to entry.positionMs,
            "durationMs" to entry.durationMs,
            "updatedAtMs" to entry.updatedAtMs,
        )
        entry.poster?.takeIf { it.isNotBlank() }?.let { map["poster"] = it }
        entry.background?.takeIf { it.isNotBlank() }?.let { map["background"] = it }
        entry.episodeId?.takeIf { it.isNotBlank() }?.let { map["episodeId"] = it }
        entry.season?.let { map["season"] = it }
        entry.episode?.let { map["episode"] = it }
        entry.episodeTitle?.takeIf { it.isNotBlank() }?.let { map["episodeTitle"] = it }
        entry.streamUrl?.takeIf { it.isNotBlank() }?.let { map["streamUrl"] = it }
        entry.streamInfoHash?.takeIf { it.isNotBlank() }?.let { map["streamInfoHash"] = it }
        entry.streamMagnetUri?.takeIf { it.isNotBlank() }?.let { map["streamMagnetUri"] = it }
        entry.streamAddonName?.takeIf { it.isNotBlank() }?.let { map["streamAddonName"] = it }
        entry.streamName?.takeIf { it.isNotBlank() }?.let { map["streamName"] = it }
        entry.streamTitle?.takeIf { it.isNotBlank() }?.let { map["streamTitle"] = it }
        return map
    }

    private fun decodeAppData(doc: DocumentSnapshot): CloudAppData =
        decodeAppDataFromMap(
            map = doc.data.orEmpty(),
            syncIdOverride = doc.getString("syncId"),
        )

    companion object {
        fun decodeAppDataFromMap(
            map: Map<*, *>,
            syncIdOverride: String? = null,
        ): CloudAppData {
            val lang = AppLanguage.fromCode(map["languageCode"] as? String)
            val useProxy = (map["useCorsProxy"] as? Boolean) ?: false
            val proxyPrefix = (map["corsProxyPrefix"] as? String)?.takeIf { it.isNotBlank() }
                ?: DEFAULT_CORS_PROXY_PREFIX
            val activeProfileId = (map["activeProfileId"] as? String).orEmpty()
            val rawAddons = map["addons"] as? List<*> ?: emptyList<Any>()
            val addons = rawAddons.mapNotNull { item ->
                val m = item as? Map<*, *> ?: return@mapNotNull null
                decodeAddonStatic(m)
            }
            val rawProfiles = map["profiles"] as? List<*> ?: emptyList<Any>()
            val profiles = rawProfiles.mapNotNull { item ->
                val m = item as? Map<*, *> ?: return@mapNotNull null
                decodeEmbeddedProfileStatic(m)
            }.take(MAX_PROFILES)

            val favorites = decodeFavoritesListStatic(map["favorites"] as? List<*>)
            val continueWatching = decodeContinueListStatic(map["continueWatching"] as? List<*>)
            val themeColors = (map["themeColors"] as? Map<*, *>)?.let(::decodeThemeColorsStatic)
            val settings = (map["settings"] as? Map<*, *>)?.let(::decodeSettingsStatic)
            val tvSyncTokens = (map["tvSyncTokens"] as? List<*>)
                ?.mapNotNull { it as? String }
                ?.filter { it.length >= 32 }
                ?.distinct()
                .orEmpty()
            val syncId = (syncIdOverride ?: (map["syncId"] as? String))
                ?.trim()
                ?.takeIf { it.length >= 32 }
            val clientUpdatedAtMs = (map["clientUpdatedAtMs"] as? Number)?.toLong() ?: 0L
            val clientOriginId = map["clientOriginId"] as? String

            return CloudAppData(
                language = lang,
                useCorsProxy = useProxy,
                corsProxyPrefix = proxyPrefix,
                activeProfileId = activeProfileId,
                addons = addons,
                profiles = profiles,
                favorites = favorites,
                continueWatching = continueWatching,
                themeColors = themeColors,
                settings = settings,
                tvSyncTokens = tvSyncTokens,
                syncId = syncId,
                clientUpdatedAtMs = clientUpdatedAtMs,
                clientOriginId = clientOriginId,
            )
        }

        private fun decodeThemeColorsStatic(m: Map<*, *>): ThemePreferences {
            val darkMode = (m["darkMode"] as? Boolean) ?: true
            val accent = (m["accentColorArgb"] as? Number)?.toLong() ?: ThemePreferences.DEFAULT_DARK_ACCENT
            val defaultBg = if (darkMode) ThemePreferences.DEFAULT_DARK_BG else ThemePreferences.DEFAULT_LIGHT_BG
            val bg = (m["backgroundColorArgb"] as? Number)?.toLong() ?: defaultBg
            return ThemePreferences(isDarkMode = darkMode, accentColorArgb = accent, backgroundColorArgb = bg)
        }

        private fun decodeSettingsStatic(m: Map<*, *>): PlayerAdvancedSettings = PlayerAdvancedSettings(
            autoPlayNextEpisode = (m["autoPlayNextEpisode"] as? Boolean) ?: true,
            showSkipIntroButton = (m["showSkipIntroButton"] as? Boolean) ?: true,
            preferredQuality = VideoQualityPref.fromName(m["preferredQuality"] as? String),
            keepScreenOn = (m["keepScreenOn"] as? Boolean) ?: true,
            subtitleSize = SubtitleSizePref.fromName(m["subtitleSize"] as? String),
            subtitleColor = SubtitleColorPref.fromName(m["subtitleColor"] as? String),
            subtitleBackground = SubtitleBgPref.fromName(m["subtitleBackground"] as? String),
            wifiOnlyDownloads = (m["wifiOnlyDownloads"] as? Boolean) ?: true,
            dataSaverMode = (m["dataSaverMode"] as? Boolean) ?: false,
            parentalPin = (m["parentalPin"] as? String)?.takeIf { it.length == 4 },
            lockAdultContent = (m["lockAdultContent"] as? Boolean) ?: false,
            lockAddonManager = (m["lockAddonManager"] as? Boolean) ?: false,
            interfaceMode = DeviceInterfaceMode.fromName(m["interfaceMode"] as? String),
            tvUiZoom = TvUiZoomLevel.fromName(m["tvUiZoom"] as? String),
            tvLowRamLiteMode = m["tvLowRamLiteMode"] as? Boolean,
        )

        private fun decodeEmbeddedProfileStatic(m: Map<*, *>): ViewingProfile? {
            val id = (m["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val name = (m["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val avatarId = (m["avatarId"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: "movie"
            val theme = decodeThemeColorsStatic(m)
            val favorites = decodeFavoritesListStatic(m["favorites"] as? List<*>)
            val continueWatching = decodeContinueListStatic(m["continueWatching"] as? List<*>)
            return ViewingProfile(
                id = id,
                name = name,
                avatarId = avatarId,
                themePreferences = theme,
                favorites = favorites,
                continueWatching = continueWatching,
            )
        }

        private fun decodeFavoritesListStatic(rawFavs: List<*>?): List<FavoriteItem> =
            rawFavs.orEmpty().mapNotNull { item ->
                val m = item as? Map<*, *> ?: return@mapNotNull null
                val mediaId = (m["mediaId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val type = (m["type"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val title = (m["name"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                FavoriteItem(
                    id = mediaId,
                    type = type,
                    name = title,
                    poster = m["poster"] as? String,
                    background = m["background"] as? String,
                    releaseInfo = m["releaseInfo"] as? String,
                    imdbRating = m["imdbRating"] as? String,
                )
            }

        private fun decodeContinueListStatic(rawCw: List<*>?): List<ContinueWatchingEntry> =
            rawCw.orEmpty().mapNotNull { item ->
                val m = item as? Map<*, *> ?: return@mapNotNull null
                val key = (m["entryKey"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val mediaId = (m["mediaId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val mediaType = (m["mediaType"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val title = (m["title"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                ContinueWatchingEntry(
                    key = key,
                    mediaId = mediaId,
                    mediaType = mediaType,
                    title = title,
                    poster = m["poster"] as? String,
                    background = m["background"] as? String,
                    episodeId = m["episodeId"] as? String,
                    season = (m["season"] as? Number)?.toInt(),
                    episode = (m["episode"] as? Number)?.toInt(),
                    episodeTitle = m["episodeTitle"] as? String,
                    positionMs = (m["positionMs"] as? Number)?.toLong() ?: 0L,
                    durationMs = (m["durationMs"] as? Number)?.toLong() ?: 0L,
                    streamUrl = m["streamUrl"] as? String,
                    streamInfoHash = m["streamInfoHash"] as? String,
                    streamMagnetUri = m["streamMagnetUri"] as? String,
                    streamAddonName = m["streamAddonName"] as? String,
                    streamName = m["streamName"] as? String,
                    streamTitle = m["streamTitle"] as? String,
                    updatedAtMs = (m["updatedAtMs"] as? Number)?.toLong() ?: 0L,
                )
            }.sortedByDescending { it.updatedAtMs }

        private fun decodeAddonStatic(map: Map<*, *>): InstalledAddon? {
            val manifestUrl = (map["manifestUrl"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val baseUrl = (map["baseUrl"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val enabled = (map["enabled"] as? Boolean) ?: true
            val defaultAddon = (map["defaultAddon"] as? Boolean) ?: false
            val mMap = map["manifest"] as? Map<*, *> ?: return null
            val manifest = decodeManifestStatic(mMap) ?: return null
            return InstalledAddon(
                manifestUrl = manifestUrl,
                baseUrl = baseUrl,
                manifest = manifest,
                isEnabled = enabled,
                isDefault = defaultAddon,
            )
        }

        private fun decodeManifestStatic(map: Map<*, *>): AddonManifest? {
            val id = (map["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val name = (map["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val version = (map["version"] as? String)?.trim().orEmpty().ifEmpty { "1.0.0" }
            val description = (map["description"] as? String)?.trim().orEmpty()
            val logo = (map["logo"] as? String)?.trim()?.takeIf {
                it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
            }
            val types = (map["types"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val idPrefixes = (map["idPrefixes"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

            val resources = (map["resources"] as? List<*>)?.mapNotNull { item ->
                val r = item as? Map<*, *> ?: return@mapNotNull null
                val resName = (r["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                ResourceDescriptor(
                    name = resName,
                    types = (r["types"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                    idPrefixes = (r["idPrefixes"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                )
            } ?: emptyList()

            val catalogs = (map["catalogs"] as? List<*>)?.mapNotNull { item ->
                val c = item as? Map<*, *> ?: return@mapNotNull null
                val catType = (c["type"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val catId = (c["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val catName = (c["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: catId
                val extras = (c["extra"] as? List<*>)?.mapNotNull { exItem ->
                    val ex = exItem as? Map<*, *> ?: return@mapNotNull null
                    val exName = (ex["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    ExtraDescriptor(name = exName, isRequired = (ex["required"] as? Boolean) ?: false)
                } ?: emptyList()
                CatalogDescriptor(type = catType, id = catId, name = catName, extra = extras)
            } ?: emptyList()

            return AddonManifest(
                id = id,
                name = name,
                version = version,
                description = description,
                logo = logo,
                types = types,
                resources = resources,
                catalogs = catalogs,
                idPrefixes = idPrefixes,
            )
        }
    }

    private fun decodeThemeColors(m: Map<*, *>): ThemePreferences {
        val darkMode = (m["darkMode"] as? Boolean) ?: true
        val accent = (m["accentColorArgb"] as? Number)?.toLong() ?: ThemePreferences.DEFAULT_DARK_ACCENT
        val defaultBg = if (darkMode) ThemePreferences.DEFAULT_DARK_BG else ThemePreferences.DEFAULT_LIGHT_BG
        val bg = (m["backgroundColorArgb"] as? Number)?.toLong() ?: defaultBg
        return ThemePreferences(isDarkMode = darkMode, accentColorArgb = accent, backgroundColorArgb = bg)
    }

    private fun decodeSettings(m: Map<*, *>): PlayerAdvancedSettings = PlayerAdvancedSettings(
        autoPlayNextEpisode = (m["autoPlayNextEpisode"] as? Boolean) ?: true,
        showSkipIntroButton = (m["showSkipIntroButton"] as? Boolean) ?: true,
        preferredQuality = VideoQualityPref.fromName(m["preferredQuality"] as? String),
        keepScreenOn = (m["keepScreenOn"] as? Boolean) ?: true,
        subtitleSize = SubtitleSizePref.fromName(m["subtitleSize"] as? String),
        subtitleColor = SubtitleColorPref.fromName(m["subtitleColor"] as? String),
        subtitleBackground = SubtitleBgPref.fromName(m["subtitleBackground"] as? String),
        wifiOnlyDownloads = (m["wifiOnlyDownloads"] as? Boolean) ?: true,
        dataSaverMode = (m["dataSaverMode"] as? Boolean) ?: false,
        parentalPin = (m["parentalPin"] as? String)?.takeIf { it.length == 4 },
        lockAdultContent = (m["lockAdultContent"] as? Boolean) ?: false,
        lockAddonManager = (m["lockAddonManager"] as? Boolean) ?: false,
        interfaceMode = DeviceInterfaceMode.fromName(m["interfaceMode"] as? String),
        tvUiZoom = TvUiZoomLevel.fromName(m["tvUiZoom"] as? String),
        tvLowRamLiteMode = m["tvLowRamLiteMode"] as? Boolean,
    )

    private fun decodeEmbeddedProfile(m: Map<*, *>): ViewingProfile? {
        val id = (m["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val name = (m["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val avatarId = (m["avatarId"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: "movie"
        val theme = decodeThemeColors(m)
        val favorites = decodeFavoritesList(m["favorites"] as? List<*>)
        val continueWatching = decodeContinueList(m["continueWatching"] as? List<*>)
        return ViewingProfile(
            id = id,
            name = name,
            avatarId = avatarId,
            themePreferences = theme,
            favorites = favorites,
            continueWatching = continueWatching,
        )
    }

    private fun decodeFavoritesList(rawFavs: List<*>?): List<FavoriteItem> =
        decodeFavoritesListStatic(rawFavs)

    private fun decodeContinueList(rawCw: List<*>?): List<ContinueWatchingEntry> =
        decodeContinueListStatic(rawCw)

    private fun decodeProfile(doc: DocumentSnapshot): ViewingProfile? {
        val name = doc.getString("name")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val avatarId = doc.getString("avatarId")?.trim()?.takeIf { it.isNotEmpty() } ?: "movie"
        val darkMode = doc.getBoolean("darkMode") ?: true
        val accent = doc.getLong("accentColorArgb") ?: ThemePreferences.DEFAULT_DARK_ACCENT
        val defaultBg = if (darkMode) ThemePreferences.DEFAULT_DARK_BG else ThemePreferences.DEFAULT_LIGHT_BG
        val bg = doc.getLong("backgroundColorArgb") ?: defaultBg

        val favorites = decodeFavoritesList(doc.get("favorites") as? List<*>)
        val continueWatching = decodeContinueList(doc.get("continueWatching") as? List<*>)

        return ViewingProfile(
            id = doc.id,
            name = name,
            avatarId = avatarId,
            themePreferences = ThemePreferences(
                isDarkMode = darkMode,
                accentColorArgb = accent,
                backgroundColorArgb = bg,
            ),
            favorites = favorites,
            continueWatching = continueWatching,
        )
    }
}
