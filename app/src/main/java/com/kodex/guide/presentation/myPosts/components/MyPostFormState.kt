package com.kodex.guide.presentation.myPosts.components

import android.net.Uri
import com.kodex.guide.domain.model.BookCategories

// Добавьте это в файл с экраном
data class MyPostFormState(
    val title: String = "",
    val description: String = "",
    val price: String = "",
    val telephone: String = "",
    val category: BookCategories = BookCategories.SERVICES,
    val village: String = "",
    val street: String = "",
    val house: String = "",
    val flat: String = "",
    val delivery: Boolean = false,
    val payment: Boolean = false,
    val location: Boolean = false,
    val publishPeriod: Int = 1,
    val openingHoursFrom: String = "09:00",
    val openingHoursTo: String = "20:00",
    val isFrame: Boolean = false,
    val isBanner: Boolean = false,
    val bannerTextTopLeft: String = "",
    val bannerTextTopRight: String = "",
    val bannerTextBottomLeft: String = "",
    val imageUri: Uri? = null,
    val existingImageUrl: String = ""
)