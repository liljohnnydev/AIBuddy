package com.aibuddy

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.rememberNavController
import androidx.work.WorkManager
import com.aibuddy.data.prefs.PreferenceManager
import com.aibuddy.notifications.NotificationWorker
import com.aibuddy.ui.MainViewModel
import com.aibuddy.ui.navigation.Screen
import com.aibuddy.ui.navigation.SetupNavGraph
import com.aibuddy.ui.theme.AIBuddyTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private val preferences by lazy { PreferenceManager(applicationContext) }
    private val mainViewModel: MainViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                MainViewModel(preferences) as T
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch {
            val enabled = preferences.notificationsEnabled.first()
            val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (enabled && permitted) NotificationWorker.schedule(applicationContext)
            else WorkManager.getInstance(applicationContext).cancelUniqueWork("ai_buddy_notifications")
            if (preferences.autoUpdateEnabled.first()) {
                mainViewModel.toggleAutoUpdate(true, applicationContext)
            }
        }

        setContent {
            val launchState by produceState<Pair<Boolean, String>?>(initialValue = null) {
                value = preferences.onboardingCompleted.first() to preferences.securityType.first().orEmpty()
            }
            val style by mainViewModel.genderStyle.collectAsState()
            AIBuddyTheme(style = style) {
                val navController = rememberNavController()
                launchState?.let { (completed, lock) ->
                    SetupNavGraph(
                        navController = navController,
                        startDestination = when {
                            !completed -> Screen.Onboarding.route
                            lock != "NONE" && lock.isNotBlank() -> Screen.Lock.route
                            else -> Screen.Home.route
                        },
                        viewModel = mainViewModel
                    )
                }
            }
        }
    }
}
