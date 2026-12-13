package com.kodex.guide.presentation.events

import com.kodex.guide.domain.model.RatingData

sealed class DetailUiEvents {
    sealed class DetailUiEvent {
        data class CommentDialogEvent(
            val show: Boolean,
            val ratingData: RatingData?,
        ): DetailUiEvent()
        
        data object HideTariffDialog : DetailUiEvent()
        data object ConsumeNavigationEvent : DetailUiEvent()

        // 👇 ДОБАВИТЬ ВОТ ЭТОТ БЛОК КОДА:
        sealed interface DetailsNavigationEvent {
            data object ToLogin : DetailsNavigationEvent
            data object ToRegister : DetailsNavigationEvent
        }
        data class ShowUserRatingDialogEvent(
            val bookId: String,
        ): DetailUiEvent()

        data class InsertRatingDialogEvent(
            val ratingData: RatingData,
            val bookId: String,
        ): DetailUiEvent()

        data class GetCommentsEvent(
            val bookId: String,
        ): DetailUiEvent()

        object HideUserRatingDialog: DetailUiEvent()
    }

}