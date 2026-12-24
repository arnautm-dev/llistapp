package com.arnautmdev.llistapp

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.arnautmdev.llistapp.data.local.UserPreferencesRepository
import com.arnautmdev.llistapp.navigation.AppNavHost
import com.arnautmdev.llistapp.ui.theme.LlistAppTheme
import com.arnautmdev.llistapp.ui.viewmodel.AnnouncementViewModel
import com.arnautmdev.llistapp.ui.viewmodel.AuthViewModel
import com.arnautmdev.llistapp.ui.viewmodel.ListViewModel
import com.arnautmdev.llistapp.ui.viewmodel.SettingsViewModel
import com.arnautmdev.llistapp.util.NotificationHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels()
    private val listViewModel: ListViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()
    private val announcementViewModel: AnnouncementViewModel by viewModels()

    private val pendingAnnouncementId = mutableStateOf<String?>(null)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionOnce()
        extractAnnouncementId(intent)

        // Replace with your Google OAuth 2.0 Web Client ID from Firebase Console / Google Cloud Console
        val webClientId = getString(R.string.default_web_client_id_placeholder)

        setContent {
            val languageCode by settingsViewModel.language.collectAsState()
            val themeMode by settingsViewModel.themeMode.collectAsState()
            val deepLinkAnnouncementId by pendingAnnouncementId

            CompositionLocalProvider(LocalHostActivity provides this@MainActivity) {
                LocalizedContextWrapper(languageCode = languageCode) {
                    LlistAppTheme(themeMode = themeMode) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            val navController = rememberNavController()
                            AppNavHost(
                                navController = navController,
                                authViewModel = authViewModel,
                                listViewModel = listViewModel,
                                settingsViewModel = settingsViewModel,
                                announcementViewModel = announcementViewModel,
                                pendingAnnouncementId = deepLinkAnnouncementId,
                                onAnnouncementDeepLinkConsumed = { pendingAnnouncementId.value = null },
                                webClientId = webClientId
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractAnnouncementId(intent)
    }

    private fun extractAnnouncementId(intent: Intent?) {
        val id = intent?.getStringExtra(NotificationHelper.EXTRA_ANNOUNCEMENT_ID)
        if (!id.isNullOrBlank()) {
            pendingAnnouncementId.value = id
        }
    }

    private fun requestNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                return
            }

            lifecycleScope.launch {
                val prefs = UserPreferencesRepository(applicationContext)
                val alreadyRequested = prefs.notificationPermissionRequestedFlow.first()
                if (!alreadyRequested) {
                    prefs.setNotificationPermissionRequested(true)
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }
}

val LocalHostActivity = staticCompositionLocalOf<Activity?> { null }

@Composable
fun LocalizedContextWrapper(
    languageCode: String,
    content: @Composable () -> Unit
) {
    val currentContext = LocalContext.current
    val localizedContext = remember(languageCode, currentContext) {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)
        val config = currentContext.resources.configuration
        config.setLocale(locale)
        currentContext.createConfigurationContext(config)
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        content = content
    )
}
