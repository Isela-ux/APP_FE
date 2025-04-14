package com.maestrocorona.appferia

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import android.graphics.BitmapFactory
import java.io.InputStream
import java.util.*

class ActivityAdmin : ComponentActivity() {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AdminScreen(db)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(db: FirebaseFirestore) {
    val context = LocalContext.current
    val activity = context as? Activity

    var events by remember { mutableStateOf(listOf<EventAdmin>()) }
    var showDialog by remember { mutableStateOf(false) }

    // Campos del formulario
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var editingEventId by remember { mutableStateOf<String?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? -> imageUri = uri }

    // Escuchar eventos en tiempo real
    LaunchedEffect(Unit) {
        db.collection("eventos").addSnapshotListener { snapshot, _ ->
            events = snapshot?.documents?.map { doc ->
                EventAdmin(
                    id = doc.id,
                    title = doc.getString("title") ?: "",
                    date = doc.getString("date") ?: "",
                    time = doc.getString("time") ?: "",
                    location = doc.getString("location") ?: "",
                    description = doc.getString("description") ?: "",
                    imageBase64 = doc.getString("imageUri").orEmpty(),
                    attendees = doc.get("attendees") as? List<String> ?: emptyList()
                )
            } ?: emptyList()
        }
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = { Text("Panel de administrador") },
                actions = {
                    Button(
                        onClick = {
                            val prefs = context.getSharedPreferences(
                                "app_prefs",
                                android.content.Context.MODE_PRIVATE
                            )
                            prefs.edit().clear().apply()
                            val intent = Intent(context, MainActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            context.startActivity(intent)
                            activity?.finish()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                    ) { Text("Salir", color = Color.White) }
                },
                colors = TopAppBarDefaults.smallTopAppBarColors(containerColor = Color(0xFF6650a4))
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                // Limpiar campos para crear nuevo evento
                title = ""
                date = ""
                time = ""
                location = ""
                description = ""
                imageUri = null
                editingEventId = null
                showDialog = true
            }) {
                Icon(Icons.Default.Add, contentDescription = "Crear evento")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                items(events) { event ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .clickable {
                                // Abrir diálogo para editar o eliminar
                                title = event.title
                                date = event.date
                                time = event.time
                                location = event.location
                                description = event.description
                                imageUri = null
                                editingEventId = event.id
                                showDialog = true
                            },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F3F3))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(event.title, style = MaterialTheme.typography.titleLarge)
                            Text("${event.date} - ${event.time}", style = MaterialTheme.typography.bodyMedium)
                            Text(event.location, style = MaterialTheme.typography.bodySmall)

                            if (event.imageBase64.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                val bytes = Base64.decode(event.imageBase64, Base64.DEFAULT)
                                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Imagen del evento",
                                    modifier = Modifier.fillMaxWidth().height(180.dp),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            }

                            Spacer(Modifier.height(8.dp))
                            Text("Asistentes: ${event.attendees.size}", style = MaterialTheme.typography.bodyMedium)

                            // Botón para ver lista de asistentes
                            Button(
                                onClick = {
                                    val attendeeList = event.attendees.joinToString("\n")
                                    Toast.makeText(
                                        context,
                                        if (attendeeList.isEmpty()) "No hay asistentes aún" else attendeeList,
                                        Toast.LENGTH_LONG
                                    ).show()
                                },
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                Text("Ver asistentes")
                            }
                        }
                    }
                }
            }

            // Dialogo de creación/edición
            if (showDialog) {
                AlertDialog(
                    onDismissRequest = { showDialog = false },
                    title = { Text(if (editingEventId == null) "Crear nuevo evento" else "Editar evento") },
                    text = {
                        Column {
                            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") })
                            Spacer(Modifier.height(8.dp))

                            // Fecha
                            Button(onClick = {
                                val calendar = Calendar.getInstance()
                                DatePickerDialog(context, { _, y, m, d ->
                                    date = "$d/${m + 1}/$y"
                                }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
                            }) { Text(if (date.isEmpty()) "Seleccionar fecha" else date) }

                            Spacer(Modifier.height(8.dp))

                            // Hora
                            Button(onClick = {
                                val calendar = Calendar.getInstance()
                                TimePickerDialog(context, { _, h, min ->
                                    time = String.format("%02d:%02d", h, min)
                                }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
                            }) { Text(if (time.isEmpty()) "Seleccionar hora" else time) }

                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Ubicación") })
                            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción") })

                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { launcher.launch("image/*") }) {
                                Icon(Icons.Default.Photo, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Seleccionar imagen")
                            }

                            imageUri?.let {
                                Spacer(Modifier.height(8.dp))
                                val inputStream: InputStream? = context.contentResolver.openInputStream(it)
                                val bytes = inputStream?.readBytes()
                                inputStream?.close()
                                if (bytes != null) {
                                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = "Imagen seleccionada",
                                        modifier = Modifier.fillMaxWidth().height(120.dp),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            if (title.isBlank() || date.isBlank() || time.isBlank() || location.isBlank() || description.isBlank()) {
                                Toast.makeText(context, "Completa todos los campos", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            val imageBase64Str = imageUri?.let { uri ->
                                val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                                val bytes = inputStream?.readBytes()
                                inputStream?.close()
                                if (bytes != null) Base64.encodeToString(bytes, Base64.DEFAULT) else ""
                            } ?: ""

                            val data = hashMapOf(
                                "title" to title,
                                "date" to date,
                                "time" to time,
                                "location" to location,
                                "description" to description,
                                "imageUri" to if (imageBase64Str.isNotEmpty()) imageBase64Str else events.find { it.id == editingEventId }?.imageBase64.orEmpty()
                            )

                            if (editingEventId == null) {
                                db.collection("eventos").add(data).addOnSuccessListener {
                                    Toast.makeText(context, "Evento guardado", Toast.LENGTH_SHORT).show()
                                    showDialog = false
                                }
                            } else {
                                db.collection("eventos").document(editingEventId!!).set(data).addOnSuccessListener {
                                    Toast.makeText(context, "Evento actualizado", Toast.LENGTH_SHORT).show()
                                    showDialog = false
                                }
                            }

                            title = ""
                            date = ""
                            time = ""
                            location = ""
                            description = ""
                            imageUri = null
                            editingEventId = null
                        }) {
                            Text(if (editingEventId == null) "Guardar" else "Actualizar")
                        }
                    },
                    dismissButton = {
                        Row {
                            OutlinedButton(onClick = { showDialog = false }) { Text("Cancelar") }
                            if (editingEventId != null) {
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(onClick = {
                                    db.collection("eventos").document(editingEventId!!).delete().addOnSuccessListener {
                                        Toast.makeText(context, "Evento eliminado", Toast.LENGTH_SHORT).show()
                                        showDialog = false
                                        editingEventId = null
                                    }
                                }) { Text("Eliminar", color = Color.Red) }
                            }
                        }
                    }
                )
            }
        }
    }
}

data class EventAdmin(
    val id: String = "",
    val title: String,
    val date: String,
    val time: String,
    val location: String,
    val description: String,
    val imageBase64: String = "",
    val attendees: List<String> = emptyList()
)
