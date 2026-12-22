package com.aibuddy

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import com.aibuddy.data.prefs.PreferenceManager
import com.aibuddy.notifications.NotificationWorker
import com.aibuddy.ui.MainViewModel
import com.aibuddy.ui.navigation.Screen
import com.aibuddy.ui.navigation.SetupNavGraph
import com.aibuddy.ui.theme.AIBuddyTheme
import com.aibuddy.util.CrashHandler

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Permission granted, schedule notifications
            NotificationWorker.schedule(applicationContext)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Crash Handler
        CrashHandler.initialize(applicationContext)

        enableEdgeToEdge()

        val preferenceManager = PreferenceManager(applicationContext)
        val viewModel = MainViewModel(preferenceManager)

        checkAndRequestNotificationPermission()

        setContent {
            val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()
            val genderStyle by viewModel.genderStyle.collectAsState()

            // Check for previous crash
            val crashInfo = remember { CrashHandler.getLatestCrash(applicationContext) }
            var showCrashDialog by remember { mutableStateOf(crashInfo != null) }

            AIBuddyTheme(style = genderStyle) {
                val navController = rememberNavController()
                val startDestination = if (onboardingCompleted) Screen.Home.route else Screen.Onboarding.route

                if (showCrashDialog && crashInfo != null) {
                    AlertDialog(
                        onDismissRequest = {
                            showCrashDialog = false
                            CrashHandler.clearCrash(applicationContext)
                        },
                        title = { Text("App Recovered from Crash") },
                        text = { Text("The app closed unexpectedly last time. Here is why:\n\n${crashInfo.take(500)}...") },
                        confirmButton = {
                            TextButton(onClick = {
                                showCrashDialog = false
                                CrashHandler.clearCrash(applicationContext)
                            }) {
                                Text("Dismiss")
                            }
                        }
                    )
                }

                SetupNavGraph(
                    navController = navController,
                    startDestination = startDestination,
                    viewModel = viewModel
                )
            }
        }
    }

    private fun checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    NotificationWorker.schedule(applicationContext)
                }
                else -> {
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        } else {
            // No runtime permission needed for older versions
            NotificationWorker.schedule(applicationContext)
        }
    }
}
