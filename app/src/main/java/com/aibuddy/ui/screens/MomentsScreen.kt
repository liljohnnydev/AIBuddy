package com.aibuddy.ui.screens

import android.Manifest
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.aibuddy.data.local.AppDatabase
import com.aibuddy.data.model.FavoriteMoment
import com.aibuddy.ui.MainViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomentsScreen(viewModel: MainViewModel, onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }
    val momentDao = database.favoriteMomentDao()
    val scope = rememberCoroutineScope()

    val moments by momentDao.getAllMoments().collectAsState(initial = emptyList())
    val previewImportEnabled by viewModel.previewImportImages.collectAsState()

    var tempPhotoFile by remember { mutableStateOf<File?>(null) }
    var showNamePhotoDialog by remember { mutableStateOf(false) }
    var photoName by remember { mutableStateOf("") }
    var selectedMoment by remember { mutableStateOf<FavoriteMoment?>(null) }
    var isUploading by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf<FavoriteMoment?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            showNamePhotoDialog = true
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                try {
                    val inputStream = context.contentResolver.openInputStream(it)
                        ?: throw java.io.IOException("Could not read selected image")
                    val photoFile = File(
                        context.getExternalFilesDir("moments"),
                        "MOMENT_IMPORT_${System.currentTimeMillis()}.jpg"
                    )
                    inputStream.use { input ->
                        FileOutputStream(photoFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    tempPhotoFile = photoFile
                    showNamePhotoDialog = true
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to import image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val photoFile = File(
                context.getExternalFilesDir("moments"),
                "MOMENT_${System.currentTimeMillis()}.jpg"
            )
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            tempPhotoFile = photoFile
            takePictureLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Camera permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    if (showNamePhotoDialog) {
        AlertDialog(
            onDismissRequest = { if (!isUploading) showNamePhotoDialog = false },
            title = { Text("Name this moment") },
            text = {
                Column {
                    OutlinedTextField(
                        value = photoName,
                        onValueChange = { photoName = it },
                        label = { Text("Moment Name") },
                        singleLine = true,
                        enabled = !isUploading
                    )
                    if (isUploading) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Saving moment...")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isUploading,
                    onClick = {
                        scope.launch {
                            tempPhotoFile?.let { file ->
                                isUploading = true
                                try {
                                    momentDao.insertMoment(
                                        FavoriteMoment(
                                            name = photoName.ifBlank { "Moment" },
                                            imagePath = file.absolutePath
                                        )
                                    )
                                    showNamePhotoDialog = false
                                    photoName = ""
                                    Toast.makeText(context, "Saved on this device", Toast.LENGTH_SHORT).show()
                                } catch (error: Exception) {
                                    Toast.makeText(context, "Could not save moment", Toast.LENGTH_SHORT).show()
                                } finally {
                                    isUploading = false
                                }
                            }
                        }
                    }
                ) { Text("Save") }
            }
        )
    }

    if (showDeleteConfirm != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = null },
            title = { Text("Delete Moment?") },
            text = { Text("This will remove the moment from this device. Older cloud copies may need to be removed separately.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val moment = showDeleteConfirm!!
                        viewModel.deleteMoment(context, moment) { success ->
                            if (success) {
                                Toast.makeText(context, "Moment removed", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Could not remove moment", Toast.LENGTH_SHORT).show()
                            }
                        }
                        showDeleteConfirm = null
                        selectedMoment = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = null }) { Text("Cancel") }
            }
        )
    }

    if (selectedMoment != null) {
        Dialog(
            onDismissRequest = { selectedMoment = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { selectedMoment = null },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = selectedMoment?.imagePath,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(24.dp)
                        .background(Color.Black.copy(alpha = 0.6f), MaterialTheme.shapes.medium)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedMoment?.name ?: "",
                                color = Color.White,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(selectedMoment?.timestamp ?: 0)),
                                color = Color.LightGray,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Row {
                            if (selectedMoment?.cloudUrl != null) {
                                IconButton(onClick = {
                                    viewModel.downloadImageFromCloud(
                                        context,
                                        selectedMoment!!.cloudUrl!!,
                                        "AIBuddy_${selectedMoment!!.name}_${selectedMoment!!.timestamp}.jpg"
                                    )
                                }) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = "Download from cloud", tint = Color.White)
                                }
                            }

                            IconButton(onClick = {
                                showDeleteConfirm = selectedMoment
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Favorite Moments") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FloatingActionButton(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = CircleShape
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = "Capture")
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Capture",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (previewImportEnabled) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FloatingActionButton(
                            onClick = { pickImageLauncher.launch("image/*") },
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                            shape = CircleShape
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Import")
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Import",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        floatingActionButtonPosition = FabPosition.Center
    ) { padding ->
        if (moments.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No moments yet. Capture your first one! 📸")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                moments.chunked(2).forEach { rowMoments ->
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowMoments.forEach { moment ->
                                MomentItem(
                                    moment = moment,
                                    modifier = Modifier.weight(1f),
                                    onDownload = {
                                        moment.cloudUrl?.let { url ->
                                            viewModel.downloadImageFromCloud(
                                                context,
                                                url,
                                                "AIBuddy_${moment.name}_${moment.timestamp}.jpg"
                                            )
                                        }
                                    },
                                    onClick = { selectedMoment = moment }
                                )
                            }
                            if (rowMoments.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(80.dp)) // Padding for FAB
                }
            }
        }
    }
}

@Composable
fun MomentItem(
    moment: FavoriteMoment,
    modifier: Modifier = Modifier,
    onDownload: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .aspectRatio(1f)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = moment.imagePath,
                contentDescription = moment.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Cloud Status Icon
            Box(modifier = Modifier.padding(8.dp).align(Alignment.TopEnd)) {
                if (moment.cloudUrl != null) {
                    Icon(
                        Icons.Default.CloudDone,
                        contentDescription = "Cloud Saved",
                        tint = Color.Green.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        Icons.Default.CloudUpload,
                        contentDescription = "Not Cloud Saved",
                        tint = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = moment.name,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )

                    if (moment.cloudUrl != null) {
                        IconButton(
                            onClick = onDownload,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Default.CloudDownload,
                                contentDescription = "Download",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
