package com.example.rl_v1.ui.theme.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.rl_v1.model.SharedPrefsDeviceIdProvider
import com.example.rl_v1.model.UserProfile
import com.example.rl_v1.model.UserRole
import com.example.rl_v1.model.UserStatus
import com.example.rl_v1.repository.FirestoreUserRepository
import com.example.rl_v1.ui.theme.components.AppInputTextField
import com.example.rl_v1.ui.theme.components.FieldError
import com.example.rl_v1.ui.theme.components.LargeButtonPrimary
import com.example.rl_v1.ui.theme.theme.Cream
import com.example.rl_v1.ui.theme.theme.Forest
import com.example.rl_v1.ui.theme.theme.GreyGreen
import com.example.rl_v1.ui.theme.theme.Rlv1Theme
import com.example.rl_v1.ui.theme.viewmodel.ensureFirebaseSession
import kotlinx.coroutines.launch

/**
 * Displays initial registration inputs and persists a new [UserProfile] in Firestore
 * only when the user completes registration.
 */
@Composable
fun RegistrationScreen(
    onRegistrationComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val deviceIdProvider = remember { SharedPrefsDeviceIdProvider(context) }
    val userRepo = remember { FirestoreUserRepository() }

    val generatedUserId = remember { deviceIdProvider.getDeviceId() }

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val nameError = if (submitted) AuthValidation.nameError(name) else null
    val emailError = if (submitted) AuthValidation.emailError(email) else null

    fun submitRegistration() {
        submitted = true
        val trimmedName = name.trim()
        val trimmedEmail = email.trim()
        val trimmedPhone = phone.trim()

        if (AuthValidation.nameError(name) != null || AuthValidation.emailError(trimmedEmail) != null) {
            return
        }

        val newProfile = UserProfile(
            userId = generatedUserId,
            name = trimmedName,
            email = trimmedEmail,
            phone = trimmedPhone,
            role = listOf(UserRole.ENTRANT),
            notificationsEnabled = true,
            status = UserStatus.ACTIVE
        )

        coroutineScope.launch {
            isSubmitting = true
            errorMessage = null
            try {
                ensureFirebaseSession()
                val createResult = userRepo.createUserProfile(newProfile)
                createResult.onSuccess {
                    onRegistrationComplete()
                }.onFailure { throwable ->
                    errorMessage = throwable.localizedMessage ?: "Failed to complete registration."
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Registration failed."
            } finally {
                isSubmitting = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(24.dp))

        Text(
            text = "Complete registration",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = Forest
        )

        Text(
            text = "Finish setting up your profile to browse campsites and join lotteries.",
            style = MaterialTheme.typography.bodyLarge,
            color = GreyGreen
        )

        Spacer(Modifier.height(8.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Cream),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Generated User ID",
                    style = MaterialTheme.typography.labelMedium,
                    color = GreyGreen
                )
                Text(
                    text = generatedUserId,
                    style = MaterialTheme.typography.bodySmall,
                    color = Forest
                )
            }
        }

        Column {
            AppInputTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMessage = null
                },
                label = "Name",
                placeholder = "Your full name",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )
            FieldError(nameError)
        }

        Column {
            AppInputTextField(
                value = email,
                onValueChange = {
                    email = it
                    errorMessage = null
                },
                label = "Email",
                placeholder = "you@example.com",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            FieldError(emailError)
        }

        AppInputTextField(
            value = phone,
            onValueChange = {
                phone = it
                errorMessage = null
            },
            label = "Phone (Optional)",
            placeholder = "Your phone number",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (isSubmitting) {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(28.dp)
                    .align(Alignment.CenterHorizontally),
                strokeWidth = 2.5.dp,
                color = Forest
            )
        } else {
            LargeButtonPrimary(
                text = "Complete registration",
                onClick = { submitRegistration() }
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun RegistrationScreenPreview() {
    Rlv1Theme(dynamicColor = false) {
        RegistrationScreen(onRegistrationComplete = {})
    }
}