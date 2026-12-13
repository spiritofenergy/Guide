package com.kodex.guide.presentation.detailScreen.states

import com.kodex.guide.domain.model.Book
import com.kodex.guide.domain.model.RatingData
import com.kodex.guide.presentation.events.DetailUiEvents

data class DetailsUiState(
    val isLoading: Boolean = false,
    val comments: List<RatingData> = emptyList(),
    val ratingData: RatingData = RatingData(),
    val error: String? = null,

    val book: Book? = null,
    val showRateDialog: Boolean = false,
    val ratingDataToShow: RatingData = RatingData(),
    val showCommentDialog: Boolean = false,

    val navigationEvent: DetailUiEvents.DetailUiEvent.DetailsNavigationEvent? = null,

    // NEW
    val showLoginDialog: Boolean = false,
    val isSubmittingRating: Boolean = false,
    val ratingError: String? = null,

    )