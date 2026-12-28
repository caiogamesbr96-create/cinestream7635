package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.PairedTvAccount
import com.example.data.model.TV_PAIRING_APP_BASE_URL
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.Date

sealed interface TvPairingSnapshot {
    data object Pending : TvPairingSnapshot
    data class Approved(
        val account: PairedTvAccount,
        val payload: CloudAppData? = null,
    ) : TvPairingSnapshot
    data object Expired : TvPairingSnapshot
    data class Error(val message: String) : TvPairingSnapshot
}

class TvPairingRepository(context: Context) {
    private val appContext = context.applicationContext

    private val db: FirebaseFirestore by lazy {
        val dbId = appContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }

    suspend fun createPendingSession(code: String): Result<Unit> {
        val normalized = normalizePairingCode(code)
            ?: return Result.failure(IllegalArgumentException("Código de pareamento inválido."))
        val path = "$COLLECTION_PAIRING/$normalized"
        return try {
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + PAIRING_TTL_MS))
            val payload = hashMapOf<String, Any>(
                "status" to STATUS_PENDING,
                "createdAt" to FieldValue.serverTimestamp(),
                "expiresAt" to expiresAt,
            )
            db.collection(COLLECTION_PAIRING)
                .document(normalized)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(Exception(friendlyError(e)))
        }
    }

    fun observePairingSession(code: String): Flow<TvPairingSnapshot> = callbackFlow {
        val normalized = normalizePairingCode(code)
        if (normalized == null) {
            trySend(TvPairingSnapshot.Error("Código de pareamento inválido."))
            close()
            return@callbackFlow
        }
        val path = "$COLLECTION_PAIRING/$normalized"
        val docRef = db.collection(COLLECTION_PAIRING).document(normalized)
        val listener = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, path)
                trySend(TvPairingSnapshot.Error(friendlyError(error)))
                return@addSnapshotListener
            }
            if (snapshot == null || !snapshot.exists()) {
                return@addSnapshotListener
            }
            val status = snapshot.getString("status").orEmpty()
            when (status) {
                STATUS_APPROVED -> {
                    val uid = snapshot.getString("uid")?.trim().orEmpty()
                    if (uid.isNotEmpty()) {
                        val syncToken = snapshot.getString("syncToken")?.trim()?.takeIf { it.length >= 32 }
                        val syncId = snapshot.getString("syncId")?.trim()?.takeIf { it.length >= 32 }
                        val account = PairedTvAccount(
                            uid = uid,
                            email = snapshot.getString("email")?.trim()?.takeIf { it.isNotBlank() },
                            displayName = snapshot.getString("displayName")?.trim()?.takeIf { it.isNotBlank() },
                            photoUrl = snapshot.getString("photoURL")?.trim()?.takeIf { it.isNotBlank() },
                            syncToken = syncToken,
                            syncId = syncId,
                        )
                        val embeddedPayload = (snapshot.get("payload") as? Map<*, *>)?.let { rawMap ->
                            CloudSyncRepository.decodeAppDataFromMap(rawMap, syncIdOverride = syncId)
                        }
                        trySend(TvPairingSnapshot.Approved(account = account, payload = embeddedPayload))
                    } else {
                        trySend(TvPairingSnapshot.Error("Resposta de aprovação incompleta."))
                    }
                }
                STATUS_PENDING -> {
                    val expiresAt = snapshot.getTimestamp(
                        "expiresAt",
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                    if (expiresAt != null && expiresAt.toDate().time <= System.currentTimeMillis()) {
                        trySend(TvPairingSnapshot.Expired)
                    } else {
                        trySend(TvPairingSnapshot.Pending)
                    }
                }
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun approvePairingSession(
        code: String,
        user: FirebaseUser,
        syncToken: String? = null,
        syncId: String? = null,
        payload: Map<String, Any>? = null,
    ): Result<Unit> {
        val normalized = normalizePairingCode(code)
            ?: return Result.failure(IllegalArgumentException("Código inválido. Digite os 6 dígitos exibidos na TV (ex: 849-210)."))
        val path = "$COLLECTION_PAIRING/$normalized"
        return try {
            val docRef = db.collection(COLLECTION_PAIRING).document(normalized)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(
                    IllegalStateException("Código $normalized não encontrado ou já foi utilizado.")
                )
            }
            val status = snap.getString("status").orEmpty()
            if (status != STATUS_PENDING) {
                return Result.failure(
                    IllegalStateException("Este código ($normalized) já foi utilizado.")
                )
            }
            val expiresAt = snap.getTimestamp(
                "expiresAt",
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            if (expiresAt != null && expiresAt.toDate().time <= System.currentTimeMillis()) {
                return Result.failure(
                    IllegalStateException("Este código ($normalized) expirou. Gere um novo código na TV.")
                )
            }

            val updates = hashMapOf<String, Any?>(
                "status" to STATUS_APPROVED,
                "uid" to user.uid,
                "email" to user.email?.take(254),
                "displayName" to user.displayName?.take(120),
                "photoURL" to user.photoUrl?.toString()?.take(500),
                "syncToken" to syncToken?.trim()?.take(64),
                "syncId" to syncId?.trim()?.take(64),
                "approvedAt" to FieldValue.serverTimestamp(),
            )
            if (payload != null) {
                updates["payload"] = payload
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(Exception(friendlyError(e)))
        }
    }

    suspend fun deletePairingSession(code: String): Result<Unit> {
        val normalized = normalizePairingCode(code) ?: return Result.success(Unit)
        val path = "$COLLECTION_PAIRING/$normalized"
        return try {
            db.collection(COLLECTION_PAIRING)
                .document(normalized)
                .delete()
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(Exception(friendlyError(e)))
        }
    }

    private fun friendlyError(e: Throwable): String {
        val code = (e as? FirebaseFirestoreException)?.code
        return when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Acesso negado ao pareamento. Verifique se o código está válido e se você está conectado."
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Sem conexão com o servidor de pareamento. Verifique a internet."
            else -> e.message?.take(140) ?: "Não foi possível concluir o pareamento."
        }
    }

    companion object {
        const val COLLECTION_PAIRING = "tv_pairing"
        const val STATUS_PENDING = "pending"
        const val STATUS_APPROVED = "approved"
        const val PAIRING_TTL_MS = 10L * 60L * 1000L

        private const val CODE_ALPHABET = "0123456789"
        private val CODE_REGEX = Regex("^[A-Z0-9]{3}-[A-Z0-9]{3}$")
        private val URL_PARAM_REGEX = Regex("[?&](?:pair|code)=([^&#]+)", RegexOption.IGNORE_CASE)
        private val secureRandom = SecureRandom()

        fun generatePairingCode(): String {
            val sb = StringBuilder(7)
            repeat(6) { idx ->
                if (idx == 3) sb.append('-')
                sb.append(CODE_ALPHABET[secureRandom.nextInt(CODE_ALPHABET.length)])
            }
            return sb.toString()
        }

        private const val SYNC_TOKEN_ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_-"

        fun generateSyncToken(): String {
            val sb = StringBuilder(43)
            repeat(43) {
                sb.append(SYNC_TOKEN_ALPHABET[secureRandom.nextInt(SYNC_TOKEN_ALPHABET.length)])
            }
            return sb.toString()
        }

        fun normalizePairingCode(raw: String?): String? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val extracted = if (trimmed.contains("://") || trimmed.contains("pair=") || trimmed.contains("code=")) {
                URL_PARAM_REGEX.find(trimmed)?.groupValues?.getOrNull(1) ?: trimmed
            } else {
                trimmed
            }
            val cleaned = extracted
                .uppercase()
                .replace(Regex("[^A-Z0-9]"), "")
            if (cleaned.length != 6) return null
            val formatted = "${cleaned.substring(0, 3)}-${cleaned.substring(3, 6)}"
            return if (CODE_REGEX.matches(formatted)) formatted else null
        }

        fun buildPairingUrl(code: String): String {
            val normalized = normalizePairingCode(code) ?: code.trim().uppercase()
            return "meuapp://pair?code=$normalized"
        }

        fun buildQrImageUrl(pairingUrl: String, sizePx: Int = 260): String {
            val encoded = URLEncoder.encode(pairingUrl, Charsets.UTF_8.name())
            return "https://api.qrserver.com/v1/create-qr-code/?size=${sizePx}x${sizePx}&margin=8&data=$encoded"
        }
    }
}
