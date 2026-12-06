package com.example.cinescope

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.remote.safeApiCall
import com.example.cinescope.ui.theme.CineScopeTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as CineScopeApp).container
        setContent {
            CineScopeTheme {
                ConnectionCheckScreen(container)
            }
        }
    }
}

/** Layar sementara untuk memastikan Android terhubung ke backend. Diganti di langkah 2. */
@Composable
private fun ConnectionCheckScreen(container: AppContainer) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("Belum dites") }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("CineScope", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(BuildConfig.BASE_URL, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(24.dp))
            Button(
                enabled = !loading,
                onClick = {
                    scope.launch {
                        loading = true
                        result = when (val r = safeApiCall { container.api.health() }) {
                            is ApiResult.Success -> "Terhubung: ${r.message}"
                            is ApiResult.Error -> "Gagal: ${r.message}"
                        }
                        loading = false
                    }
                }
            ) {
                Text("Tes koneksi server")
            }
            Spacer(Modifier.height(16.dp))
            if (loading) CircularProgressIndicator()
            Text(result)
        }
    }
}
