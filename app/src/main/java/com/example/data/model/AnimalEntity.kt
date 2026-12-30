package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "animals")
data class AnimalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val shortDescription: String,
    val soundText: String,
    val categoryKey: String,
    val animationStyleKey: String,
    val visualId: String?,
    val soundProfileId: String?,
    val customImagePath: String?,
    val customAudioPath: String?,
    val accentColorHex: Long,
    val isBuiltIn: Boolean,
    val displayOrder: Int
) {
    val category: AnimalCategory
        get() = AnimalCategory.fromKey(categoryKey)

    val animationStyle: AnimationStyle
        get() = AnimationStyle.fromKey(animationStyleKey)

    val hasImage: Boolean
        get() = !customImagePath.isNullOrBlank() || !visualId.isNullOrBlank()

    val hasAudio: Boolean
        get() = !customAudioPath.isNullOrBlank() || !soundProfileId.isNullOrBlank()

    val assetStatus: AssetStatus
        get() = when {
            hasImage && hasAudio -> AssetStatus.COMPLETE
            !hasImage && !hasAudio -> AssetStatus.MISSING_BOTH
            !hasImage -> AssetStatus.MISSING_IMAGE
            else -> AssetStatus.MISSING_AUDIO
        }
}
