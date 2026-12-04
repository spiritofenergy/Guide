package com.kodex.guide.presentation.components


import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kodex.guide.ui.theme.ColorBlue

/**
 * Заполненная кнопка-«квадрат» с закруглёнными углами.
 * Основное действие на экране (primary CTA).
 *
 * @param text подпись кнопки
 * @param onClick клик
 * @param modifier модификатор (например, Modifier.weight(1f) в Row)
 * @param containerColor цвет фона
 * @param contentColor цвет текста и иконки
 * @param shape форма (по умолчанию RoundedCornerShape(12.dp))
 * @param height высота (по умолчанию 52.dp)
 * @param enabled активна ли кнопка
 * @param isLoading показать ли спиннер вместо иконки/текста
 * @param loadingText текст во время загрузки (по умолчанию = text)
 * @param icon иконка слева
 */
@Composable
fun SquareButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ColorBlue,
    contentColor: Color = Color.White,
    shape: Shape = RoundedCornerShape(12.dp),
    height: Dp = 52.dp,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingText: String? = null,
    icon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(height),
        enabled = enabled && !isLoading,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.4f),
            disabledContentColor = contentColor.copy(alpha = 0.7f),
        )
    ) {
        when {
            isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = contentColor,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = loadingText ?: text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            else -> {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}