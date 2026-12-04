package com.kodex.guide.presentation.home

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kodex.guide.R
import com.kodex.guide.presentation.components.CancelButton
import com.kodex.guide.ui.theme.ColorBlue
import com.kodex.guide.ui.theme.Orange

@Composable
fun DeleteBookDialog(
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = {
            Text(text = stringResource(id = R.string.attention))
        },
        text = {
            Text(text = stringResource(id = R.string.want_to_delete_this_message))
        },
        confirmButton = {
            // Вставляем ваш ConsentButton
            CancelButton(
                confirmText = if (isDeleting) "Удаление…" else "Удалить",
                onConfirm = onConfirm,
                onDismiss = onDismiss,
                dismissText = "Отмена",
                confirmContainerColor = Orange,
                dismissContainerColor = ColorBlue,
                confirmEnabled = !isDeleting,
                dismissAsOutlined = false,
                shape = RoundedCornerShape(50.dp)
            )
        }
    )
}


/* SettingsRestartDialog(
     showDialog = true,
     onDismiss = onDismiss,
     title = stringResource(id = R.string.attention),
     message = stringResource(id = R.string.want_to_delete_this_message),
     onConfirm = onConfirm
 )*/
