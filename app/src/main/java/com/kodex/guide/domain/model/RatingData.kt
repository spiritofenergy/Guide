package com.kodex.guide.domain.model


data class RatingData (
    val id: Int? = null,
    val name: String  = "",
    val uid: String  = "",
    val rating: Int? = null,
    val lastRating: Int = 0,
    val message: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val bookId: String = "",
)