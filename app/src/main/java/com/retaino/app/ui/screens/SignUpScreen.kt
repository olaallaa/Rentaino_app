package com.retaino.app.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.retaino.app.ui.components.PrimaryButton
import com.retaino.app.ui.components.RetainoTextField

@Composable
fun SignUpScreen(
    onSignUp: (name: String, email: String, password: String) -> Unit,
    onBack: () -> Unit,
    onGoToLogin: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "Create account",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Start your learning journey with Retaino.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))

        RetainoTextField(name, { name = it; error = null }, "Name", leadingIcon = Icons.Filled.Person)
        Spacer(Modifier.height(12.dp))
        RetainoTextField(
            email, { email = it; error = null }, "Email address",
            leadingIcon = Icons.Filled.Email, keyboardType = KeyboardType.Email
        )
        Spacer(Modifier.height(12.dp))
        RetainoTextField(
            password, { password = it; error = null }, "Password (min. 6 characters)",
            leadingIcon = Icons.Filled.Lock, isPassword = true
        )
        Spacer(Modifier.height(12.dp))
        RetainoTextField(
            confirm, { confirm = it; error = null }, "Confirm password",
            leadingIcon = Icons.Filled.Lock, isPassword = true, imeAction = ImeAction.Done
        )
        Spacer(Modifier.height(8.dp))

        if (error != null) {
            Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(8.dp))
        PrimaryButton("Sign Up", onClick = {
            when {
                name.isBlank() -> error = "Please enter your name."
                !email.contains("@") || !email.contains(".") -> error = "Enter a valid email address."
                password.length < 6 -> error = "Password must be at least 6 characters."
                password != confirm -> error = "Passwords do not match."
                else -> onSignUp(name, email, password)
            }
        })

        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Already have an account?", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onGoToLogin) { Text("Log in", fontWeight = FontWeight.SemiBold) }
        }
    }
}
