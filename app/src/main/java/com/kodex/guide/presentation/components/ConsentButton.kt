package com.kodex.guide.presentation.components


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kodex.guide.ui.theme.ColorBlue
import com.kodex.guide.ui.theme.Orange
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape

/**
 * Пара кнопок согласия для диалогов: «Отмена / Подтвердить».
 *
 * По умолчанию: «Отмена» — плоская (outlined), «Подтвердить» — заполненная (filled).
 * Если нужно как в старом дизайне (две залитые) — `dismissAsOutlined = false`.
 *
 * @param confirmText текст подтверждающей кнопки
 * @param onConfirm клик по подтверждению
 * @param onDismiss клик по отмене (и закрытие диалога)
 * @param modifier модификатор (например, Modifier.fillMaxWidth())
 * @param dismissText текст кнопки отмены
 * @param confirmContainerColor цвет подтверждающей кнопки
 * @param dismissContainerColor цвет кнопки отмены (рамка или фон)
 * @param dismissAsOutlined true — «Отмена» плоская, false — залитая
 * @param confirmEnabled активна ли кнопка подтверждения
 */
@Composable
fun ConsentButton(
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissText: String = "Отмена",
    confirmContainerColor: Color = ColorBlue,
    dismissContainerColor: Color = Orange,
    dismissAsOutlined: Boolean = true,
    confirmEnabled: Boolean = true,
    shape: Shape = RoundedCornerShape(percent = 50),

    ) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dismissAsOutlined) {
            FlatButton(
                text = dismissText,
                onClick = onDismiss,
                contentColor = dismissContainerColor,
                height = 40.dp,
                shape = shape

            )
        } else {
            SquareButton(
                text = dismissText, // 👈 Теперь правильный текст
                onClick = onDismiss, // 👈 Теперь правильный клик
                containerColor = dismissContainerColor,
                height = 40.dp,
                shape = shape
            )

            /*Button(
                onClick = { onConfirm() },
                colors = ButtonDefaults.buttonColors(
                containerColor = Orange))
            { Text(text = confirmText) }*/
        }
        // Кнопка "Подтвердить" (Удалить)
        SquareButton(
            text = confirmText,
            onClick = onConfirm,
            containerColor = confirmContainerColor,
            enabled = confirmEnabled,
            height = 40.dp,
            shape = shape
        )
     /*   Button(
            onClick = { onConfirm() },
            colors = ButtonDefaults.buttonColors(
            containerColor = ColorBlue)) {
            Text(text = confirmText) }*/
       /* SquareButton(
            text = confirmText,
            onClick = onConfirm,
            containerColor = confirmContainerColor,
            enabled = confirmEnabled,
            height = 40.dp
        )*/
    }
}