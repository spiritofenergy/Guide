package com.kodex.guide.presentation.taras_ai


import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kodex.guide.R
import com.kodex.guide.ui.theme.ColorBlue
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TarasAssistantBottomSheet(
    viewModel: TarasViewModel = hiltViewModel(),
    onDismiss: () -> Unit
) {
    var question by remember { mutableStateOf("") }
    val isLoading by viewModel.isLoading.collectAsState()
    val answer by viewModel.answer.collectAsState()
    val error by viewModel.error.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Анимация пульсации для Тараса
    val infiniteTransition = rememberInfiniteTransition(label = "TarasPulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "ScaleAnimation"
    )

    // Эффект печатной машинки для ответа
    var displayedAnswer by remember { mutableStateOf("") }
    LaunchedEffect(answer) {
        answer?.let { fullText ->
            displayedAnswer = ""
            for (char in fullText) {
                displayedAnswer += char
                delay(20) // Скорость печати
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState, // 👈 И ПЕРЕДАЕМ ЕЕ СЮДА
        containerColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding() // 👈 ДОБАВЛЯЕМ ЭТО
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Аватарка Тараса
            Image(
                painter = painterResource(id = R.drawable.fanny), // Убедитесь, что картинка лежит в drawable
                contentDescription = "Тарас",
                modifier = Modifier
                    .size(120.dp)
                    .scale(scale)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Приветствие
            Text(
                text = "Здоровеньки булы!",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = ColorBlue
            )
            Text(
                text = "Я твой нейропомошник Тарас.",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.DarkGray
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Описание
            Text(
                text = "Я помогу тебе выложить объявление, сформировать описание и отвечу на любой вопрос.\n\n" +
                        "И от Тамани до Курчанской, от Веловки и до Прибрежного — все узнают о твоем предложении!",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Поле ввода вопроса
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("Спроси меня о чем-нибудь...") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ColorBlue,
                    cursorColor = ColorBlue
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Кнопка "Спросить"
            Button(
                onClick = { viewModel.askTaras(question) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                enabled = !isLoading && question.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ColorBlue)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Спросить Тараса", fontWeight = FontWeight.Bold)
                }
            }

            // Блок с ответом
            if (displayedAnswer.isNotEmpty() || isLoading || error != null) {
                Spacer(modifier = Modifier.height(24.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFFF0F4FF), Color(0xFFE8F0FE))
                            ),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(16.dp)
                ) {
                    if (error != null) {
                        Text(text = error!!, color = Color.Red)
                    } else if (isLoading) {
                        Text(text = "Тарас думает...", color = Color.Gray)
                    } else {
                        Text(
                            text = displayedAnswer,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Рекламный блок
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = Color(0xFFFFF3E0), // Светло-оранжевый фон
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(16.dp)
            ) {
                Text(
                    text = "📢 Это рекламное место продается и его можно недорого купить. Твое объявление увидят все!",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE65100),
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}