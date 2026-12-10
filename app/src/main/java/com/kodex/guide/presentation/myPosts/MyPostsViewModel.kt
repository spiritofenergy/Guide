package com.kodex.guide.presentation.myPosts

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kodex.guide.data.images.BitmapEncoder
import com.kodex.guide.data.source.local.PreferenceDataSource
import com.kodex.guide.domain.model.Book
import com.kodex.guide.domain.model.BookCategories
import com.kodex.guide.domain.model.PostSampleState
import com.kodex.guide.domain.model.PostEditorState
import com.kodex.guide.domain.model.UserRole
import com.kodex.guide.domain.model.toEditorState
import com.kodex.guide.domain.repository.PaymentRepository
import com.kodex.guide.domain.repository.PaymentResult
import com.kodex.guide.domain.repository.UserRoleRepo
import com.kodex.guide.domain.tarif.AuthStateProvider
import com.kodex.guide.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlinx.coroutines.flow.first


@HiltViewModel
class MyPostsViewModel @Inject constructor(
    private val validatePost: ValidatePostUseCase,
    private val geocodePostAddress: GeocodePostAddressUseCase,
    private val observeMyPosts: ObserveMyPostsUseCase,
    private val getMyPost: GetMyPostUseCase,
    private val uploadMyPost: UploadMyPostUseCase,
    private val deleteMyPost: DeleteMyPostUseCase,
    private val saveMyPost: SaveMyPostUseCase,
    private val bitmapEncoder: BitmapEncoder,
    private val authStateProvider: AuthStateProvider,
    private val observeLatestSample: ObserveLatestSampleUseCase,
    private val generatePostDescription: GeneratePostDescriptionUseCase,
    private val userRoleRepo: UserRoleRepo,
    private val paymentRepository: PaymentRepository,
    private val preferenceDataSource: PreferenceDataSource

) : ViewModel() {
    private val _isGeneratingDescription = MutableStateFlow(false)
    val isGeneratingDescription: StateFlow<Boolean> = _isGeneratingDescription.asStateFlow()

    // Ошибки валидации
    private val _validationErrors = MutableStateFlow<List<String>>(emptyList())
    val validationErrors: StateFlow<List<String>> = _validationErrors.asStateFlow()

    private val _isSavingOrUploading = MutableStateFlow(false)
    val isSavingOrUploading: StateFlow<Boolean> = _isSavingOrUploading.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private val _userRole = MutableStateFlow(UserRole.ANONYMOUS)
    val userRole: StateFlow<UserRole> = _userRole.asStateFlow()

    private companion object {
        const val GENERATION_TIMEOUT_MS = 60_000L
    }

    private var paidForPost: Pair<String, Int>? = null

    fun getSavedCardData(): Pair<String, String> =
        preferenceDataSource.getSavedCardNumber() to preferenceDataSource.getSavedCardExpiry()

    fun saveCardData(cardNumber: String, expiry: String) {
        preferenceDataSource.saveCardData(cardNumber, expiry)
    }

    fun clearCardData() {
        preferenceDataSource.clearCardData()
    }

    // Список моих постов
    private val _myPosts = MutableStateFlow<List<Book>>(emptyList())
    val myPosts: StateFlow<List<Book>> = _myPosts.asStateFlow()

    // Пост, который мы редактируем (если key не пустой)
    private val _editPost = MutableStateFlow<Book?>(null)
    val editPost: StateFlow<Book?> = _editPost.asStateFlow()

    // Поток событий UI (тосты, навигация)
    private val _uiEvents = MutableSharedFlow<MyPostsEvent>(replay = 1)
    val uiEvents: SharedFlow<MyPostsEvent> = _uiEvents.asSharedFlow()

    // Пост, который пользователь хочет удалить (для диалога подтверждения)
    private val _postPendingDelete = MutableStateFlow<Book?>(null)
    val postPendingDelete: StateFlow<Book?> = _postPendingDelete.asStateFlow()

    // Чекбокс «Удалить баннер» в диалоге
    private val _deleteBanner = MutableStateFlow(false)
    val deleteBanner: StateFlow<Boolean> = _deleteBanner.asStateFlow()

    // Чтобы заблокировать кнопку во время удаления
    private val _isDeleting = MutableStateFlow(false)
    val isDeleting: StateFlow<Boolean> = _isDeleting.asStateFlow()

    init {
        loadMyPosts()
        loadUserRole()
    }

    private fun loadUserRole() {
        val uid = authStateProvider.currentUser()?.uid ?: return
        viewModelScope.launch {
            userRoleRepo.observeUserRole(uid)
                .catch { _userRole.value = UserRole.ANONYMOUS }
                .collect { _userRole.value = it }
        }
    }

    fun generateDescription(
        title: String,
        imageUri: Uri?,
        existingImageUrl: String?
    ) {
        if (_isGeneratingDescription.value) return
        _isGeneratingDescription.value = true

        viewModelScope.launch {
            try {
                withTimeout(GENERATION_TIMEOUT_MS) {
                    generatePostDescription(title, imageUri, existingImageUrl)
                        .onSuccess { text ->
                            _uiEvents.emit(MyPostsEvent.DescriptionGenerated(text))
                        }
                        .onFailure { error ->
                            emitToast(error.message ?: "Не удалось сгенерировать описание")
                        }
                }
            } catch (e: TimeoutCancellationException) {
                emitToast("Истекло время генерации описания")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitToast(e.message ?: "Не удалось сгенерировать описание")
            } finally {
                _isGeneratingDescription.value = false
            }
        }
    }

    /**
     * Вызывается с карточки поста.
     * Не удаляет сразу, а открывает диалог подтверждения.
     */
    private fun requestDelete(book: Book) {
        _postPendingDelete.value = book
    }

    /**
     * Оставлено для обратной совместимости со старым вызовом delete(book):
     * теперь он тоже только открывает диалог.
     */
   fun delete(book: Book) = requestDelete(book)

    fun dismissDeleteDialog() {
        if (!_isDeleting.value) {
            _postPendingDelete.value = null
        }
    }


    /* fun delete(book: Book) {
        viewModelScope.launch {
            deleteMyPost(book)
                .onSuccess { emitToast("Объявление удалено") }
                .onFailure { emitToast("Ошибка удаления: ${it.message}") }
        }
    }*/
    fun confirmDelete() {
        val book = _postPendingDelete.value ?: return
        if (_isDeleting.value) return

        _isDeleting.value = true
        viewModelScope.launch {
            try {
                deleteMyPost(book)
                    .onSuccess {
                        emitToast("Объявление удалено")
                    }
                    .onFailure {
                        emitToast("Ошибка удаления: ${it.message}")
                    }
            } finally {
                _postPendingDelete.value = null
                _isDeleting.value = false
            }
        }
    }
     fun loadMyPosts() {
        val uid = authStateProvider.currentUser()?.uid ?: return
        viewModelScope.launch {
            observeMyPosts(uid)
                .onEach { posts ->
                    _myPosts.value = posts
                }
               //.onEach { _myPosts.value = it }
                .launchIn(viewModelScope)
        }
    }
    fun loadForEdit(key: String) {
        if (key.isEmpty()) return
        Log.d("MyPostDebug", "loadForEdit: key=$key")
        viewModelScope.launch {
            getMyPost(key).fold(
                onSuccess = { book ->
                    Log.d("MyPostDebug", "loadForEdit: book=$book")
                    if (book == null) {
                        emitToast("Пост не найден")
                        // опционально: onBack() через событие
                    } else {
                        _editPost.value = book
                    }
                },
                onFailure = { error ->

                    emitToast("Ошибка загрузки: ${error.message}")
                }
            )
        }
    }
/*

    fun loadForEdit(key: String) {
        if (key.isEmpty()) return
        viewModelScope.launch {
            getMyPost(key).onSuccess {
                _editPost.value = it
            }.onFailure {
                emitToast("Ошибка загрузки: ${it.message}") } } }
*/


    /**
     * Вызывается с экрана, когда bookKey пуст (создание нового объявления).
     * Берёт последний сохранённый образец и отправляет его в UI через RestoreSample.
     */
    fun loadLatestSampleForNewPost() {
        viewModelScope.launch {
            val uid = authStateProvider.currentUser()?.uid ?: return@launch
            val latest = observeLatestSample(uid) ?: return@launch

            // val latest = observeMyPosts(uid).first().firstOrNull() ?: return@launch
            _uiEvents.emit(MyPostsEvent.RestoreSample(latest.toEditorState()))
        }
    }

    fun savePost(
        state: PostEditorState,
        publish: Boolean,
        paymentAmountRubles: Int? = null,
        saveCard: Boolean = false,
        cardNumber: String? = null,
        cardExpiry: String? = null
    ) {
        if (_isSavingOrUploading.value) return
        _isSavingOrUploading.value = true
        _isPublishing.value = publish

        viewModelScope.launch {
            try {
                var book = state.toBook()
                // 👇 1. ДОСТАЕМ EMAIL ИЗ ПАМЯТИ (PreferenceDataSource) 👇
                val currentUserEmail = preferenceDataSource.getEmail(PreferenceDataSource.EMAIL_KEY, "")
                // 👇 2. ПОДСТАВЛЯЕМ ЕГО В ОБЪЕКТ 👇
                book = book.copy(email = currentUserEmail)
                // Если это РЕДАКТИРОВАНИЕ старого поста:
                _editPost.value?.let { original ->
                    book = book.copy(
                        key = original.key,
                        isUploaded = original.isUploaded,
                        timeStamp = original.timeStamp,
                        // Сохраняем старый email, если он был. Если пустой — берем текущий.
                        email = original.email.ifBlank { currentUserEmail }
                    )
                }
                _editPost.value?.let { original ->
                    book = book.copy(
                        key = original.key,
                        isUploaded = original.isUploaded,
                        timeStamp = original.timeStamp

                    )
                }

                // ---------- 2. Фото ----------
                if (state.imageUri != null) {
                    val base64Image = bitmapEncoder.imageToBase64(state.imageUri)
                    book = book.copy(imageUrl = base64Image)
                } else if (state.existingImageUrl.isNotEmpty()) {
                    book = book.copy(imageUrl = state.existingImageUrl)
                }

                // ---------- 3. Валидация ----------
                val result = validatePost(book)
                if (!result.isValid) {
                    _validationErrors.value = result.errors
                    emitToast("Проверьте заполнение полей")
                    return@launch
                }
                _validationErrors.value = emptyList()

                // ---------- 4. Геокодинг (если включён показ на карте) ----------
                if (state.location) {
                    val coordinates = geocodePostAddress(
                        state.village, state.street, state.house
                    )
                    if (coordinates == null) {
                        android.util.Log.w("MyPostDebug", "Geocode failed")

                        _validationErrors.value = listOf(
                            "Не удалось определить координаты по адресу. " +
                                    "Проверьте населённый пункт, улицу и дом."
                        )
                        emitToast("Не удалось определить координаты по адресу")
                        return@launch
                    }
                    book = book.copy(
                        latitude = coordinates.latitude.toString(),
                        longitude = coordinates.longitude.toString()
                    )
                } else {
                    book = book.copy(latitude = null, longitude = null)
                }

                // ---------- 5. ВСЕГДА сначала сохраняем в Room ----------
                android.util.Log.d("MyPostDebug", "saveSample: book=$book")
                // saveDraft вернёт Book с уже сгенерированным key и isUploaded = false.
                val saveResult = saveMyPost(book)
                android.util.Log.d("MyPostDebug", "saveResult=$saveResult")

                if (saveResult.isFailure) {
                    emitToast("Ошибка сохранения: ${saveResult.exceptionOrNull()?.message}")
                    return@launch
                }
                val saved = saveResult.getOrThrow()
                _editPost.value = saved

                // ---------- 6. Ветвление по кнопке ----------
                if (!publish) {
                    // «Сохранить» → только Room, статус «Образец»
                    emitToast("Объявление сохранено")
                    _uiEvents.emit(MyPostsEvent.NavigateBack)
                } else {
                    val amount = paymentAmountRubles?.takeIf { it > 0 }
                    val alreadyPaid = amount != null &&
                        paidForPost == (saved.key to amount)
                    val paymentResult = if (amount != null && !alreadyPaid) {
                        paymentRepository.startPayment(UserRole.BUSINESS, amount * 100)
                    } else {
                        null
                    }

                    when (paymentResult) {
                        is PaymentResult.Success -> {
                            amount?.let { paidForPost = saved.key to it }
                            if (saveCard && !cardNumber.isNullOrEmpty() && !cardExpiry.isNullOrEmpty()) {
                                saveCardData(cardNumber, cardExpiry)
                            } else {
                                clearCardData()
                            }
                        }
                        is PaymentResult.Error -> {
                            emitToast("Ошибка оплаты: ${paymentResult.message}")
                            return@launch
                        }
                        PaymentResult.Cancelled -> {
                            emitToast("Оплата отменена")
                            return@launch
                        }
                        else -> Unit
                    }

                    // Room уже сохранён, теперь Firebase (+ баннер, если включён)
                    uploadMyPost(saved)
                        .onSuccess {
                            paidForPost = null
                            emitToast("Объявление опубликовано!")
                            _uiEvents.emit(MyPostsEvent.NavigateBack)
                        }
                        .onFailure {
                            emitToast("Ошибка отправки: ${it.message}. Сохранено локально")
                        }
                }
            } catch (error: Exception) {
                emitToast(
                    if (publish) "Ошибка публикации: ${error.message}"
                    else "Ошибка сохранения: ${error.message}"
                )
            } finally {
                _isSavingOrUploading.value = false
                _isPublishing.value = false
            }
        }
    }


    fun upload(book: Book) {
        viewModelScope.launch {
            uploadMyPost(book)
                .onSuccess { emitToast("Объявление опубликовано!") }
                .onFailure { emitToast("Ошибка публикации: ${it.message}") }
        }
    }

   /* fun delete(book: Book) {
        viewModelScope.launch {
            deleteMyPost(book)
                .onSuccess { emitToast("Объявление удалено") }
                .onFailure { emitToast("Ошибка удаления: ${it.message}") }
        }
    }*/

    fun clearValidationErrors() {
        _validationErrors.value = emptyList()
    }
    private suspend fun emitToast(message: String) {
        _uiEvents.emit(MyPostsEvent.Toast(message))
    }

}