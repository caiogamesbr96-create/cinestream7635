package com.example.data.firebase

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.util.findActivity
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object GoogleAuthHelper {

    private const val TAG = "Auth"

    fun isFirebaseGoogleAuthConfigured(context: Context): Boolean {
        val id = runCatching {
            context.getString(R.string.default_web_client_id)
        }.getOrNull()?.trim().orEmpty()
        return id.isNotBlank() &&
            !id.contains("YOUR_", ignoreCase = true) &&
            !id.contains("placeholder", ignoreCase = true)
    }

    suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
        val current = Firebase.auth.currentUser
        if (current != null) return current

        val activity = context.findActivity() ?: return null
        if (!isFirebaseGoogleAuthConfigured(context)) return null
        val serverClientId = context.getString(R.string.default_web_client_id).trim()

        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(serverClientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val response = credentialManager.getCredential(activity, request)
            handleCredentialResponse(response).getOrNull()
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            Log.d(TAG, "No authorized Google credential available for auto sign-in")
            null
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google auto sign-in cancelled by user", e)
            null
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Auto sign-in skipped: ${e.message}")
            null
        } catch (e: Exception) {
            Log.w(TAG, "Unexpected auto sign-in error: ${e.message}")
            null
        }
    }

    suspend fun onGoogleSignInClicked(context: Context): Result<FirebaseUser> {
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Não foi possível abrir o seletor do Google."))

        val serverClientId = runCatching {
            context.getString(R.string.default_web_client_id)
        }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Configuração OAuth do Firebase ausente."))

        val credentialManager = CredentialManager.create(context)
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()

        return try {
            val response = credentialManager.getCredential(activity, request)
            handleCredentialResponse(response)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled by user", e)
            Result.failure(Exception("Login com Google cancelado."))
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google account available on device", e)
            Result.failure(Exception("Nenhuma conta Google encontrada neste dispositivo."))
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Google Sign-In credential error", e)
            Result.failure(Exception(e.message ?: "Falha ao autenticar com o Google."))
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected Google Sign-In failure", e)
            Result.failure(e)
        }
    }

    private suspend fun handleCredentialResponse(result: GetCredentialResponse): Result<FirebaseUser> {
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val idTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(idTokenCredential.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
            val user = authResult.user
                ?: return Result.failure(IllegalStateException("Usuário Firebase nulo após login."))
            return Result.success(user)
        }
        return Result.failure(IllegalStateException("Tipo de credencial inesperado retornado."))
    }

    suspend fun signOutGoogle(context: Context) {
        withContext(NonCancellable) {
            runCatching {
                CredentialManager.create(context)
                    .clearCredentialState(ClearCredentialStateRequest())
            }.onFailure { err ->
                Log.w(TAG, "Failed to clear credential state: ${err.message}")
            }
            Firebase.auth.signOut()
        }
    }
}
