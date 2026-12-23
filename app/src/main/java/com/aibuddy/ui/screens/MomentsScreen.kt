package com.aibuddy.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.aibuddy.data.local.AppDatabase
import com.aibuddy.data.model.FavoriteMoment
import com.aibuddy.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomentsScreen(viewModel: MainViewModel, onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { AppDatabase.getDatabase(context).favoriteMomentDao() }
    val moments by dao.getAllMoments().collectAsState(initial = emptyList())
    var pendingFile by remember { mutableStateOf<File?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<FavoriteMoment?>(null) }
    var deleting by remember { mutableStateOf<FavoriteMoment?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun newFile(): File {
        val folder = File(context.getExternalFilesDir(null) ?: context.filesDir, "moments").apply { mkdirs() }
        return File.createTempFile("moment_", ".jpg", folder)
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) showSaveDialog = true else {
            pendingFile?.delete()
            pendingFile = null
        }
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val file = newFile()
            pendingFile = file
            camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file))
        } else Toast.makeText(context, "Camera permission is needed to take a photo", Toast.LENGTH_SHORT).show()
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                val file = newFile()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("Could not read image")
                }
                pendingFile = file
                showSaveDialog = true
            } catch (_: Exception) {
                Toast.makeText(context, "Could not import that image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    pendingFile?.takeIf { showSaveDialog }?.let { file ->
        AlertDialog(
            onDismissRequest = { if (!saving) { file.delete(); pendingFile = null; showSaveDialog = false } },
            title = { Text("Save a moment") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    saving = true
                    scope.launch {
                        try {
                            dao.insertMoment(FavoriteMoment(name = name.trim().ifEmpty { "Moment" }, imagePath = file.absolutePath))
                            pendingFile = null
                            showSaveDialog = false
                            name = ""
                        } catch (_: Exception) {
                            Toast.makeText(context, "Could not save this moment", Toast.LENGTH_SHORT).show()
                        } finally { saving = false }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { file.delete(); pendingFile = null; showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }

    deleting?.let { moment ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this moment?") },
            text = { Text("The photo and its saved entry will be removed from this device.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMoment(context, moment) { success ->
                        Toast.makeText(context, if (success) "Moment deleted" else "Could not delete moment", Toast.LENGTH_SHORT).show()
                    }
                    deleting = null
                    selected = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }

    selected?.let { moment ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(moment.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AsyncImage(model = File(moment.imagePath), contentDescription = moment.name,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp), contentScale = ContentScale.Fit)
                    Text(DateFormat.getDateInstance().format(Date(moment.timestamp)), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("Close") } },
            dismissButton = { TextButton(onClick = { deleting = moment; selected = null }) { Text("Delete") } }
        )
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Moments") }, navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        })
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("Photos you want to keep, saved on this device.", style = MaterialTheme.typography.bodyLarge)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            val file = newFile()
                            pendingFile = file
                            camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file))
                        } else cameraPermission.launch(Manifest.permission.CAMERA)
                    }) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Camera")
                    }
                    OutlinedButton(onClick = { gallery.launch("image/*") }) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Import")
                    }
                }
            }
            if (moments.isEmpty()) item { Text("No moments saved yet.", style = MaterialTheme.typography.bodyMedium) }
            moments.chunked(2).forEach { row ->
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { moment ->
                            Card(modifier = Modifier.weight(1f).clickable { selected = moment },
                                shape = RoundedCornerShape(16.dp)) {
                                Column {
                                    AsyncImage(model = File(moment.imagePath), contentDescription = moment.name,
                                        modifier = Modifier.fillMaxWidth().height(140.dp), contentScale = ContentScale.Crop)
                                    Text(moment.name, modifier = Modifier.padding(12.dp), maxLines = 1)
                                }
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
