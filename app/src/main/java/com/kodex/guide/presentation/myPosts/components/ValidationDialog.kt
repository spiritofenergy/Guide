package com.kodex.guide.presentation.myPosts.components

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
 import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kodex.guide.ui.theme.ColorBlue

@Composable
fun ValidationDialog(
    errors: List<String>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Проверьте данные", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                errors.forEach { error ->
                    Text("• $error", modifier = Modifier.padding(vertical = 2.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Понятно", color = ColorBlue)
            }
        }
    )
}