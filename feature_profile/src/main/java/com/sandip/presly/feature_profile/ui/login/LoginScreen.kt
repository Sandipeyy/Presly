package com.sandip.presly.feature_profile.ui.login

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.sandip.presly.feature_profile.getUserInfo
import com.sandip.presly.feature_profile.ui.component.DiscordLoginButton
import com.sandip.presly.feature_profile.ui.component.DiscordLoginWebView
import com.sandip.presly.preference.Prefs
import com.sandip.presly.preference.Prefs.TOKEN
import com.sandip.presly.ui.components.BackButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onCompleted: () -> Unit,
    onBackPressed: () -> Unit
) {
    var uiState: LoginUiState by remember { mutableStateOf(LoginUiState.InitialState) }
    var storageError by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val modalBottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = { BackButton { onBackPressed() } }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier.padding(paddingValues).fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            when (uiState) {
                LoginUiState.InitialState -> Unit

                LoginUiState.OnLoginClicked -> {
                    ModalBottomSheet(
                        onDismissRequest = { uiState = LoginUiState.InitialState },
                        sheetState = modalBottomSheetState,
                        dragHandle = { BottomSheetDefaults.DragHandle() }
                    ) {
                        DiscordLoginWebView { token ->
                            if (uiState == LoginUiState.OnLoginCompleted) return@DiscordLoginWebView
                            uiState = LoginUiState.OnLoginCompleted
                            scope.launch {
                                try {
                                    // Verify the token with Discord before replacing a previously saved session.
                                    getUserInfo(token)
                                    try {
                                        Prefs[TOKEN] = token
                                    } catch (_: Exception) {
                                        storageError = true
                                        uiState = LoginUiState.InitialState
                                        return@launch
                                    }
                                    modalBottomSheetState.hide()
                                    onCompleted()
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (error: Exception) {
                                    loginError = error.message
                                        ?: "Discord login could not be completed. Please try again."
                                    uiState = LoginUiState.InitialState
                                }
                            }
                        }
                    }
                }

                LoginUiState.OnLoginCompleted -> CircularProgressIndicator()
            }

            DiscordLoginButton(
                onClick = { uiState = LoginUiState.OnLoginClicked },
                enabled = uiState != LoginUiState.OnLoginCompleted
            )

            if (storageError) {
                AlertDialog(
                    onDismissRequest = { storageError = false },
                    title = { Text("Secure storage unavailable") },
                    text = { Text("Presly could not securely save your Discord token. Your existing login data has been kept. Please restart the app and try again.") },
                    confirmButton = {
                        TextButton(onClick = { storageError = false }) { Text("OK") }
                    }
                )
            }

            loginError?.let { message ->
                AlertDialog(
                    onDismissRequest = { loginError = null },
                    title = { Text("Discord login failed") },
                    text = { Text(message) },
                    confirmButton = {
                        TextButton(onClick = { loginError = null }) { Text("OK") }
                    }
                )
            }
        }
    }
}

@Preview
@Composable
fun LoginScreenPreview() {
    LoginScreen(onCompleted = {}, onBackPressed = {})
}
