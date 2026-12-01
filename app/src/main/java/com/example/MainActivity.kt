package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.data.repository.UserAccountRepository
import com.example.domain.model.UserSettings
import com.example.notifications.NotificationConstants
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.NamazAppShell
import com.example.ui.screens.signOutFromAccount
import com.example.ui.theme.NamazTimeTheme
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    private var openIftarReflectionPrompt by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels
        configureAppCheck(this, intent)
        handleNotificationIntent(intent)

        val app = application as NamazTimeApp

        enableEdgeToEdge()
        setContent {
            val settings by app.settingsDataStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = UserSettings()
            )
            NamazTimeTheme(themeMode = settings.themeMode) {
                MuslimDailyAppRoot(
                    openIftarReflectionInitially = openIftarReflectionPrompt,
                    onConsumeOpenIftarReflection = { openIftarReflectionPrompt = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(NotificationConstants.EXTRA_OPEN_IFTAR_REFLECTION, false) == true) {
            openIftarReflectionPrompt = true
        }
    }
}

@Composable
private fun MuslimDailyAppRoot(
    openIftarReflectionInitially: Boolean,
    onConsumeOpenIftarReflection: () -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: MainViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) as NamazTimeApp
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        MainViewModel(
                            app = app,
                            userAccountRepository = UserAccountRepository(db),
                            currentUserId = uid
                        )
                    }
                }
            )
            NamazAppShell(
                viewModel = viewModel,
                userEmail = user.email,
                userDisplayName = user.displayName,
                onSignOut = {
                    signOutFromAccount(credentialManager = credentialManager, scope = scope)
                },
                openIftarReflectionInitially = openIftarReflectionInitially,
                onConsumeOpenIftarReflection = onConsumeOpenIftarReflection
            )
        }
    }
}
