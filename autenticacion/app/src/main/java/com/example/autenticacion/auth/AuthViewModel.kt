package com.example.autenticacion.auth

import android.app.Application
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.autenticacion.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Estado de la pantalla de autenticación.
 */
sealed interface AuthUiState {
    data object SignedOut : AuthUiState
    data object InProgress : AuthUiState
    data class SignedIn(val displayName: String?, val email: String?) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

/**
 * Orquesta el inicio de sesión delegado en Google mediante Credential Manager y Firebase Auth.
 * No almacena contraseñas: solo recibe el ID token de Google y lo canjea con Firebase.
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()
    private val credentialManager: CredentialManager = CredentialManager.create(application)

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.SignedOut)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        refreshFromCurrentUser()
    }

    private fun refreshFromCurrentUser() {
        val user = firebaseAuth.currentUser
        if (user != null) {
            _uiState.value = user.toSignedIn()
        }
    }

    /**
     * Lanza el selector de cuentas de Google (redirección al proveedor) y, con el ID token
     * obtenido, inicia sesión en Firebase.
     */
    fun signIn(activityContext: Context) {
        val app = getApplication<Application>()
        _uiState.value = AuthUiState.InProgress

        viewModelScope.launch {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(app.getString(R.string.default_web_client_id))
                .setFilterByAuthorizedAccounts(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            try {
                val result = credentialManager.getCredential(activityContext, request)
                val googleCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
                firebaseSignIn(googleCredential.idToken)
            } catch (e: GetCredentialException) {
                _uiState.value = AuthUiState.Error(
                    app.getString(R.string.auth_failed) + ": " + (e.message ?: e.type)
                )
            }
        }
    }

    private fun firebaseSignIn(idToken: String) {
        val app = getApplication<Application>()
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        firebaseAuth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = firebaseAuth.currentUser
                    _uiState.value = user?.toSignedIn()
                        ?: AuthUiState.Error(app.getString(R.string.auth_failed))
                } else {
                    _uiState.value = AuthUiState.Error(
                        app.getString(R.string.auth_failed) +
                            (task.exception?.message?.let { ": $it" } ?: "")
                    )
                }
            }
    }

    /**
     * Cierra la sesión de Firebase y limpia el estado de credenciales de Credential Manager.
     */
    fun signOut(activityContext: Context) {
        firebaseAuth.signOut()
        viewModelScope.launch {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (_: GetCredentialException) {
                // Limpiar el estado es best-effort; el cierre de sesión de Firebase ya ocurrió.
            }
            _uiState.value = AuthUiState.SignedOut
        }
    }

    private fun FirebaseUser.toSignedIn() = AuthUiState.SignedIn(displayName, email)
}
