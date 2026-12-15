package com.kodex.guide.presentation.detailScreen

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.kodex.guide.data.repository.BooksRepo_Impl
import com.kodex.guide.domain.model.Book
import com.kodex.guide.domain.model.RatingData
import com.kodex.guide.domain.usecase.GetRelatedBooksUseCase
import com.kodex.guide.presentation.detailScreen.states.DetailsUiState
import com.kodex.guide.presentation.events.DetailUiEvents
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@HiltViewModel
class DetailsScreenViewModel @Inject constructor(
    val booksRepo: BooksRepo_Impl,
    private val getRelatedBooksUseCase: GetRelatedBooksUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // ✅ Достаем "bookId", так как в NavRoutes он называется bookId
    private val bookId: String = savedStateHandle["bookId"] ?: ""
    private val auth = Firebase.auth

    // Состояние для похожих постов
    private val _relatedBooks = MutableStateFlow<List<Book>>(emptyList())
    val relatedBooks: StateFlow<List<Book>> = _relatedBooks.asStateFlow()

    // Основное состояние экрана
    private val _uiState = MutableStateFlow(DetailsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        Log.d("MyLog", "VM создана. bookId = '$bookId'")
        if (bookId.isNotEmpty()) {
            loadBookDetails()
        }else {
            Log.e("MyLog", "3. ОШИБКА: bookId пустой! ViewModel не знает, что искать.")
        }
    }

    private fun loadBookDetails() {
        viewModelScope.launch {
            Log.d("MyLog", "4. Начинаем загрузку. Ищем книгу с ID = $bookId")

            // 1. Локально
            val localBook = booksRepo.getBookFromLocal(bookId)
            if (localBook != null) {
                _uiState.value = _uiState.value.copy(book = localBook)
            }

            // 2. Из сети
            Log.d("MyLog", "4b. Идем в Remote (Firebase)...")
            val remoteBookResult = booksRepo.getBookFromRemote(bookId)
            remoteBookResult.onSuccess { remoteBook ->
                if (remoteBook != null) {
                    Log.d("MyLog", "4c. УСПЕХ из Firebase: ${remoteBook.title}")
                    _uiState.value = _uiState.value.copy(book = remoteBook)
                }else{
                    Log.e("MyLog", "4c. ОШИБКА: Firebase вернул null (книга с таким ID не существует в коллекции books!)")
                }
            }.onFailure {
                Log.e("MyLog", "Ошибка загрузки книги: ${it.message}")
            }
        }
    }

    fun loadRelatedBooks(categoryId: Int, excludeKey: String) {
        viewModelScope.launch {
            Log.d("MyLog", "➡️ loadRelatedBooks: category=$categoryId, exclude=$excludeKey")
            getRelatedBooksUseCase(categoryId, excludeKey)
                .onSuccess { list ->
                    Log.d("MyLog", "✅ related loaded: ${list.size} шт")
                    _relatedBooks.value = list
                }
                .onFailure { e ->
                    Log.e("MyLog", "related: ${e.message}")
                }
        }
    }

    private fun insertRating(ratingData: RatingData, bookId: String) {
        val currentUser = auth.currentUser
        if (currentUser == null || currentUser.isAnonymous) {
            _uiState.value = _uiState.value.copy(
                showRateDialog = false,
                isSubmittingRating = false
            )
            return
        }

        val validData = ratingData.copy(
            uid = currentUser.uid,
            name = currentUser.email ?: "Гость",
            bookId = bookId,
            message = ratingData.message.trim().replaceFirstChar {
                if (it.isLowerCase()) it.titlecase() else it.toString()
            }
        )

        _uiState.value = _uiState.value.copy(
            isSubmittingRating = true,
            ratingError = null
        )

        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    withTimeoutOrNull(10_000L) {
                        booksRepo.submitUserRating(validData, bookId)
                    }
                }

                _uiState.value = _uiState.value.copy(
                    isSubmittingRating = false,
                    showRateDialog = false,
                    ratingError = result?.exceptionOrNull()?.message
                )

                if (result?.isSuccess == true) {
                    loadBookDetails()
                    getBookComments(bookId)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSubmittingRating = false,
                    showRateDialog = false,
                    ratingError = e.message ?: "Ошибка отправки"
                )
            }
        }
    }

