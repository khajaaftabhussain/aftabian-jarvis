package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.data.local.SettingsDataStore
import com.example.data.remote.FirestoreChatRepository
import com.example.data.remote.WorkspaceRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.chat.ChatScreen
import com.example.ui.chat.ChatViewModel
import com.example.ui.theme.PrismChatTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)

        val transparent = Color.Transparent.toArgb()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(transparent),
            navigationBarStyle = SystemBarStyle.dark(transparent)
        )

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val settingsStore = remember(context) { SettingsDataStore(context.applicationContext) }
            val localSettings by settingsStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = com.example.data.model.TuningSettings()
            )
            val credentialManager = remember(context) {
                lazy(LazyThreadSafetyMode.NONE) { CredentialManager.create(context) }
            }

            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            val isDark = localSettings.isDarkMode
            var lastAppliedDark by remember { mutableStateOf(true) }
            LaunchedEffect(isDark) {
                if (isDark != lastAppliedDark) {
                    lastAppliedDark = isDark
                    val barColor = Color.Transparent.toArgb()
                    enableEdgeToEdge(
                        statusBarStyle = if (isDark) {
                            SystemBarStyle.dark(barColor)
                        } else {
                            SystemBarStyle.light(barColor, barColor)
                        },
                        navigationBarStyle = if (isDark) {
                            SystemBarStyle.dark(barColor)
                        } else {
                            SystemBarStyle.light(barColor, barColor)
                        }
                    )
                }
            }

            PrismChatTheme(darkTheme = isDark) {
                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                    )
                } else {
                    val uid = user.uid
                    key(uid) {
                        val firestoreRepo = remember(context, uid) {
                            FirestoreChatRepository(context.applicationContext)
                        }
                        val workspaceRepo = remember(context, uid) {
                            WorkspaceRepository(context.applicationContext)
                        }
                        val vm: ChatViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    ChatViewModel(
                                        appContext = context.applicationContext,
                                        userId = uid,
                                        firestoreRepo = firestoreRepo,
                                        workspaceRepo = workspaceRepo,
                                        settingsStore = settingsStore
                                    )
                                }
                            }
                        )
                        ChatScreen(
                            viewModel = vm,
                            userDisplayName = user.displayName,
                            userEmail = user.email,
                            onSignOut = {
                                vm.stopGenerating()
                                signOutFromGoogle(
                                    credentialManager = credentialManager.value,
                                    scope = scope,
                                    onSignOutComplete = { currentUser = null }
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
