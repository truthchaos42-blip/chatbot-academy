package com.example

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AcademyLocalStore
import com.example.data.AcademyRepository
import com.example.data.KnowledgeIngestionService
import com.example.data.ThemePreferences
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.ui.AcademyApp
import com.example.ui.AcademyViewModel
import com.example.ui.AuthScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ChatbotAcademyTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        // STEP 2: Full edge-to-edge display
        enableEdgeToEdge()

        // STEP 3: Render themed, auth-gated Compose UI with DataStore-persisted theme switcher
        val themePrefs = ThemePreferences(applicationContext)
        setContent {
            val systemDark = isSystemInDarkTheme()
            val themeFlow = remember(systemDark) { themePrefs.observeThemeMode(systemDark) }
            val themeMode by themeFlow.collectAsStateWithLifecycle(
                initialValue = if (systemDark) AppThemeMode.DARK else AppThemeMode.LIGHT
            )
            val scope = rememberCoroutineScope()

            DisposableEffect(themeMode.isDark) {
                val barStyle = if (themeMode.isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                onDispose {}
            }

            ChatbotAcademyTheme(themeMode = themeMode) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppContent(
                        themeMode = themeMode,
                        onSelectThemeMode = { selected ->
                            scope.launch { themePrefs.setThemeMode(selected) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppContent(
    themeMode: AppThemeMode,
    onSelectThemeMode: (AppThemeMode) -> Unit
) {
    val context = LocalContext.current
    val sessionPrefs = remember(context) {
        context.getSharedPreferences("academy_session_prefs", Context.MODE_PRIVATE)
    }
    var localGuestMode by remember {
        mutableStateOf(sessionPrefs.getBoolean("local_guest_mode", false))
    }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null && !localGuestMode) {
        AuthScreen(
            themeMode = themeMode,
            onSelectThemeMode = onSelectThemeMode,
            onAuthSuccess = {},
            onContinueLocal = {
                sessionPrefs.edit().putBoolean("local_guest_mode", true).apply()
                localGuestMode = true
            }
        )
    } else {
        val uid = user?.uid ?: AcademyViewModel.LOCAL_GUEST_UID
        val useCloudFirestore = user != null
        key(uid) {
            val viewModel: AcademyViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val repo = if (useCloudFirestore) {
                            val databaseId = app.getString(R.string.firestore_database_id)
                            AcademyRepository(FirebaseFirestore.getInstance(databaseId))
                        } else {
                            null
                        }
                        AcademyViewModel(
                            repository = repo,
                            ingestionService = KnowledgeIngestionService(app.applicationContext),
                            localStore = AcademyLocalStore(app.applicationContext),
                            currentUserId = uid
                        )
                    }
                }
            )
            AcademyApp(
                viewModel = viewModel,
                userEmail = user?.email ?: "Local Mode (Live Gemini AI)",
                themeMode = themeMode,
                onSelectThemeMode = onSelectThemeMode,
                onLocalSignOut = {
                    sessionPrefs.edit().putBoolean("local_guest_mode", false).apply()
                    localGuestMode = false
                }
            )
        }
    }
}
