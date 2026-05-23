package com.example.nobelclient.presentation.login

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.nobelclient.domain.LoginUseCase
import com.example.nobelclient.presentation.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    loginUseCase: LoginUseCase,
    onLoggedIn: () -> Unit,
    vm: LoginViewModel = viewModel(factory = LoginViewModel.Factory(loginUseCase))
) {
    val state by vm.state.collectAsState()
    var username by rememberSaveable { mutableStateOf("alice") }
    var password by rememberSaveable { mutableStateOf("alice123") }

    LaunchedEffect(state) {
        if (state is UiState.Success<*>) {
            vm.reset()
            onLoggedIn()
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Вход") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Nobel API клиент (Task 6)", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Логин по умолчанию: alice / alice123 или admin / admin123",
                style = MaterialTheme.typography.bodySmall
            )

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Логин") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Пароль") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { vm.login(username, password) },
                enabled = state !is UiState.Loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state is UiState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Войти")
                }
            }

            val msg = (state as? UiState.Error)?.message
            if (msg != null) {
                Text(msg, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
