package com.kodex.guide.ui.dialods

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kodex.guide.R
import com.kodex.guide.domain.model.RatingData
import com.kodex.guide.ui.theme.ColorBlue
import com.kodex.guide.ui.theme.Orange


@Preview(showBackground = true)
@Composable
fun DialogRating(
    ratingData: RatingData = RatingData(),
    onDismiss: () -> Unit = {},
    onSubmit: (RatingData) -> Unit = { _ -> },
    show: Boolean = false,
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    maxChars: Int? = 200
) {
    val context = LocalContext.current

    var selectedRate by remember(ratingData) { mutableIntStateOf(ratingData.rating ?: 1) }
    var messageState by remember(ratingData) { mutableStateOf(ratingData.message) }

    if (show)
        AlertDialog(
            onDismissRequest = {
              //  if (!isSubmitting) {
                    onDismiss()
                   // Toast.makeText(context, "Спасибо за оценку", Toast.LENGTH_SHORT).show()
              //  }
            },
            title = {
                Text(text = "Оценить")
            },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        for (rating in 1..5) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable(enabled = !isSubmitting) {
                                        selectedRate = rating
                                    }
                            ) {
                                Icon(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .padding(8.dp),
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Star",
                                    tint = if (rating <= selectedRate) Orange else Color.Gray
                                )
                            }
                        }
                    }

                    TextField(
                        value = messageState,
                        onValueChange = { newValue ->
                            if (newValue.length <= 200) {
                                messageState = newValue.replaceFirstChar { char ->
                                    if (char.isLowerCase()) char.titlecase() else char.toString()
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp),
                        placeholder = {
                            Text(text = "Message...")
                        },
                        maxLines = 5
                    )
                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMessage,
                            color = Color.Red
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    modifier = Modifier,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Orange,
                        disabledContainerColor = Orange.copy(alpha = 0.5f),
                        contentColor = Color.White,
                        disabledContentColor = Color.White.copy(alpha = 0.7f)
                    ),
                  //  enabled = !isSubmitting,
                    onClick = {
                        onDismiss()
                    }) {
                    Text(text = stringResource(R.string.cancel))
                }
                Spacer(modifier = Modifier.width(20.dp))

                Button(
                    modifier = Modifier,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ColorBlue,
                        disabledContainerColor = ColorBlue.copy(alpha = 0.5f),
                        contentColor = Color.White,
                        disabledContentColor = Color.White
                    ),
                    enabled = !isSubmitting,
                    onClick = {
                        onSubmit(
                            ratingData.copy(
                                rating = selectedRate,
                                message = messageState,
                                lastRating = ratingData.rating ?: 0
                            )
                        )

                    }
                ) {
                    Text(text = if (isSubmitting) "Отправка…" else " Оценить    ")
                }
            }
        )
}