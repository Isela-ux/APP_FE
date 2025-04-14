package com.maestrocorona.appferia

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {

    private val adminCorreo = "parroquia_19@outlook.es"
    private val adminPassword = "parroquiaCunduacan"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val savedRole = prefs.getString("role", null)

        // ✅ Si ya hay sesión iniciada, mandar directo sin pedir login
        if (savedRole == "admin") {
            startActivity(Intent(this, ActivityAdmin::class.java))
            finish()
            return
        } else if (savedRole == "user") {
            startActivity(Intent(this, Activity2::class.java).apply {
                putExtra("role", "user")
            })
            finish()
            return
        }

        setContent {
            var correo by remember { mutableStateOf("") }
            var password by remember { mutableStateOf("") }

            WelcomeScreen(
                correo = correo,
                password = password,
                onCorreoChange = { correo = it },
                onPasswordChange = { password = it },
                onViewEvents = {
                    startActivity(Intent(this, Activity2::class.java).apply {
                        putExtra("role", "guest")
                    })
                },
                onRegisterOrLogin = {
                    if (correo.isBlank()) {
                        Toast.makeText(this, "Por favor ingresa tu correo", Toast.LENGTH_SHORT).show()
                        return@WelcomeScreen
                    }

                    val editor = prefs.edit()
                    val db = FirebaseFirestore.getInstance()

                    // 🔐 Admin local
                    if (correo == adminCorreo && password == adminPassword) {
                        editor.putString("role", "admin")
                        editor.putString("correo", correo)
                        editor.apply()
                        startActivity(Intent(this, ActivityAdmin::class.java))
                        finish()
                        return@WelcomeScreen
                    }

                    // 👤 Usuario normal: verificar o registrar en Firestore
                    db.collection("usuarios")
                        .document(correo) // usamos correo como ID
                        .get()
                        .addOnSuccessListener { doc ->
                            if (doc.exists()) {
                                val storedPassword = doc.getString("password") ?: ""
                                if (storedPassword == password) {
                                    editor.putString("role", "user")
                                    editor.putString("correo", correo)
                                    editor.apply()
                                    startActivity(Intent(this, Activity2::class.java).apply {
                                        putExtra("role", "user")
                                    })
                                    finish()
                                } else {
                                    Toast.makeText(this, "Contraseña incorrecta", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                // Registrar nuevo usuario
                                val data = hashMapOf("password" to password)
                                db.collection("usuarios").document(correo).set(data)
                                    .addOnSuccessListener {
                                        editor.putString("role", "user")
                                        editor.putString("correo", correo)
                                        editor.apply()
                                        startActivity(Intent(this, Activity2::class.java).apply {
                                            putExtra("role", "user")
                                        })
                                        finish()
                                    }
                                    .addOnFailureListener {
                                        Toast.makeText(this, "Error al registrar usuario", Toast.LENGTH_SHORT).show()
                                    }
                            }
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Error de conexión: ${it.message}", Toast.LENGTH_SHORT).show()
                        }
                }
            )
        }
    }
}

@Composable
fun WelcomeScreen(
    correo: String,
    password: String,
    onCorreoChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onViewEvents: () -> Unit,
    onRegisterOrLogin: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.logoparroquia),
            contentDescription = "Fondo decorativo",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .background(Color(0xCCFFFFFF), RoundedCornerShape(16.dp))
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OutlinedTextField(
                    value = correo,
                    onValueChange = onCorreoChange,
                    label = { Text("Correo") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = { Text("Contraseña") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )

                Button(
                    onClick = onRegisterOrLogin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A237E))
                ) {
                    Text("Registrarse / Iniciar sesión", color = Color.White)
                }
            }

            Button(
                onClick = onViewEvents,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 32.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)
            ) {
                Text("Ver eventos como invitado", color = Color.White)
            }
        }
    }
}
