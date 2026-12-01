package com.kodex.guide.presentation.myPosts.components
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import com.kodex.guide.ui.theme.ColorBlue
import androidx.compose.runtime.Composable
import com.kodex.guide.presentation.components.ConsentButton
import com.kodex.guide.ui.theme.Orange

@Composable
 fun FrameAndBannerDialog(
    promotion: PromotionType,
    publishPeriodDays: Long,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {

    val priceForThirtyDays = when (promotion) {
        PromotionType.FRAME -> 1600
        PromotionType.BANNER -> 5000
    }
    val priceForSelectedPeriod = when (promotion) {
        PromotionType.FRAME -> priceForPeriod(1600, publishPeriodDays)
        PromotionType.BANNER -> priceForPeriod(5000, publishPeriodDays)
    }
    val promotionName = when (promotion) {
        PromotionType.FRAME -> "рамку"
        PromotionType.BANNER -> "баннер"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Подключить $promotionName?") },
        text = {
            Column {
                Text("Цена за 30 дней: $priceForThirtyDays ₽")
                Text("Стоимость за $publishPeriodDays дней: $priceForSelectedPeriod ₽")
            }
        },
        confirmButton = {
            ConsentButton(
                confirmText = "Подключить",
                onConfirm = onConfirm,
                dismissText = "Отмена",
                onDismiss = onDismiss,
                confirmContainerColor = ColorBlue,
                dismissContainerColor = Orange,
                dismissAsOutlined = true,
                shape = RoundedCornerShape(50.dp)
            )
        }
    )
}

