package com.kodex.guide.presentation.myPosts.components


fun priceForPeriod(priceForThirtyDays: Int, periodDays: Long): Int =
    ((priceForThirtyDays.toLong() * periodDays + 29L) / 30L).toInt()

