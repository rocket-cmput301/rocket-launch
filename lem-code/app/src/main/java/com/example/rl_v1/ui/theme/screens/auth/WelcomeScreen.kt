package com.example.rl_v1.ui.theme.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.rl_v1.model.SharedPrefsDeviceIdProvider
import com.example.rl_v1.model.UserStatus
import com.example.rl_v1.repository.FirestoreUserRepository
import com.example.rl_v1.ui.theme.components.LargeButtonPrimary
import com.example.rl_v1.ui.theme.theme.Forest
import com.example.rl_v1.ui.theme.theme.GreyGreen
import com.example.rl_v1.ui.theme.theme.Rlv1Theme
import com.example.rl_v1.ui.theme.viewmodel.ensureFirebaseSession
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * Entry welcome screen with a single "Get Started" action that checks whether
 * the current device has an existing Firestore user profile without creating one prematurely.
 */
@Composable
fun WelcomeScreen(
    onNeedsRegistration: () -> Unit,
    onAccountDeactivated: () -> Unit,
    onAccountRemoved: () -> Unit = onAccountDeactivated,
    onAuthenticated: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val deviceIdProvider = remember { SharedPrefsDeviceIdProvider(context) }
    val userRepo = remember { FirestoreUserRepository() }

    var isChecking by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun handleGetStarted() {
        if (isChecking) return
        coroutineScope.launch {
            isChecking = true
            errorMessage = null
            try {
                ensureFirebaseSession()
                val userId = deviceIdProvider.getDeviceId()
                val result = userRepo.findExistingUser(userId)

                result.onSuccess { existingProfile ->
                    when {
                        existingProfile == null -> onNeedsRegistration()
                        existingProfile.status == UserStatus.DELETED -> onAccountDeactivated()
                        existingProfile.status == UserStatus.REMOVED -> onAccountRemoved()
                        else -> onAuthenticated()
                    }
                }.onFailure { throwable ->
                    errorMessage = throwable.localizedMessage ?: "Failed to check account status."
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Failed to initialize session."
            } finally {
                isChecking = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = "Welcome to Rocket Launch Campsites!",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = Forest,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Discover campsites, join lotteries, and manage your reservations.",
            style = MaterialTheme.typography.bodyLarge,
            color = GreyGreen,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (isChecking) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp,
                color = Forest
            )
        } else {
            LargeButtonPrimary(
                text = "Get Started",
                onClick = { handleGetStarted() }
            )
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun WelcomeScreenPreview() {
    Rlv1Theme(dynamicColor = false) {
        WelcomeScreen(
            onNeedsRegistration = {},
            onAccountDeactivated = {},
            onAuthenticated = {}
        )
    }
}