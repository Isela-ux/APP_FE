package com.maestrocorona.appferia

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore

class Activity2 : ComponentActivity() {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val role = intent.getStringExtra("role") ?: "guest" // "user", "admin" o "guest"
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val currentUserEmail = prefs.getString("correo", "") ?: ""

        setContent {
            EventsScreen(role = role, currentUserEmail = currentUserEmail)
        }
    }
}

data class Event(
    val id: String, // 🔹 ID del documento en Firestore
    val title: String,
    val date: String,
    val time: String,
    val location: String,
    val description: String,
    val imageBase64: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(
    role: String,
    currentUserEmail: String
) {
    var events by remember { mutableStateOf(listOf<Event>()) }
    val db = FirebaseFirestore.getInstance()
    val context = LocalContext.current
    val activity = context as? ComponentActivity

    // Cargar eventos desde Firestore
    LaunchedEffect(Unit) {
        db.collection("eventos")
            .get()
            .addOnSuccessListener { snapshot ->
                events = snapshot.documents.map { doc ->
                    Event(
                        id = doc.id, // 🔹 asignar id del documento
                        title = doc.getString("title") ?: "",
                        date = doc.getString("date") ?: "",
                        time = doc.getString("time") ?: "",
                        location = doc.getString("location") ?: "",
                        description = doc.getString("description") ?: "",
                        imageBase64 = doc.getString("imageUri").orEmpty()
                    )
                }
            }
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = {
                    Text(
                        text = when (role) {
                            "user" -> "Eventos próximos"
                            "admin" -> "Eventos (Administrador)"
                            else -> "Eventos"
                        }
                    )
                },
                colors = TopAppBarDefaults.smallTopAppBarColors(containerColor = Color(0xFF8B0000))
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(events) { event ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .clickable {
                                val intent = Intent(context, Activity5::class.java).apply {
                                    putExtra("title", event.title)
                                    putExtra("date", event.date)
                                    putExtra("time", event.time)
                                    putExtra("location", event.location)
                                    putExtra("description", event.description)
                                    putExtra("imageBase64", event.imageBase64)
                                    putExtra("eventId", event.id) // 🔹 enviar id
                                    putExtra("currentUserEmail", currentUserEmail) // 🔹 enviar correo
                                }
                                context.startActivity(intent)
                            },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F3F3))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(event.title, style = MaterialTheme.typography.headlineSmall)
                            Text("${event.date} - ${event.time}", style = MaterialTheme.typography.bodyMedium)
                            Text(event.location, style = MaterialTheme.typography.bodySmall)

                            if (event.imageBase64.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                val bytes = Base64.decode(event.imageBase64, Base64.DEFAULT)
                                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Imagen del evento",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            }

            // Botón de cerrar sesión
            if (role == "user" || role == "admin") {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        val prefs = context.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
                        prefs.edit().clear().apply()

                        val intent = Intent(context, MainActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        context.startActivity(intent)

                        activity?.finish()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Cerrar sesión", color = Color.White)
                }
            }
        }
    }
}
