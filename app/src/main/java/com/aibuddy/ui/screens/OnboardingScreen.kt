package com.aibuddy.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingScreen(onFinished: (name: String, security: String, securityVal: String, question: String, answer: String, swearing: String, style: String, mode: String) -> Unit) {
    var step by remember { mutableIntStateOf(1) }
    var userName by remember { mutableStateOf("") }
    var securityType by remember { mutableStateOf("NONE") }
    var securityValue by remember { mutableStateOf("") }
    var recoveryQuestion by remember { mutableStateOf("What is your favorite pet's name?") }
    var recoveryAnswer by remember { mutableStateOf("") }
    var swearingPref by remember { mutableStateOf("CLEAN") }
    var stylePref by remember { mutableStateOf("NEUTRAL") }
    var modePref by remember { mutableStateOf("HELPER") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedContent(targetState = step, label = "OnboardingStep") { targetStep ->
                when (targetStep) {
                    1 -> WelcomeStep(onNext = { step = 2 })
                    2 -> SecurityStep(
                        onSelected = { type, value ->
                            securityType = type
                            securityValue = value
                            if (type == "NONE" || type == "BIOMETRIC") step = 4 else step = 3
                        }
                    )
                    3 -> RecoveryStep(
                        question = recoveryQuestion,
                        onQuestionChange = { recoveryQuestion = it },
                        onAnswerChange = { recoveryAnswer = it },
                        onNext = { step = 4 }
                    )
                    4 -> SwearingStep(onSelected = { swearingPref = it; step = 5 })
                    5 -> NameStep(name = userName, onNameChange = { userName = it }, onNext = { step = 6 })
                    6 -> StyleStep(onSelected = { stylePref = it; step = 7 })
                    7 -> ModeStep(onSelected = { modePref = it; onFinished(userName, securityType, securityValue, recoveryQuestion, recoveryAnswer, swearingPref, stylePref, modePref) })
                }
            }
        }
    }
}

@Composable
fun RecoveryStep(question: String, onQuestionChange: (String) -> Unit, onAnswerChange: (String) -> Unit, onNext: () -> Unit) {
    var answer by remember { mutableStateOf("") }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Recovery Question", style = MaterialTheme.typography.headlineMedium)
        Text("In case you forget your lock code.", style = MaterialTheme.typography.bodySmall)
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = question,
            onValueChange = onQuestionChange,
            label = { Text("Question") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = answer,
            onValueChange = { answer = it; onAnswerChange(it) },
            label = { Text("Answer") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onNext, enabled = answer.isNotBlank()) {
            Text("Set Recovery")
        }
    }
}

@Composable
fun WelcomeStep(onNext: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Welcome 🤍", style = MaterialTheme.typography.displayMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Text("I’m here for you.", style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(32.dp))
        Button(onClick = onNext) {
            Text("Continue")
        }
    }
}

@Composable
fun SecurityStep(onSelected: (String, String) -> Unit) {
    var currentSubStep by remember { mutableStateOf("SELECTION") }
    var securityType by remember { mutableStateOf("NONE") }
    var inputValue by remember { mutableStateOf("") }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (currentSubStep == "SELECTION") {
            Text("Secure your space?", textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { onSelected("NONE", "") }, modifier = Modifier.fillMaxWidth()) { Text("No Lock") }
            OutlinedButton(onClick = { securityType = "PIN"; currentSubStep = "INPUT" }, modifier = Modifier.fillMaxWidth()) { Text("PIN Code") }
            OutlinedButton(onClick = { securityType = "PASSWORD"; currentSubStep = "INPUT" }, modifier = Modifier.fillMaxWidth()) { Text("Password") }
            OutlinedButton(onClick = { onSelected("BIOMETRIC", "") }, modifier = Modifier.fillMaxWidth()) { Text("Fingerprint") }
        } else {
            Text("Set your ${securityType.lowercase()}", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = inputValue,
                onValueChange = { inputValue = it },
                label = { Text(securityType) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (securityType == "PIN") KeyboardType.Number else KeyboardType.Password
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { onSelected(securityType, inputValue) },
                enabled = inputValue.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Confirm")
            }
        }
    }
}

@Composable
fun SwearingStep(onSelected: (String) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Swearing preference?", textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = { onSelected("CLEAN") }, modifier = Modifier.fillMaxWidth()) { Text("Clean Only") }
        OutlinedButton(onClick = { onSelected("MILD") }, modifier = Modifier.fillMaxWidth()) { Text("Mild Swearing") }
        OutlinedButton(onClick = { onSelected("MIRROR") }, modifier = Modifier.fillMaxWidth()) { Text("Mirror My Tone") }
    }
}

@Composable
fun NameStep(name: String, onNameChange: (String) -> Unit, onNext: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("What should I call you?", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Your name") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(onClick = onNext, enabled = name.isNotBlank()) {
            Text("That's me")
        }
    }
}

@Composable
fun StyleStep(onSelected: (String) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Choose your style.", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(32.dp))
        Button(onClick = { onSelected("GIRL") }, modifier = Modifier.fillMaxWidth()) { Text("Girl (Pink Soft)") }
        Button(onClick = { onSelected("BOY") }, modifier = Modifier.fillMaxWidth()) { Text("Boy (Blue Modern)") }
        Button(onClick = { onSelected("NEUTRAL") }, modifier = Modifier.fillMaxWidth()) { Text("Neutral (Balanced)") }
    }
}

@Composable
fun ModeStep(onSelected: (String) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Choose your mode.", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(32.dp))
        Button(onClick = { onSelected("HELPER") }, modifier = Modifier.fillMaxWidth()) { Text("AI Helper Mode") }
        OutlinedButton(onClick = { onSelected("QUESTIONS") }, modifier = Modifier.fillMaxWidth()) { Text("Questions Mode") }
    }
}
