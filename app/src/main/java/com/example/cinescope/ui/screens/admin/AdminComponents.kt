package com.example.cinescope.ui.screens.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.cinescope.ui.components.cineTopBarColors
import com.example.cinescope.model.Genre
import com.example.cinescope.model.User
import com.example.cinescope.ui.components.CenteredLoading
import com.example.cinescope.ui.components.EmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminTopBar(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        colors = cineTopBarColors(),
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
        },
        actions = actions
    )
}

/**
 * Pengaman UI untuk menu Admin (SRS: hanya Admin yang dapat mengakses). Server tetap memeriksa
 * peran pada setiap request, jadi pengaman ini hanya mencegah non-Admin melihat layarnya.
 */
@Composable
fun AdminOnly(user: User?, onBack: () -> Unit, content: @Composable () -> Unit) {
    when {
        user == null -> CenteredLoading()
        user.isAdmin -> content()
        else -> Scaffold(topBar = { AdminTopBar("Akses ditolak", onBack) }) { padding ->
            EmptyState("Menu ini khusus Admin.", Modifier.padding(padding))
        }
    }
}

/** Pilihan genre dari daftar genre di database (tanpa API eksperimental). */
@Composable
fun GenreDropdown(
    genres: List<Genre>,
    selectedId: Int?,
    onSelected: (Int) -> Unit,
    error: String?,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = genres.firstOrNull { it.genreId == selectedId }?.nama.orEmpty(),
            onValueChange = {},
            readOnly = true,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Genre") },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) }
        )
        // Lapisan transparan agar seluruh kolom bisa diketuk untuk membuka menu.
        Box(
            Modifier
                .matchParentSize()
                .clickable { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            genres.forEach { genre ->
                DropdownMenuItem(
                    text = { Text(genre.nama) },
                    onClick = {
                        onSelected(genre.genreId)
                        expanded = false
                    }
                )
            }
        }
    }
}
