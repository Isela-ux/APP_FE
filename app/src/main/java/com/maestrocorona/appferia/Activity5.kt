package com.maestrocorona.appferia

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class Activity5 : ComponentActivity() {

    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val title = intent.getStringExtra("title") ?: ""
        val date = intent.getStringExtra("date") ?: ""
        val time = intent.getStringExtra("time") ?: ""
        val location = intent.getStringExtra("location") ?: ""
        val description = intent.getStringExtra("description") ?: ""
        val eventId = intent.getStringExtra("eventId") ?: ""
        val imageBase64 = intent.getStringExtra("imageBase64") ?: ""
        val currentUserEmail = intent.getStringExtra("currentUserEmail") ?: ""

        setContent {
            EventDetailScreen(
                title = title,
                date = date,
                time = time,
                location = location,
                description = description,
                imageBase64 = imageBase64,
                eventId = eventId,
                currentUserEmail = currentUserEmail,
                onBack = { finish() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(
    title: String,
    date: String,
    time: String,
    location: String,
    description: String,
    imageBase64: String,
    eventId: String,
    currentUserEmail: String,
    onBack: () -> Unit
) {
    val db = FirebaseFirestore.getInstance()
    val context = LocalContext.current
    var attending by remember { mutableStateOf(false) }

    // Verificar si el usuario ya asistió
    LaunchedEffect(eventId, currentUserEmail) {
        if (currentUserEmail.isNotEmpty() && eventId.isNotEmpty()) {
            val eventRef = db.collection("eventos").document(eventId)
            eventRef.get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        val attendees = document.get("attendees") as? List<*>
                        attending = attendees?.contains(currentUserEmail) == true
                    }
                }
        }
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = { Text(title, color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { onBack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Regresar", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.smallTopAppBarColors(containerColor = Color(0xFFB71C1C))
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            val bitmap = remember(imageBase64) {
                try {
                    if (imageBase64.isNotEmpty()) {
                        val bytes = Base64.decode(imageBase64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } else null
                } catch (e: Exception) { null }
            }

            bitmap?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "Imagen del evento",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(350.dp)
                        .padding(bottom = 16.dp),
                    contentScale = ContentScale.Crop
                )
            }

            Text("📅 $date    ⏰ $time", style = MaterialTheme.typography.titleMedium, color = Color.DarkGray, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("📍 $location", style = MaterialTheme.typography.titleMedium, color = Color.Gray)

            // Botón "Ver en mapa"
            Button(
                onClick = {
                    val gmmIntentUri = Uri.parse("geo:0,0?q=${Uri.encode(location)}")
                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                    mapIntent.setPackage("com.google.android.apps.maps")
                    context.startActivity(mapIntent)
                },
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth(0.5f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D47A1))
            ) {
                Text("Ver en mapa", color = Color.White)
            }

            Spacer(Modifier.height(16.dp))
            Text(description, style = MaterialTheme.typography.bodyLarge, color = Color.Black, lineHeight = 22.sp)
            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    if (currentUserEmail.isEmpty() || eventId.isEmpty()) {
                        Toast.makeText(context, "Error: usuario o evento no válidos", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val eventRef = db.collection("eventos").document(eventId)

                    // Actualizar asistencia de manera segura
                    eventRef.update("attendees", FieldValue.arrayUnion(currentUserEmail))
                        .addOnSuccessListener {
                            attending = true
                            Toast.makeText(context, "Tu asistencia ha sido registrada ✅", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener { e ->
                            // Si falla, verificar si el campo attendees no existe y crearlo
                            eventRef.set(mapOf("attendees" to listOf(currentUserEmail)), SetOptions.merge())
                                .addOnSuccessListener {
                                    attending = true
                                    Toast.makeText(context, "Tu asistencia ha sido registrada ✅", Toast.LENGTH_SHORT).show()
                                }
                                .addOnFailureListener { ex ->
                                    Toast.makeText(context, "No se puede registrar asistencia: ${ex.message}", Toast.LENGTH_SHORT).show()
                                }
                        }
                },
                modifier = Modifier.fillMaxWidth(0.7f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20))
            ) {
                Text(if (attending) "Asistirás ✅" else "Asistir al evento", color = Color.White)
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}
