package com.kodex.guide.presentation.taras_ai

import android.speech.tts.TextToSpeech
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kodex.guide.R
import com.kodex.guide.presentation.navigation.VoiceInputButton
import com.kodex.guide.ui.theme.ColorBlue
import com.kodex.guide.ui.theme.GuideTheme
import kotlinx.coroutines.delay
import java.util.Locale
import androidx.compose.ui.semantics.Role

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TarasAssistantBottomSheet(
    viewModel: TarasViewModel = hiltViewModel(),
    onDismiss: () -> Unit
) {
    val isLoading by viewModel.isLoading.collectAsState()
    val answer by viewModel.answer.collectAsState()
    val error by viewModel.error.collectAsState()
    val context = LocalContext.current

    var question by remember { mutableStateOf("") }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var isVoiceEnabled by remember { mutableStateOf(true) }
    val tarasPrefs = remember { TarasPrefs(context) }
    var dontShowAgain by remember {
        mutableStateOf(tarasPrefs.dontShowAgain)
    }
    // Инициализация TTS
    DisposableEffect(Unit) {
            var ttsEngine: TextToSpeech? = null

            ttsEngine = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    // 1. Устанавливаем русский язык
                    val result = ttsEngine?.setLanguage(Locale("ru", "RU"))

                    if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        // Язык не поддерживается (редкий случай)
                    } else {
                        // 2. Ищем мужской голос среди доступных
                        val voices = ttsEngine?.voices
                        // Фильтруем только русские голоса
                        val russianVoices = voices?.filter { it.locale.language == "ru" }

                        // Пытаемся найти голос, в названии которого есть "male"
                        // (у Google TTS мужские голоса часто содержат имена ru-ru-x-ied, ru-ru-x-iom)
                        val maleVoice = russianVoices?.firstOrNull { voice ->
                            voice.name.contains("male", ignoreCase = true) ||
                                    voice.name.contains("ru-ru-x-ied", ignoreCase = true) ||
                                    voice.name.contains("ru-ru-x-iom", ignoreCase = true)
                        }

                        if (maleVoice != null) {
                            // Если нашли мужской — ставим его
                            ttsEngine?.voice = maleVoice
                        } else {
                            // Если мужского нет (не скачан), немного понижаем тон (pitch),
                            // чтобы женский голос звучал чуть более по-мужски (хотя это не идеально)
                            ttsEngine?.setPitch(0.8f)
                        }
                    }
                }
            }

            tts = ttsEngine

            onDispose {
                ttsEngine?.stop()
                ttsEngine?.shutdown()
            }

    }
    /* DisposableEffect(Unit) {

            var ttsEngine: TextToSpeech? = null
            ttsEngine = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsEngine?.language = Locale("ru", "RU")
                }
            }
            tts = ttsEngine
            onDispose {
                ttsEngine?.stop()
                ttsEngine?.shutdown()
            }


    }*/

    // Озвучка ответа
    LaunchedEffect(answer) {
        if (answer != null && isVoiceEnabled) {
            tts?.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "TarasAnswer")
        }
    }

    // Эффект печатной машинки
    var displayedAnswer by remember { mutableStateOf("") }
    LaunchedEffect(answer) {
        if (answer == null) {
            displayedAnswer = ""
        } else {
            displayedAnswer = ""
            for (char in answer!!) {
                displayedAnswer += char
                delay(20)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            tarasPrefs.dontShowAgain = dontShowAgain
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        // Вызываем наш отдельный UI компонент
        TarasBottomSheetContent(
            question = question,
            onQuestionChange = { question = it },
            isLoading = isLoading,
            displayedAnswer = displayedAnswer,
            error = error,
            isVoiceEnabled = isVoiceEnabled,
            onToggleVoice = {
                isVoiceEnabled = !isVoiceEnabled
                if (!isVoiceEnabled) tts?.stop()
            },
            onAsk = { viewModel.askTaras(question) },
            onVoiceResult = { recognizedText ->
                val finalQuestion = if (question.isBlank()) recognizedText else "$question $recognizedText"
                question = finalQuestion
                if (finalQuestion.isNotBlank() && !isLoading) {
                    viewModel.askTaras(finalQuestion)
                }
            },
            dontShowAgain = dontShowAgain,
            onDontShowAgainChange = { isChecked ->
                dontShowAgain = isChecked
                tarasPrefs.dontShowAgain = isChecked // 👈 СОХРАНЯЕМ В ПАМЯТЬ СРАЗУ ПРИ КЛИКЕ
            }
        )
    }
}

// ============================================================================
// STATELESS UI COMPONENT (Для него мы и сделаем превью)
// ============================================================================
@Composable
fun TarasBottomSheetContent(
    question: String,
    onQuestionChange: (String) -> Unit,
    isLoading: Boolean,
    displayedAnswer: String,
    error: String?,
    isVoiceEnabled: Boolean,
    onToggleVoice: () -> Unit,
    onAsk: () -> Unit,
    onVoiceResult: (String) -> Unit,
    dontShowAgain: Boolean = false,
    onDontShowAgainChange: (Boolean) -> Unit = {}
) {
    // Состояния для выбора Тараса
    var showTarasSelector by remember { mutableStateOf(false) }
    val tarasList = listOf(
        R.drawable.taras,
        R.drawable.taras_2,
        R.drawable.taras_3,
        R.drawable.taras_4,
        R.drawable.taras_5
    )
    var selectedTarasRes by remember { mutableIntStateOf(tarasList.first()) }

    // Анимации
    val infiniteTransition = rememberInfiniteTransition(label = "TarasPulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1000, easing = FastOutSlowInEasing), RepeatMode.Reverse)
    )
    val rotation by infiniteTransition.animateFloat(
        initialValue = -4f, targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Аватарка
        Image(
            painter = painterResource(id = selectedTarasRes),
            contentDescription = "Тарас",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .clickable { showTarasSelector = !showTarasSelector }
                .scale(scale)
                .graphicsLayer(transformOrigin = TransformOrigin(0.5f, 0.9f))
                .rotate(rotation)
        )

        if (!showTarasSelector) {
            Text(
                text = "Нажми на Тараса, чтобы сменить",
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Выбор Тараса
        AnimatedVisibility(
            visible = showTarasSelector,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                items(tarasList) { tarasRes ->
                    val isSelected = tarasRes == selectedTarasRes
                    Image(
                        painter = painterResource(id = tarasRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) ColorBlue else Color.LightGray,
                                shape = CircleShape
                            )
                            .clickable {
                                selectedTarasRes = tarasRes
                                showTarasSelector = false
                            }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Заголовок и кнопка звука
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Здоровеньки булы!",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = ColorBlue
            )
            IconButton(onClick = onToggleVoice) {
                Icon(
                    imageVector = if (isVoiceEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                    contentDescription = "Выключить звук",
                    tint = if (isVoiceEnabled) ColorBlue else Color.Gray
                )
            }
        }

        Text(
            text = "Я твой нейропомошник Тарас.",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.DarkGray
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Я помогу тебе выложить объявление, сформировать описание и отвечу на любой вопрос.\n\n" +
                    "И от Тамани до Курчанской, от Весловки и до Прибрежного — все узнают о твоем предложении!",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Поле ввода
        OutlinedTextField(
            value = question,
            onValueChange = onQuestionChange,
            label = { Text("Спроси меня о чем-нибудь...") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ColorBlue,
                cursorColor = ColorBlue
            ),
            trailingIcon = {
                VoiceInputButton { recognizedText ->
                    onVoiceResult(recognizedText)
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Кнопка "Спросить"
        Button(
            onClick = onAsk,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            enabled = !isLoading && question.isNotBlank(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ColorBlue,
                disabledContainerColor = ColorBlue.copy(alpha = 0.7f),
                disabledContentColor = Color.White
            ),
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
        Spacer(modifier = Modifier.height(16.dp))

        Image(
            painter = painterResource(id = R.drawable.cuban_ornament), // 👈 Имя вашего файла
            contentDescription = "Кубанский орнамент",
            modifier = Modifier
                .fillMaxWidth() // Растягиваем на всю ширину
                .height(40.dp)  // 👈 Высота узора (подберите под свою картинку: 30, 40 или 50 dp)
                .padding(horizontal = 48.dp), // Отступы по краям, чтобы узор не упирался в стенки
            contentScale = ContentScale.FillWidth, // Растягивает картинку по ширине
            alpha = 0.9f // Немного делаем прозрачным, чтобы не перетягивать внимание (по желанию)
        )

        Spacer(modifier = Modifier.height(4.dp))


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
                    .padding(16.dp),
            ) {
                if (error != null) {
                    Text(text = error, color = Color.Red)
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

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = dontShowAgain,
                    role = Role.Checkbox,
                    onValueChange = onDontShowAgainChange
                )
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center, // 👈 Выравнивание по центру по горизонтали
            verticalAlignment = Alignment.CenterVertically // Выравнивание по центру по вертикали

                   // verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = dontShowAgain,
                onCheckedChange = null, // обработку делает toggleable
                colors = CheckboxDefaults.colors(
                    checkedColor = ColorBlue,
                    checkmarkColor = Color.White
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Больше не показывать",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
       // ← существующий конец Column остаётся здесь

        // Рекламный блок
       /* Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = Color(0xFFFFF3E0),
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
        }*/

}
}




