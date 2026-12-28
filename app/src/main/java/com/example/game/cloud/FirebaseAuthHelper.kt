package com.example.game.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@Keep
tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed interface GoogleSignInResult {
    data class Success(val user: FirebaseUser) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data object NoCredential : GoogleSignInResult
    data class Failure(val message: String) : GoogleSignInResult
}

object FirebaseAuthHelper {
    suspend fun signInWithGoogle(
        context: Context,
        auth: FirebaseAuth = FirebaseAuth.getInstance(),
    ): GoogleSignInResult {
        val activity = context.findActivity()
            ?: return GoogleSignInResult.Failure("Atividade indisponível para autenticação.")
        return try {
            val webClientId = context.getString(R.string.default_web_client_id)
            val option = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val credentialManager = CredentialManager.create(context)
            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val user = authResult.user
                    ?: return GoogleSignInResult.Failure("Não foi possível validar sua conta Google.")
                GoogleSignInResult.Success(user)
            } else {
                GoogleSignInResult.Failure("Credencial recebida não é compatível com Google Sign-In.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInResult.NoCredential
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Failure(e.errorMessage?.toString() ?: "Falha no login Google.")
        } catch (e: Exception) {
            GoogleSignInResult.Failure(e.message ?: "Erro ao autenticar com Firebase.")
        }
    }

    suspend fun signOut(
        context: Context,
        auth: FirebaseAuth = FirebaseAuth.getInstance(),
    ) {
        withContext(NonCancellable) {
            auth.signOut()
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }
}
