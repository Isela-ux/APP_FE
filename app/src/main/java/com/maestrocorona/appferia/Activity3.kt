package com.maestrocorona.appferia

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
// VALIDACION
class Activity3 : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RegisterScreen(
                onGoToLogin = {
                    // Ir a Activity4 (login)
                    val intent = Intent(this, Activity4::class.java)
                    startActivity(intent)
                },
                onRegister = { name, email, password ->
                    // --- Lógica simple para asignar rol ---
                    val role = if (email == "admin@parroquia.com" && password == "admin123") "admin" else "user"

                    // --- Guardar usuario en SharedPreferences (ejemplo simple) ---
                    val prefs = getSharedPreferences("app_users", MODE_PRIVATE)
                    // guardamos con clave "user_<email>" el string "name|password|role"
                    prefs.edit().putString("user_$email", "$name|$password|$role").apply()

                    // --- Redirigir según rol ---
                    val next = if (role == "admin") Intent(this, ActivityAdmin::class.java)
                    else Intent(this, Activity2::class.java)
                    startActivity(next)
                    finish() // opcional: evita volver atrás al registro
                }
            )
        }
    }
}

@Composable
fun RegisterScreen(
    onGoToLogin: () -> Unit,
    onRegister: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Registro de usuario",
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = FontFamily.SansSerif,
            color = Color(0xFF3E1F7B)
        )
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre completo") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Correo electrónico") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Contraseña") }, modifier = Modifier.fillMaxWidth(), visualTransformation = PasswordVisualTransformation())
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(value = confirmPassword, onValueChange = { confirmPassword = it }, label = { Text("Confirmar contraseña") }, modifier = Modifier.fillMaxWidth(), visualTransformation = PasswordVisualTransformation())
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                // ----- Validaciones básicas -----
                if (name.isBlank() || email.isBlank() || password.isBlank() || confirmPassword.isBlank()) {
                    Toast.makeText(context, "Completa todos los campos", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                if (password != confirmPassword) {
                    Toast.makeText(context, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                // Si pasa validación llamamos al callback que guarda y redirige
                onRegister(name.trim(), email.trim(), password)
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6650a4))
        ) {
            Text("Registrarse")
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = { onGoToLogin() }, modifier = Modifier.fillMaxWidth()) {
            Text("¿Ya tienes cuenta? Inicia sesión")
        }
    }
}
