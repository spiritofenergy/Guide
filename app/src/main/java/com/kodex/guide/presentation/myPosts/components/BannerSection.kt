package com.kodex.guide.presentation.myPosts.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kodex.guide.ui.theme.ColorBlue


// Секция настройки баннера
@Composable
fun BannerSection(
    isBanner: Boolean,
    onIsBannerChange: (Boolean) -> Unit,
    bannerTextTopLeft: String,
    onBannerTextTopLeftChange: (String) -> Unit,
    bannerTextTopRight: String,
    onBannerTextTopRightChange: (String) -> Unit,
    bannerTextBottomLeft: String,
    onBannerTextBottomLeftChange: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isBanner) ColorBlue.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Переключатель баннера
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Добавить баннер",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isBanner) ColorBlue else MaterialTheme.colorScheme.onSurface
                )
              BlueSwitch(
                  checked = isBanner,
                  onCheckedChange = onIsBannerChange
              )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Поля баннера (показываем только если включен)
            if (isBanner) {
                OutlinedTextField(
                    value = bannerTextTopLeft,
                    onValueChange = { newValue ->
                        val capitalized = newValue.replaceFirstChar { ch ->
                            if (ch.isLowerCase()) ch.titlecase() else ch.toString()
                        }
                        onBannerTextTopLeftChange(capitalized)
                    },
                    label = { Text("Текст слева сверху") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        keyboardType = KeyboardType.Text
                    )
                )
                OutlinedTextField(
                    value = bannerTextTopRight,
                    onValueChange = { newValue ->
                        val capitalized = newValue.replaceFirstChar { ch ->
                            if (ch.isLowerCase()) ch.titlecase() else ch.toString()
                        }
                        onBannerTextTopRightChange(capitalized)
                    },
                    label = { Text("Текст справа сверху") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        keyboardType = KeyboardType.Text
                    )
                )

                OutlinedTextField(
                    value = bannerTextBottomLeft,
                    onValueChange = { newValue ->
                        val capitalized = newValue.replaceFirstChar { ch ->
                            if (ch.isLowerCase()) ch.titlecase() else ch.toString()
                        }
                        onBannerTextBottomLeftChange(capitalized)
                    },
                    label = { Text("Текст слева снизу") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        keyboardType = KeyboardType.Text
                    )
                )
            }
        }
    }
}

