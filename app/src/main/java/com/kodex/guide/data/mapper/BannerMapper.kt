package com.kodex.guide.data.mapper

import com.kodex.guide.data.model.BannerDTO
import com.kodex.guide.data.source.local.BannerEntity
import com.kodex.guide.domain.model.Banner
import com.kodex.guide.domain.model.BookCategories

fun Banner.toEntity(): BannerEntity {
    return BannerEntity(
        id = this.id,
        key = this.key,
        postKey = this.postKey,
        imageUrl = this.imageUrl,
        authorRole = this.authorRole,
        publishPeriod = this.publishPeriod,
        timeStamp = this.timeStamp,
        deleteDate = this.deleteDate,
        authorUid = this.authorUid,
        isUploaded = this.isUploaded,
        isBanner = this.isBanner,
        bannerTextTopLeft = this.bannerTextTopLeft,
        bannerTextTopRight = this.bannerTextTopRight,
        bannerTextBottomLeft = this.bannerTextBottomLeft,
        bannerPublishDate = this.bannerPublishDate,
        bannerExpireDate = this.bannerExpireDate
    )
}

fun BannerEntity.toDomain(): Banner {
    return Banner(
        id = this.id,
        key = this.key,
        postKey = this.postKey,
        imageUrl = this.imageUrl,
        authorRole = this.authorRole,
        publishPeriod = this.publishPeriod,
        timeStamp = this.timeStamp,
        deleteDate = this.deleteDate,
        authorUid = this.authorUid,
        isUploaded = this.isUploaded,
        isBanner = this.isBanner,
        bannerTextTopLeft = this.bannerTextTopLeft,
        bannerTextTopRight = this.bannerTextTopRight,
        bannerTextBottomLeft = this.bannerTextBottomLeft,
        bannerPublishDate = this.bannerPublishDate,
        bannerExpireDate = this.bannerExpireDate
    )
}

fun Banner.toDTO(): BannerDTO {
    return BannerDTO(
        id = this.id,
        key = this.key,
        telephone = this.telephone,
        postKey = this.postKey,
        categoryIndex = this.categoryIndex.id,
        imageUrl = this.imageUrl,
        authorRole = this.authorRole,
        publishPeriod = this.publishPeriod,
        timeStamp = this.timeStamp,
        deleteDate = this.deleteDate,
        authorUid = this.authorUid,
        isUploaded = this.isUploaded,
        isBanner = this.isBanner,
        bannerTextTopLeft = this.bannerTextTopLeft,
        bannerTextTopRight = this.bannerTextTopRight,
        bannerTextBottomLeft = this.bannerTextBottomLeft,
        bannerPublishDate = this.bannerPublishDate,
        bannerExpireDate = this.bannerExpireDate
    )
}

fun BannerDTO.toDomain(): Banner {
    return Banner(
        id = this.id,
        key = this.key,
        telephone = this.telephone,
        postKey = this.postKey,
        categoryIndex = BookCategories.entries.find { it.id == this.categoryIndex } ?: BookCategories.OTHER,
        imageUrl = this.imageUrl,
        authorRole = this.authorRole,
        publishPeriod = this.publishPeriod,
        timeStamp = this.timeStamp,
        deleteDate = this.deleteDate,
        authorUid = this.authorUid,
        isUploaded = this.isUploaded,
        isBanner = this.isBanner,
        bannerTextTopLeft = this.bannerTextTopLeft,
        bannerTextTopRight = this.bannerTextTopRight,
        bannerTextBottomLeft = this.bannerTextBottomLeft,
        bannerPublishDate = this.bannerPublishDate,
        bannerExpireDate = this.bannerExpireDate
    )
}