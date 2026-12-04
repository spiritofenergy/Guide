package com.kodex.guide.presentation.taras_ai


import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.FirebaseAI
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.google.firebase.FirebaseApp
import dagger.hilt.android.lifecycle.HiltViewModel

@HiltViewModel
class TarasViewModel @Inject constructor() : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _answer = MutableStateFlow<String?>(null)
    val answer: StateFlow<String?> = _answer

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    // Инициализируем модель (лучше вынести в DI, но для примера так)
    private val model = FirebaseAI.getInstance(FirebaseApp.getInstance())
        .generativeModel("gemini-3.5-flash-lite") // Используйте вашу рабочую модель

    fun askTaras(question: String) {
        if (question.isBlank()) return

        _isLoading.value = true
        _error.value = null
        _answer.value = null

        viewModelScope.launch {
            try {
                val prompt = """
                    Ты — Тарас, дружелюбный и находчивый нейропомощник на платформе "Тамань".
                    Отвечай с легким юмором, используй обращение "друже", "батьку", "казаче".
                    Твоя задача — помочь пользователю с объявлениями, описаниями или ответить на вопросы.
                    Вопрос пользователя: "$question"
                    Ответь кратко и по делу (до 3 предложений).
                """.trimIndent()

                val response = model.generateContent(prompt)
                _answer.value = response.text
            } catch (e: Exception) {
                Log.e("TarasAI", "Error generating response", e)
                _error.value = "Ой, щось пишло не так. Попробуй еще раз, друже."
            } finally {
                _isLoading.value = false
            }
        }
    }
}