/*

    private fun insertRating(ratingData: RatingData, bookId: String) {
        val currentUser = auth.currentUser
        if (currentUser == null || currentUser.isAnonymous) {
            _uiState.value = _uiState.value.copy(
                showRateDialog = false,
                isSubmittingRating = false
            )
            return
        }
        val formattedMessage = ratingData.message
            .trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

        // Подставляем uid пользователя
        val validData = ratingData.copy(
            uid = currentUser.uid,
            name = currentUser.email ?: "Гость",
            bookId = bookId,
            message = formattedMessage
        )
        _uiState.value = _uiState.value.copy(
            isSubmittingRating = true,
            ratingError = null
        )
        viewModelScope.launch {
            // Отправляем в репозиторий
            val result = withContext(Dispatchers.IO) {
                withTimeoutOrNull(10_000L) {
                    booksRepo.submitUserRating(validData, bookId)
                }
            }
            if (result == null) {
                // Таймаут
                _uiState.value = _uiState.value.copy(
                    isSubmittingRating = false,
                    showRateDialog = false,
                    ratingError = "Превышено время ожидания"
                )
                return@launch
            }
            result.fold(
                onSuccess = {
                    // Закрываем диалог
                    _uiState.value = _uiState.value.copy(
                        isSubmittingRating  = false,
                        ratingError = null,
                        showRateDialog = false
                    )
                    // Просто перезапрашиваем книгу и отзывы, чтобы UI обновился актуальными данными из Firebase
                    loadBookDetails()
                    getBookComments(bookId)
                },
                onFailure = { error ->
                    Log.e("MyLog", "Ошибка: ${error.message}")
                    _uiState.value = _uiState.value.copy(
                        isSubmittingRating = false,
                        showRateDialog = false, // закрываем диалог после отправки даже при ошибке
                        ratingError = error.message ?: "Не удалось отправить оценку"
                    )
                }
            )
        }
    }
*/

 /*   private fun insertRating(ratingData: RatingData, bookId: String) {
        viewModelScope.launch { // 👈 Убрал Dispatchers.IO здесь, чтобы обновлять UI на Main потоке

            // Саму сетевую операцию (поход в Firebase) делаем в фоне
            val result = withContext(Dispatchers.IO) {
                booksRepo.submitUserRating(ratingData, bookId)
            }

            result.fold(
                onSuccess = {
                    // ✅ ВСТАВЛЯЕМ ТВОЙ КОД ЗДЕСЬ
                    val currentBook = _uiState.value.book

                    if (currentBook != null) {
                        // Безопасно получаем оценку (вдруг она null)
                        val newRating = ratingData.rating ?: 0

                        // Берем старые значения
                        val oldSum = currentBook.ratingSum
                        val oldCount = currentBook.ratingCount

                        // Считаем новые
                        val newSum = oldSum + newRating
                        val newCount = oldCount + 1

                        // Считаем среднее (защита от деления на ноль)
                        val newAvg = if (newCount > 0) newSum / newCount else 0.0

                        // Обновляем состояние экрана
                        _uiState.value = _uiState.value.copy(
                            book = currentBook.copy(
                                ratingSum = newSum,
                                ratingCount = newCount,
                                averageRating = newAvg
                            ),
                            showRateDialog = false // Закрываем диалог
                        )
                    } else {
                        // Если книги нет (мало ли), просто закрываем диалог
                        _uiState.value = _uiState.value.copy(showRateDialog = false)
                    }
                },
                onFailure = { error ->
                    Log.e("MyLog", "Ошибка при отправке рейтинга: ${error.message}")
                    // Можно добавить показ ошибки пользователю (Toast)
                }
            )
        }
    }*/
    /*private fun insertRating(ratingData: RatingData, bookId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = booksRepo.submitUserRating(ratingData, bookId)
            result.fold(
                onSuccess = {
                    _uiState.value = uiState.value.copy(
                        showRateDialog = false
                    )
                },
                onFailure = { error ->
                    Log.e("MyLog", "Ошибка при отправке рейтинга: ${error.message}")
                }
            )
        }
    }*/

    private fun getBookComments(bookId: String) = viewModelScope.launch(Dispatchers.IO) {
        val result = booksRepo.getBookComments(bookId)
        result.fold(
            onSuccess = { commentsList ->
                _uiState.value = _uiState.value.copy(
                    comments = commentsList
                )
            },
            onFailure = { error ->
                Log.e("MyLog", "Ошибка загрузки комментов: ${error.message}")
            }
        )
    }

    private fun getUserRating(bookId: String) = viewModelScope.launch(Dispatchers.IO) {
        // 1. Показываем диалог немедленно
        _uiState.value = _uiState.value.copy(
            showRateDialog = true,
            isSubmittingRating = false,
            ratingError = null,
            ratingData = RatingData()
        )
        val result = booksRepo.getUserRating(bookId)
        result.fold(
            onSuccess = { rData ->
                _uiState.value = uiState.value.copy(
                   // showRateDialog = true,
                    ratingData = rData ?: RatingData()
                )
            },
            onFailure = { error ->
                Log.e("MyLog", "Ошибка загрузки рейтинга: ${error.message}")
            }
        )
    }

    fun onEvent(event: DetailUiEvents.DetailUiEvent) {
        when (event) {
            is DetailUiEvents.DetailUiEvent.ShowUserRatingDialogEvent -> {
                val user = auth.currentUser
                if (user == null || user.isAnonymous) {
                    // Не авторизован -> на экран регистрации
                    _uiState.value = _uiState.value.copy(
                        navigationEvent = DetailUiEvents.DetailUiEvent.DetailsNavigationEvent.ToRegister)
                } else {
                    // Обычный пользователь -> открываем диалог оценки
                    getUserRating(event.bookId)
                }
            }
            is DetailUiEvents.DetailUiEvent.CommentDialogEvent -> {
                _uiState.value = uiState.value.copy(
                    showCommentDialog = event.show,
                    ratingDataToShow = event.ratingData ?: RatingData()
                )
            }
         /*   is DetailUiEvents.DetailUiEvent.ShowUserRatingDialogEvent -> {
                if (auth.currentUser == null) {
                    _uiState.value = _uiState.value.copy(showLoginDialog = true)
                } else {
                    getUserRating(event.bookId)
                }
            }*/
          /*  is DetailUiEvents.DetailUiEvent.ShowUserRatingDialogEvent -> {
                getUserRating(event.bookId)
            }*/
            is DetailUiEvents.DetailUiEvent.HideUserRatingDialog -> {
                _uiState.value = _uiState.value.copy(
                    showRateDialog = false,
                    isSubmittingRating = false,
                    ratingError = null
                )
            }
            is DetailUiEvents.DetailUiEvent.InsertRatingDialogEvent -> {
                insertRating(event.ratingData, event.bookId)
            }
            is DetailUiEvents.DetailUiEvent.GetCommentsEvent -> {
                getBookComments(event.bookId)
            }
           is DetailUiEvents.DetailUiEvent.HideTariffDialog ->
                _uiState.value = _uiState.value.copy(showLoginDialog = false)

            DetailUiEvents.DetailUiEvent.ConsumeNavigationEvent -> {
                _uiState.value = _uiState.value.copy(navigationEvent = null)
            }
        }
    }

    suspend fun sharePlace(
        context: Context,
        book: Book,
        coroutineScope: CoroutineScope
    ) {
        withContext(Dispatchers.IO) {
            val shareText = buildString {
                appendLine(book.title)
                appendLine()
                appendLine("⭐️ Рейтинг: ${book.ratingsList.average().format(1)}/5")
                appendLine("📍 Адрес: ${book.address}")
                appendLine("📞 Телефон: ${book.telephone}")
                appendLine("🕐 Режим работы: ${book.openingHours}")
                if (book.title.isNotEmpty()) {
                    appendLine("🌐 Сайт: ${book.title}")
                }
                appendLine()
                appendLine(book.description)
                appendLine()
                appendLine("Поделиться из приложения Guide Тамань")
            }

            withContext(Dispatchers.Main) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    putExtra(Intent.EXTRA_TEXT, shareText)
                    type = "text/plain"
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, "Поделиться местом")
                )
            }
        }
    }

    fun Double.format(digits: Int) = "%.${digits}f".format(this)
}