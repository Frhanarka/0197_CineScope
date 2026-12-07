package com.example.cinescope.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Pilihan rating 1 sampai 5 (REQ-REV-1). value 0 = belum dipilih. */
@Composable
fun RatingSelector(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..5).forEach { star ->
            FilterChip(
                selected = value == star,
                onClick = { onValueChange(star) },
                label = { Text("★ $star") }
            )
        }
    }
}
