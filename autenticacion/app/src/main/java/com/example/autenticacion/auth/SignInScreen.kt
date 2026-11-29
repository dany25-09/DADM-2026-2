package com.example.autenticacion.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.autenticacion.R

/**
 * Pantalla de inicio de sesión. Renderiza a partir de [AuthUiState]; no contiene campos de
 * contraseña ni almacenamiento local de credenciales.
 */
@Composable
fun SignInScreen(
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(R.string.sign_in_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )

        when (val state = uiState) {
            is AuthUiState.InProgress -> {
                CircularProgressIndicator()
            }

            is AuthUiState.SignedIn -> {
                Text(
                    text = stringResource(R.string.auth_success),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                state.displayName?.let { Text(text = it) }
                state.email?.let { Text(text = it) }
                Button(onClick = { viewModel.signOut(context) }) {
                    Text(text = stringResource(R.string.sign_out))
                }
            }

            is AuthUiState.Error -> {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = { viewModel.signIn(context) }) {
                    Text(text = stringResource(R.string.sign_in_google))
                }
            }

            is AuthUiState.SignedOut -> {
                Button(
                    onClick = { viewModel.signIn(context) },
                    modifier = Modifier.widthIn(min = 220.dp),
                ) {
                    Text(text = stringResource(R.string.sign_in_google))
                }
            }
        }
    }
}
