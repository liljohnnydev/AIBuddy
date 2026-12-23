package com.aibuddy.ui.navigation

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.aibuddy.data.local.AppDatabase
import com.aibuddy.data.repository.ChatRepository
import com.aibuddy.ui.MainViewModel
import com.aibuddy.ui.chat.ChatViewModel
import com.aibuddy.ui.chat.ChatViewModelFactory
import com.aibuddy.ui.screens.*

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")
    object Home : Screen("home")
    object Chat : Screen("chat")
    object Diary : Screen("diary")
    object Settings : Screen("settings")
    object Lock : Screen("lock")
    object Moments : Screen("moments")
    object Legal : Screen("legal")
}

@Composable
fun SetupNavGraph(
    navController: NavHostController,
    startDestination: String,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val database = AppDatabase.getDatabase(context)
    val chatRepository = ChatRepository(database.chatDao())
    val userName by viewModel.userName.collectAsState()
    val securityType by viewModel.securityType.collectAsState()
    val securityValue by viewModel.securityValue.collectAsState()
    val recoveryQuestion by viewModel.securityQuestion.collectAsState()
    val recoveryAnswer by viewModel.securityAnswer.collectAsState()
    val swearingPreference by viewModel.swearingPreference.collectAsState()
    val aiType by viewModel.aiType.collectAsState()
    val onlineModelName by viewModel.onlineModelName.collectAsState()
    val geminiApiKey by viewModel.geminiApiKey.collectAsState()
    val customCommands by viewModel.customCommands.collectAsState()

    var isUnlocked by remember { mutableStateOf(false) }

    NavHost(
        navController = navController,
        startDestination = if (securityType != "NONE" && !isUnlocked && startDestination == Screen.Home.route) Screen.Lock.route else startDestination
    ) {
        composable(route = Screen.Lock.route) {
            LockScreen(
                securityType = securityType,
                expectedValue = securityValue,
                recoveryQuestion = recoveryQuestion,
                recoveryAnswer = recoveryAnswer,
                onUnlocked = {
                    isUnlocked = true
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Lock.route) { inclusive = true }
                    }
                }
            )
        }
        composable(route = Screen.Onboarding.route) {
            OnboardingScreen(
                onFinished = { name, security, securityVal, question, answer, swearing, style, mode ->
                    viewModel.saveUserName(name)
                    viewModel.saveSecurity(security, securityVal, question, answer)
                    viewModel.saveSwearingPreference(swearing)
                    viewModel.saveGenderStyle(style)
                    viewModel.saveSupportMode(mode)
                    viewModel.completeOnboarding()
                    isUnlocked = true
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }
        composable(route = Screen.Home.route) {
            HomeScreen(
                viewModel = viewModel,
                onNavigateToChat = { navController.navigate(Screen.Chat.route) },
                onNavigateToDiary = { navController.navigate(Screen.Diary.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                onNavigateToMoments = { navController.navigate(Screen.Moments.route) }
            )
        }
        composable(route = Screen.Chat.route) {
            val chatViewModel: ChatViewModel = viewModel(
                factory = ChatViewModelFactory(chatRepository, userName, swearingPreference, aiType, onlineModelName, geminiApiKey, customCommands)
            )
            ChatScreen(
                viewModel = chatViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(route = Screen.Diary.route) {
            DiaryScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable(route = Screen.Moments.route) {
            MomentsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(route = Screen.Settings.route) {
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToLegal = { navController.navigate(Screen.Legal.route) },
                onRestartOnboarding = {
                    isUnlocked = false
                    navController.navigate(Screen.Onboarding.route) {
                        popUpTo(0)
                    }
                }
            )
        }
        composable(route = Screen.Legal.route) {
            LegalScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}
