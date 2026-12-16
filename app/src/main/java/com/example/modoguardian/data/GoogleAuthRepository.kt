package com.example.modoguardian.data

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.example.modoguardian.R
import com.example.modoguardian.data.remote.GoogleEntrada
import com.example.modoguardian.data.remote.RemoteSession
import com.example.modoguardian.model.User
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

class GoogleAuthRepository(private val context: Context) {

    private val manager = CredentialManager.create(context)

    suspend fun iniciarSesion(): User {
        val api = RemoteSession.api()
        val desafio = api.googleChallenge()

        val option = GetSignInWithGoogleOption.Builder(
            context.getString(R.string.google_web_client_id).trim()
        ).setNonce(desafio.nonce).build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        val credential = manager.getCredential(
            context = context,
            request = request
        ).credential

        require(
            credential is CustomCredential &&
            credential.type ==
                GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        )

        val google = GoogleIdTokenCredential.createFrom(
            credential.data
        )

        val session = api.google(
            GoogleEntrada(google.idToken, desafio.nonce)
        )

        val user = session.usuario.toUser()
        RemoteSession.token = session.token
        return user
    }

    suspend fun cerrarSesion() {
        manager.clearCredentialState(
            ClearCredentialStateRequest()
        )
    }
}
