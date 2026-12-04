package com.kodex.guide.presentation.payment

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kodex.guide.presentation.components.FlatButton
import com.kodex.guide.ui.theme.ColorBlue
import com.kodex.guide.ui.theme.GreenSea
import com.kodex.guide.ui.theme.Orange
import com.kodex.guide.ui.theme.Premium
import com.kodex.guide.ui.theme.TextGray

@Composable
fun TariffDialog(
    currentRoleName: String,
    nextRoleName: String?,
    premiumRoleName: String = "Премиум",
    nextRequiresPayment: Boolean,
    showNextButton: Boolean,
    showBusinessButton: Boolean,
    showPremiumButton: Boolean,
    showGuestButton: Boolean,
    onDismiss: () -> Unit,
    onNextTariffClick: () -> Unit,
    onBusinessClick: () -> Unit,
    onPremiumClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Ваш тариф",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column {
                Text(
                    text = "Текущий тариф: $currentRoleName",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                // === Собираем доступные тарифы в список для текста ===
                val availableRoles = mutableListOf<String>()
                if (showNextButton && nextRoleName != null) availableRoles.add(nextRoleName)
                if (showBusinessButton) availableRoles.add("Бизнес")
                if (showPremiumButton) availableRoles.add(premiumRoleName)

                if (availableRoles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Доступно повышение до: ${availableRoles.distinct().joinToString(" или ")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (nextRequiresPayment || showBusinessButton || showPremiumButton) {
                            "Для перехода требуется оплата"
                        } else {
                            "Для перехода требуется регистрация"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                } else {
                    Text(
                        text = "У вас максимальный тариф",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                // 1. Бесплатное повышение (Пользователь)
                if (showNextButton && nextRoleName != null) {
                    Button(
                        onClick = onNextTariffClick,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TextGray.copy(alpha = 0.4f),
                            contentColor = Color.White)) {
                        // Если переход бесплатный, добавляем пометку "Бесплатно"
                        val freeSuffix = if (!nextRequiresPayment) " Бесплатно" else ""
                        Text("«$nextRoleName»$freeSuffix" + " \n 5 объявлений в месяц") }
                    Spacer(modifier = Modifier.height(8.dp)) }

                // 2. BUSINESS — зелёная кнопка
                if (showBusinessButton) {
                    Button(
                        onClick = onBusinessClick,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GreenSea,
                            contentColor = Color.White
                        )) { Text("«Бизнес» - 350р/3 мес" + "\n до 25 активных объявлений") }
                    Spacer(modifier = Modifier.height(8.dp)) }

                // 3. PREMIUM — фиолетовая кнопка
                if (showPremiumButton) {
                    Button(
                        onClick = onPremiumClick,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Premium,
                            contentColor = Color.White)) {
                        Text("«$premiumRoleName» - 2500р/год" + "\n 250 объявлений в год") }
                    Spacer(modifier = Modifier.height(8.dp)) }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showGuestButton) {
                        FlatButton(
                            text = "Гостевой",
                            onClick = onLogoutClick,
                            contentColor = Orange,
                            height = 40.dp,
                            shape = RoundedCornerShape(percent = 50)
                        )
                     /*   TextButton(onClick = onLogoutClick) {
                            Text("Гостевой")

                        }*/
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    FlatButton(
                        text = "Отмена",
                        onClick = onDismiss,
                        contentColor = ColorBlue, // Или Orange, в зависимости от дизайна
                        height = 40.dp,
                        shape = RoundedCornerShape(percent = 50)
                    )
                  /*  TextButton(onClick = onDismiss) {
                        Text("Отмена")
                    }*/
                }
            }
        },
        dismissButton = {}
    )
}

// ==========================================
// ПРЕДПРОСМОТРЫ (PREVIEW)
// ==========================================

@Preview(showBackground = true, name = "Аноним (Гостевой)")
@Composable
fun TariffDialogAnonymousPreview() {
    MaterialTheme {
        TariffDialog(
            currentRoleName = "Гостевой",
            nextRoleName = "Пользователь",
            nextRequiresPayment = false,
            showNextButton = true,
            showBusinessButton = false,
            showPremiumButton = false,
            showGuestButton = false,
            onDismiss = {},
            onNextTariffClick = {},
            onBusinessClick = {},
            onPremiumClick = {},
            onLogoutClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Пользователь (Все кнопки)")
@Composable
fun TariffDialogUserPreview() {
    MaterialTheme {
        TariffDialog(
            currentRoleName = "Пользователь",
            nextRoleName = "Бизнес",
            nextRequiresPayment = true,
            showNextButton = true,
            showBusinessButton = true,
            showPremiumButton = true,
            showGuestButton = true,
            onDismiss = {},
            onNextTariffClick = {},
            onBusinessClick = {},
            onPremiumClick = {},
            onLogoutClick = {}
        )
    }
}