package org.sorokina.project.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.sorokina.project.component.RootComponentImpl

@Composable
fun LoginScreen(root: RootComponentImpl) {
    var login by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 400.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Расписание ВГТУ", style = MaterialTheme.typography.headlineMedium)
            Text("Вход для преподавателя", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = login, onValueChange = { login = it }, singleLine = true,
                label = { Text("Логин") }, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password, onValueChange = { password = it }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                label = { Text("Пароль") }, modifier = Modifier.fillMaxWidth()
            )
            root.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = { root.login(login, password) },
                enabled = !root.busy && login.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (root.busy) "Вход…" else "Войти") }
        }
    }
}
