package com.retaino.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.retaino.app.ui.components.PrimaryButton
import com.retaino.app.ui.components.RetainoTextField
import com.retaino.app.ui.components.SecondaryButton

@Composable
fun LoginScreen(
    onLogin: (email: String, password: String, onResult: (String?) -> Unit) -> Unit,
    onGoToSignUp: () -> Unit
) {
    val context = LocalContext.current
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Spacer(Modifier.height(48.dp))
        Text(
            "Welcome back!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Log in to continue your journey with Retaino.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(28.dp))

        RetainoTextField(
            value = email,
            onValueChange = { email = it; error = null },
            placeholder = "Email address",
            leadingIcon = Icons.Filled.Email,
            keyboardType = KeyboardType.Email
        )
        Spacer(Modifier.height(12.dp))
        RetainoTextField(
            value = password,
            onValueChange = { password = it; error = null },
            placeholder = "Password",
            leadingIcon = Icons.Filled.Lock,
            isPassword = true,
            imeAction = ImeAction.Done
        )

        TextButton(
            onClick = {
                Toast.makeText(
                    context,
                    "Password reset needs an online account service. Not available in the offline version.",
                    Toast.LENGTH_LONG
                ).show()
            },
            modifier = Modifier.align(Alignment.End)
        ) { Text("Forgot password?") }

        if (error != null) {
            Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
        }

        PrimaryButton(
            text = if (busy) "Logging in..." else "Log In",
            enabled = !busy,
            onClick = {
                when {
                    !email.contains("@") -> error = "Enter a valid email address."
                    password.isEmpty() -> error = "Enter your password."
                    else -> {
                        busy = true
                        onLogin(email, password) { err ->
                            busy = false
                            error = err
                        }
                    }
                }
            }
        )

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HorizontalDivider(Modifier.weight(1f))
            Text("or", color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))

        SecondaryButton(
            text = "Continue with Google",
            icon = Icons.Filled.AccountCircle,
            onClick = {
                Toast.makeText(
                    context,
                    "Google sign-in needs Firebase/Google setup. See README.",
                    Toast.LENGTH_LONG
                ).show()
            }
        )

        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Don't have an account?", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onGoToSignUp) { Text("Sign up", fontWeight = FontWeight.SemiBold) }
        }
    }
}
