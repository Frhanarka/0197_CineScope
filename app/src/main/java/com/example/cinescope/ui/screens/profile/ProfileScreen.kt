package com.example.cinescope.ui.screens.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.example.cinescope.data.local.ExportFormat
import com.example.cinescope.viewmodel.ExportDestination
import com.example.cinescope.viewmodel.ProfileViewModel
import java.io.File

/**
 * Profil: nama, email, role (REQ-FILE-1), foto dari galeri (REQ-FILE-2),
 * ekspor dan buka file watchlist (REQ-FILE-3), serta logout.
 */
@Composable
fun ProfileScreen(
    factory: ViewModelProvider.Factory,
    onOpenExportedFiles: () -> Unit,
    onOpenAdminMovies: () -> Unit,
    onOpenAdminGenres: () -> Unit,
    onOpenAdminUsers: () -> Unit
) {
    val viewModel: ProfileViewModel = viewModel(factory = factory)
    val user by viewModel.user.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val loggingOut by viewModel.loggingOut.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showExportDialog by rememberSaveable { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> viewModel.onPhotoPicked(uri) }

    // Pemilih lokasi simpan (CreateDocument): satu per format agar ekstensi file sesuai.
    val jsonSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExportFormat.JSON.mimeType)
    ) { uri -> viewModel.writePending(uri) }
    val txtSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExportFormat.TXT.mimeType)
    ) { uri -> viewModel.writePending(uri) }

    LaunchedEffect(state.pendingSave) {
        val pending = state.pendingSave ?: return@LaunchedEffect
        when (pending.format) {
            ExportFormat.JSON -> jsonSaver.launch(pending.fileName)
            ExportFormat.TXT -> txtSaver.launch(pending.fileName)
        }
        viewModel.pendingSaveLaunched()
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Profil", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))

            ProfileAvatar(
                photoFile = state.photoFile,
                photoVersion = state.photoVersion,
                name = user?.nama.orEmpty()
            )
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !state.savingPhoto
            ) {
                Text(if (state.savingPhoto) "Menyimpan foto..." else "Ubah foto dari galeri")
            }
            Spacer(Modifier.height(8.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    ProfileRow("Nama", user?.nama ?: "-")
                    Spacer(Modifier.height(12.dp))
                    ProfileRow("Email", user?.email ?: "-")
                    Spacer(Modifier.height(12.dp))
                    ProfileRow("Role", user?.role ?: "-")
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                "Watchlist",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { showExportDialog = true },
                enabled = !state.exporting,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.exporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current
                    )
                } else {
                    Text("Ekspor Watchlist")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onOpenExportedFiles, modifier = Modifier.fillMaxWidth()) {
                Text("Buka File Ekspor")
            }

            // Menu Admin hanya tampil untuk Admin (SRS: Kelola Film, Genre, dan Pengguna).
            if (user?.isAdmin == true) {
                Spacer(Modifier.height(24.dp))
                Text(
                    "Menu Admin",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = onOpenAdminMovies, modifier = Modifier.fillMaxWidth()) { Text("Kelola Film") }
                Spacer(Modifier.height(8.dp))
                Button(onClick = onOpenAdminGenres, modifier = Modifier.fillMaxWidth()) { Text("Kelola Genre") }
                Spacer(Modifier.height(8.dp))
                Button(onClick = onOpenAdminUsers, modifier = Modifier.fillMaxWidth()) { Text("Kelola Pengguna") }
            }

            Spacer(Modifier.height(24.dp))
            OutlinedButton(
                onClick = { viewModel.logout() },
                enabled = !loggingOut,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (loggingOut) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current
                    )
                } else {
                    Text("Keluar")
                }
            }
        }
    }

    if (showExportDialog) {
        ExportDialog(
            exporting = state.exporting,
            onDismiss = { showExportDialog = false },
            onExport = { format, destination ->
                showExportDialog = false
                viewModel.exportWatchlist(format, destination)
            }
        )
    }
}

@Composable
private fun ProfileAvatar(photoFile: File?, photoVersion: Long, name: String) {
    Box(
        modifier = Modifier
            .size(116.dp)
            .border(4.dp, MaterialTheme.colorScheme.secondaryContainer, CircleShape)
            .padding(4.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (photoFile != null) {
            val context = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(photoFile)
                    .memoryCacheKey("${photoFile.path}#$photoVersion")
                    .build(),
                contentDescription = "Foto profil",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                name.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ExportDialog(
    exporting: Boolean,
    onDismiss: () -> Unit,
    onExport: (ExportFormat, ExportDestination) -> Unit
) {
    var formatName by rememberSaveable { mutableStateOf(ExportFormat.JSON.name) }
    val format = ExportFormat.valueOf(formatName)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ekspor Watchlist") },
        text = {
            Column {
                Text("Format file", style = MaterialTheme.typography.labelLarge)
                ExportFormat.entries.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { formatName = option.name },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = option == format, onClick = { formatName = option.name })
                        Text(option.label)
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { onExport(format, ExportDestination.INTERNAL) },
                    enabled = !exporting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Simpan di penyimpanan aplikasi")
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onExport(format, ExportDestination.CHOSEN) },
                    enabled = !exporting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Pilih lokasi penyimpanan...")
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
