package com.kodex.guide.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.kodex.guide.ui.db.BookConverter

@Entity(tableName ="books")
@TypeConverters(BookConverter::class)
data class Book(
    val id: Int = 0,
    @PrimaryKey
    val key: String ="",
    val title: String ="",
    val description: String ="",
    val price: Int = 0,
    val email: String = "",
    val telephone: String = "",
    val openingHours: String = "",
    val categoryIndex: Int = BookCategories.OTHER.id,
    val imageUrl: String = "",
    val gallery: String = "",
    val address: String = "",
    val isAuthor: Boolean = false,
    val authorRole: Int = 0,  // ✅ Роль автора (UserRole.level)
    val publishPeriod: Int = 1,
    val timeStamp: Long = System.currentTimeMillis(),
    val deleteDate: Long = System.currentTimeMillis(),
    val village: String = "",
    val street: String = "",
    val house: String = "",
    val flat: String = "",
    val location: Boolean = false,
    val delivery: Boolean = false,
    val payment: Boolean = false,
    val ratingsList: List<Int> = emptyList(),
    val averageRating: Double = 0.0,
    val ratingCount: Int = 0,
    val ratingSum: Double = 0.0,
    val reportCount: Int = 0,
    val latitude: String? = null,
    val longitude: String? = null,
    val searchTitle: String = title.lowercase(),
    val authorUid: String = "",
    val isUploaded: Boolean = false,
    val isBanner: Boolean = false,
    val frame: Boolean = false,
    val bannerTextTopLeft: String = "",
    val bannerTextTopRight: String = "",
    val bannerTextBottomLeft: String = "",
    val bannerPublishDate: Long = 0,
    val bannerExpireDate: Long = 0,

    )