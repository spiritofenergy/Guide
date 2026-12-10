package com.kodex.guide.presentation.myPosts.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kodex.guide.R
import com.kodex.guide.presentation.components.ActionSheetButton
import com.kodex.guide.ui.theme.ColorBlue
import com.kodex.guide.ui.theme.Orange

@Composable
fun MyPostEditorContent(
    padding: PaddingValues,
    formState: MyPostFormState,
    onFormStateChange: (MyPostFormState) -> Unit,
    canEditWorkingHours: Boolean,
    isGeneratingDescription: Boolean,
    isSavingOrUploading: Boolean,
    isPublishing: Boolean,
    publishPeriodArrayRes: Int,
    onGenerateDescription: () -> Unit,
    onPickImage: () -> Unit,
    onTakePhoto: () -> Unit,
    onPromotionRequest: (PromotionType) -> Unit,
    onSaveDraft: () -> Unit,
    onPublishClick: () -> Unit,

) {
    val scrollState = rememberScrollState()
    val categoryNames = stringArrayResource(id = R.array.category_add)
    val workingHoursFromNames = stringArrayResource(id = R.array.working_hours_from)
    val workingHoursToNames = stringArrayResource(id = R.array.working_hours_to)

    // Локальные состояния для Dropdown (можно тоже вынести в ViewModel)
    var categoryExpanded by remember { mutableStateOf(false) }
    var publishPeriodExpanded by remember { mutableStateOf(false) }
    var openingHoursFromExpanded by remember { mutableStateOf(false) }
    var openingHoursToExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(scrollState).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Фото-блок
        Box(
            modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center) {
            when {
                formState.imageUri != null -> AsyncImage(model = formState.imageUri,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop)
                formState.existingImageUrl.isNotEmpty() && !formState.existingImageUrl.startsWith("http") -> {
                    val bitmap = decodeBase64ToBitmap(formState.existingImageUrl)
                    if (bitmap != null) Image(bitmap = bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Image(painter = painterResource(id = R.drawable.placeholder_color),
                        contentDescription = null, modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop)
                }
                formState.existingImageUrl.isNotEmpty() -> AsyncImage(model = formState.existingImageUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else -> Image(painter = painterResource(id = R.drawable.placeholder_color), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }

        PhotoSection(onGalleryClick = onPickImage, onCameraClick = onTakePhoto)

        // Заголовок
        OutlinedTextField(
            value = formState.title,
            onValueChange = { onFormStateChange(formState.copy(title = it.capitalizeFirst())) },
            label = { Text("Заголовок") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // AI Кнопка
        Row(modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            horizontalArrangement = if (isGeneratingDescription) Arrangement.Center else Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically) {
            if (isGeneratingDescription) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 4.dp, color = ColorBlue)
                Spacer(Modifier.width(8.dp))
                Text("Генерация…", color = ColorBlue)
            } else {
                TextButton(enabled = formState.title.isNotBlank(),
                    onClick = onGenerateDescription, colors = ButtonDefaults.textButtonColors(contentColor = ColorBlue,
                        disabledContentColor = ColorBlue)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Сгенерировать описание AI")
                }
            }
        }

        // Описание
        OutlinedTextField(
            value = formState.description,
            onValueChange = { onFormStateChange(formState.copy(description = it.capitalizeFirst())) },
            label = { Text("Описание") },
            modifier = Modifier.fillMaxWidth().height(120.dp),
            maxLines = 5
        )

        // Цена и Телефон
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = formState.price,
                onValueChange = { onFormStateChange(formState.copy(price = it.filter { c -> c.isDigit() })) },
                label = { Text("Цена") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = formState.telephone,
                onValueChange = { onFormStateChange(formState.copy(telephone = it.capitalizeFirst())) },
                label = { Text("Телефон") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }

        CategoryDropdown(
            formState.category,
            categoryExpanded,
            categoryNames,
            onCategoryChange = { onFormStateChange(formState.copy(category = it)); categoryExpanded = false },
            onExpandedChange = { categoryExpanded = it }
        )

        AddressSection(
            formState.village, { onFormStateChange(formState.copy(village = it.capitalizeFirst())) },
            formState.street, { onFormStateChange(formState.copy(street = it.capitalizeFirst())) },
            formState.house, { onFormStateChange(formState.copy(house = it)) },
            formState.flat, { onFormStateChange(formState.copy(flat = it)) },
            formState.location, { onFormStateChange(formState.copy(location = it)) }
        )

        // Период публикации + время работы
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                PublishPeriodDropdown(
                    formState.publishPeriod, publishPeriodExpanded,
                    stringArrayResource(id = publishPeriodArrayRes),
                    onPeriodChange = { onFormStateChange(formState.copy(publishPeriod = it)); publishPeriodExpanded = false },
                    onExpandedChange = { publishPeriodExpanded = it }
                )
            }
            if (canEditWorkingHours) {
                Box(modifier = Modifier.weight(1f)) {
                    WorkingHoursDropdown(
                        value = formState.openingHoursFrom, label = "с", names = workingHoursFromNames,
                        expanded = openingHoursFromExpanded,
                        onValueChange = { onFormStateChange(formState.copy(openingHoursFrom = it)) },
                        onExpandedChange = { openingHoursFromExpanded = it }
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    WorkingHoursDropdown(
                        value = formState.openingHoursTo, label = "до", names = workingHoursToNames,
                        expanded = openingHoursToExpanded,
                        onValueChange = { onFormStateChange(formState.copy(openingHoursTo = it)) },
                        onExpandedChange = { openingHoursToExpanded = it }
                    )
                }
            }
        }

        OptionsSection(
            formState.delivery, { onFormStateChange(formState.copy(delivery = it)) },
            formState.payment, { onFormStateChange(formState.copy(payment = it)) }
        )

        // Промо-секции
        FrameSection(
            isFrame = formState.isFrame,
            onIsFrameChange = { enabled -> if (enabled) onPromotionRequest(PromotionType.FRAME) else onFormStateChange(formState.copy(isFrame = false)) }
        )

        BannerSection(
            isBanner = formState.isBanner,
            onIsBannerChange = { enabled -> if (enabled) onPromotionRequest(PromotionType.BANNER) else onFormStateChange(formState.copy(isBanner = false)) },
            bannerTextTopLeft = formState.bannerTextTopLeft,
            onBannerTextTopLeftChange = { onFormStateChange(formState.copy(bannerTextTopLeft = it)) },
            bannerTextTopRight = formState.bannerTextTopRight,
            onBannerTextTopRightChange = { onFormStateChange(formState.copy(bannerTextTopRight = it)) },
            bannerTextBottomLeft = formState.bannerTextBottomLeft,
            onBannerTextBottomLeftChange = { onFormStateChange(formState.copy(bannerTextBottomLeft = it)) }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Кнопки внизу
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionSheetButton(
                text = if (isSavingOrUploading && !isPublishing) "Сохранение…" else "Сохранить",
                icon = Icons.Default.Star,
                containerColor = Orange,
                enabled = !isSavingOrUploading,
                isLoading = isSavingOrUploading && !isPublishing,
                loadingText = "Сохранение…",
                onClick = onSaveDraft,
                modifier = Modifier.weight(1f)
            )
            ActionSheetButton(
                text = if (isSavingOrUploading && isPublishing) "Отправка…" else "Отправить",
                icon = Icons.Default.Star,
                containerColor = ColorBlue,
                enabled = !isSavingOrUploading,
                isLoading = isSavingOrUploading && isPublishing,
                loadingText = "Отправка…",
                onClick = onPublishClick,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}