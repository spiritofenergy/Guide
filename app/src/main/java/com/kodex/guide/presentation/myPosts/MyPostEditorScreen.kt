package com.kodex.guide.presentation.myPosts

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kodex.guide.R
import com.kodex.guide.domain.model.BookCategories
import com.kodex.guide.domain.model.PostEditorState
import com.kodex.guide.domain.model.UserRole
import com.kodex.guide.presentation.myPosts.components.FrameAndBannerDialog
import com.kodex.guide.presentation.myPosts.components.MyPostEditorContent
import com.kodex.guide.presentation.myPosts.components.MyPostFormState
import com.kodex.guide.presentation.myPosts.components.PromotionType
import com.kodex.guide.presentation.myPosts.components.ValidationDialog
import com.kodex.guide.presentation.myPosts.components.capitalizeFirst
import com.kodex.guide.presentation.myPosts.components.priceForPeriod
import com.kodex.guide.presentation.payment.PublishPaymentBottomSheet
import kotlinx.coroutines.flow.collectLatest
import java.io.File


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPostEditorScreen(
    viewModel: MyPostsViewModel = hiltViewModel(),
    bookKey: String,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val validationErrors by viewModel.validationErrors.collectAsState()
    val isSavingOrUploading by viewModel.isSavingOrUploading.collectAsStateWithLifecycle()
    val isPublishing by viewModel.isPublishing.collectAsStateWithLifecycle()
    val editPost by viewModel.editPost.collectAsState()
    val isGeneratingDescription by viewModel.isGeneratingDescription.collectAsStateWithLifecycle()
    val userRole by viewModel.userRole.collectAsStateWithLifecycle()
    val canEditWorkingHours = userRole.hasAccessTo(UserRole.BUSINESS)

    // Состояние формы (единый объект)
    var formState by remember { mutableStateOf(MyPostFormState()) }
    var showPaymentSheet by remember { mutableStateOf(false) }
    var pendingPromotion by remember { mutableStateOf<PromotionType?>(null) }

    // Вычисляемые значения
    //  val publishPeriodNames = stringArrayResource(id = R.array.publish_period_user)
 //   val publishPeriodText = publishPeriodNames.getOrNull(formState.publishPeriod - 1) ?: "30"
    // Вычисляемые значения
// 1. Выбираем, какой массив использовать в зависимости от роли
    val publishPeriodArrayRes = when (userRole) {
        UserRole.PREMIUM, UserRole.ADMIN -> R.array.publish_period_premium
        UserRole.BUSINESS -> R.array.publish_period_business
        else -> R.array.publish_period_user
    }

// 2. Загружаем имена (для расчёта цены и дней) — как раньше, но из выбранного массива
    val publishPeriodNames = stringArrayResource(id = publishPeriodArrayRes)
    val publishPeriodText = publishPeriodNames.getOrNull(formState.publishPeriod - 1) ?: "30"

    val publishPeriodDays: Long = publishPeriodText.filter { it.isDigit() }.toLongOrNull() ?: 30L
    val framePrice = if (formState.isFrame) priceForPeriod(1600, publishPeriodDays) else 0
    val bannerPrice = if (formState.isBanner) priceForPeriod(5000, publishPeriodDays) else 0
    val totalPromotionPrice = framePrice + bannerPrice

    // Лаунчеры
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }

    /* val photoUri = remember {
        val file = File(context.cacheDir, "camera_photo_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }*/
   /* val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) formState = formState.copy(imageUri = photoUri)
    }*/
    val takePicture = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            pendingPhotoUri?.let { uri ->
                formState = formState.copy(imageUri = uri)
            }
        }
    }
    // Лямбда, которая создаёт НОВЫЙ файл и URI при каждом клике
    val onTakePhotoClick: () -> Unit = {
        val file = File(
            context.cacheDir,
            "camera_photo_${System.currentTimeMillis()}.jpg"   // ← новый timestamp каждый раз
        )
        val newUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        pendingPhotoUri = newUri
        takePicture.launch(newUri)
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        formState = formState.copy(imageUri = uri)
    }

    // Эффекты (Events, Загрузка данных)
    LaunchedEffect(Unit) {
        viewModel.uiEvents.collectLatest { event ->
            when (event) {
                is MyPostsEvent.Toast -> Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                is MyPostsEvent.NavigateBack -> onSaved()
                is MyPostsEvent.RestoreSample -> {
                    val s = event.state
                    formState = MyPostFormState(
                        title = s.title, description = s.description, price = s.price,
                        telephone = s.telephone, village = s.village, street = s.street,
                        house = s.house, flat = s.flat, category = s.category,
                        payment = s.payment, publishPeriod = s.publishPeriod,
                        openingHoursFrom = s.openingHours.substringBefore("-").trim(),
                        openingHoursTo = s.openingHours.substringAfter("-").trim(),
                        existingImageUrl = s.existingImageUrl,
                        bannerTextTopLeft = s.bannerTextTopLeft, bannerTextTopRight = s.bannerTextTopRight,
                        bannerTextBottomLeft = s.bannerTextBottomLeft
                    )
                }
                is MyPostsEvent.DescriptionGenerated ->
                    formState = formState.copy(description = event.text.capitalizeFirst())
            }
        }
    }

    LaunchedEffect(editPost) {
        editPost?.let { b ->
            formState = MyPostFormState(
                title = b.title, description = b.description, price = b.price.toString(),
                telephone = b.telephone, village = b.village, street = b.street,
                house = b.house, flat = b.flat, category = BookCategories.fromId(b.categoryIndex),
                delivery = b.delivery, payment = b.payment, location = b.location,
                publishPeriod = b.publishPeriod,
                openingHoursFrom = b.openingHours.substringBefore("-").trim(),
                openingHoursTo = b.openingHours.substringAfter("-").trim(),
                existingImageUrl = b.imageUrl, isBanner = b.isBanner,
                bannerTextTopLeft = b.bannerTextTopLeft, bannerTextTopRight = b.bannerTextTopRight,
                bannerTextBottomLeft = b.bannerTextBottomLeft, isFrame = b.frame
            )
        }
    }

    LaunchedEffect(bookKey) {
        if (bookKey.isEmpty()) viewModel.loadLatestSampleForNewPost() else viewModel.loadForEdit(bookKey)
    }

    // Функция сборки текущего стейта для отправки
    val getCurrentState: () -> PostEditorState = {
        val baseTimestamp = editPost?.timeStamp ?: System.currentTimeMillis()
        val calculatedDeleteDate = baseTimestamp + (publishPeriodDays * 24L * 60L * 60L * 1000L)
        PostEditorState(
            title = formState.title, description = formState.description, price = formState.price,
            telephone = formState.telephone, village = formState.village, street = formState.street,
            house = formState.house, flat = formState.flat, category = formState.category,
            delivery = formState.delivery, payment = formState.payment, location = formState.location,
            publishPeriod = formState.publishPeriod,
            openingHours = if (canEditWorkingHours) "${formState.openingHoursFrom} - ${formState.openingHoursTo}" else editPost?.openingHours ?: "",
            deleteDate = calculatedDeleteDate, imageUri = formState.imageUri,
            existingImageUrl = formState.existingImageUrl, frame = formState.isFrame, isBanner = formState.isBanner,
            bannerTextTopLeft = formState.bannerTextTopLeft, bannerTextTopRight = formState.bannerTextTopRight,
            bannerTextBottomLeft = formState.bannerTextBottomLeft, bannerPublishDate = baseTimestamp,
            bannerExpireDate = calculatedDeleteDate
        )
    }

    // ---- СБОРКА UI ----
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (bookKey.isEmpty()) "Новое объявление" else "Редактирование") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } }
            )
        }
    ) { padding ->
        MyPostEditorContent(
            padding = padding,
            formState = formState,
            onFormStateChange = { formState = it },
            canEditWorkingHours = canEditWorkingHours,
            isGeneratingDescription = isGeneratingDescription,
            isSavingOrUploading = isSavingOrUploading,
            isPublishing = isPublishing,
            publishPeriodArrayRes = publishPeriodArrayRes,
            onGenerateDescription = {
                viewModel.generateDescription(formState.title, formState.imageUri, formState.existingImageUrl)
            },
            onPickImage = { pickImage.launch("image/*") },
            //onTakePhoto = { takePicture.launch(photoUri) },
            onTakePhoto = onTakePhotoClick,
            onPromotionRequest = { pendingPromotion = it },
            onSaveDraft = { viewModel.savePost(state = getCurrentState(), publish = false) },
            onPublishClick = { showPaymentSheet = true }
        )
    }

    // ---- ДИАЛОГИ ----
    if (validationErrors.isNotEmpty()) {
        ValidationDialog(
            errors = validationErrors,
            onDismiss = { viewModel.clearValidationErrors() }
        )
    }

    pendingPromotion?.let { promotion ->
        FrameAndBannerDialog(
            promotion = promotion,
            publishPeriodDays = publishPeriodDays,
            onConfirm = {
                if (promotion == PromotionType.FRAME) formState = formState.copy(isFrame = true)
                else formState = formState.copy(isBanner = true)
                pendingPromotion = null
            },
            onDismiss = { pendingPromotion = null }
        )
    }

    if (showPaymentSheet) {
        PublishPaymentBottomSheet(
            viewModel = viewModel,
            postState = getCurrentState(),
            periodDays = publishPeriodDays,
            framePrice = framePrice,
            bannerPrice = bannerPrice,
            totalPrice = totalPromotionPrice,
            isLoading = isSavingOrUploading,
            onDismiss = { if (!isSavingOrUploading) showPaymentSheet = false }
        )
    }
}

