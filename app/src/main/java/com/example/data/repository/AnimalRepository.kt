package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.AnimalDao
import com.example.data.local.DefaultAnimals
import com.example.data.model.AnimalCategory
import com.example.data.model.AnimalEntity
import com.example.data.model.AnimationStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class AnimalRepository(
    private val context: Context,
    private val animalDao: AnimalDao
) {
    val allAnimals: Flow<List<AnimalEntity>> = animalDao.getAllAnimals()

    private val assetsDir: File by lazy {
        File(context.filesDir, "custom_assets").apply { mkdirs() }
    }

    suspend fun ensureSeeded() {
        val currentCount = animalDao.countAnimals()
        if (currentCount == 0) {
            animalDao.insertAll(DefaultAnimals.list)
        } else {
            // Insert any newly added built-in animals without overwriting existing user edits/uploads
            for (animal in DefaultAnimals.list) {
                if (animalDao.getById(animal.id) == null) {
                    animalDao.upsert(animal)
                }
            }
        }
    }

    suspend fun resetToDefaultAnimals() = withContext(Dispatchers.IO) {
        assetsDir.listFiles()?.forEach { it.delete() }
        animalDao.deleteAll()
        animalDao.insertAll(DefaultAnimals.list)
    }

    suspend fun addNewAnimal(
        name: String,
        shortDescription: String,
        soundText: String,
        category: AnimalCategory,
        animationStyle: AnimationStyle,
        nextOrder: Int
    ): AnimalEntity {
        val cleanId = "custom_${name.lowercase().replace(Regex("[^a-z0-9]"), "_")}_${UUID.randomUUID().toString().take(4)}"
        val entity = AnimalEntity(
            id = cleanId,
            name = name.trim(),
            shortDescription = shortDescription.trim().ifEmpty { "Teman hewan baru yang lucu!" },
            soundText = soundText.trim().ifEmpty { "${name.trim()}!" },
            categoryKey = category.key,
            animationStyleKey = animationStyle.key,
            visualId = null, // No substitute image until uploaded!
            soundProfileId = null, // No substitute sound until uploaded!
            customImagePath = null,
            customAudioPath = null,
            accentColorHex = category.accentColor.value.toLong(),
            isBuiltIn = false,
            displayOrder = nextOrder
        )
        animalDao.upsert(entity)
        return entity
    }

    suspend fun saveCustomImage(animal: AnimalEntity, uri: Uri): AnimalEntity =
        withContext(Dispatchers.IO) {
            val ext = resolveExtension(uri, fallback = "png", allowed = listOf("png", "svg", "jpg", "jpeg", "webp"))
            val dest = File(assetsDir, "img_${animal.id}_${System.currentTimeMillis()}.$ext")
            copyUriToFile(uri, dest)
            // Delete previous custom image file if present
            animal.customImagePath?.let { old -> File(old).takeIf { it.exists() }?.delete() }
            val updated = animal.copy(customImagePath = dest.absolutePath)
            animalDao.upsert(updated)
            updated
        }

    suspend fun saveCustomAudio(animal: AnimalEntity, uri: Uri): AnimalEntity =
        withContext(Dispatchers.IO) {
            val ext = resolveExtension(uri, fallback = "mp3", allowed = listOf("mp3", "wav", "m4a", "ogg"))
            val dest = File(assetsDir, "aud_${animal.id}_${System.currentTimeMillis()}.$ext")
            copyUriToFile(uri, dest)
            animal.customAudioPath?.let { old -> File(old).takeIf { it.exists() }?.delete() }
            val updated = animal.copy(customAudioPath = dest.absolutePath)
            animalDao.upsert(updated)
            updated
        }

    suspend fun clearImageAsset(animal: AnimalEntity): AnimalEntity = withContext(Dispatchers.IO) {
        animal.customImagePath?.let { File(it).takeIf { f -> f.exists() }?.delete() }
        val updated = animal.copy(customImagePath = null, visualId = null)
        animalDao.upsert(updated)
        updated
    }

    suspend fun restoreDefaultImage(animal: AnimalEntity): AnimalEntity = withContext(Dispatchers.IO) {
        animal.customImagePath?.let { File(it).takeIf { f -> f.exists() }?.delete() }
        val defaultVisual = DefaultAnimals.list.firstOrNull { it.id == animal.id }?.visualId
        val updated = animal.copy(customImagePath = null, visualId = defaultVisual)
        animalDao.upsert(updated)
        updated
    }

    suspend fun clearAudioAsset(animal: AnimalEntity): AnimalEntity = withContext(Dispatchers.IO) {
        animal.customAudioPath?.let { File(it).takeIf { f -> f.exists() }?.delete() }
        val updated = animal.copy(customAudioPath = null, soundProfileId = null)
        animalDao.upsert(updated)
        updated
    }

    suspend fun restoreDefaultAudio(animal: AnimalEntity): AnimalEntity = withContext(Dispatchers.IO) {
        animal.customAudioPath?.let { File(it).takeIf { f -> f.exists() }?.delete() }
        val defaultProfile = DefaultAnimals.list.firstOrNull { it.id == animal.id }?.soundProfileId
        val updated = animal.copy(customAudioPath = null, soundProfileId = defaultProfile)
        animalDao.upsert(updated)
        updated
    }

    suspend fun deleteAnimal(animal: AnimalEntity) = withContext(Dispatchers.IO) {
        animal.customImagePath?.let { File(it).takeIf { f -> f.exists() }?.delete() }
        animal.customAudioPath?.let { File(it).takeIf { f -> f.exists() }?.delete() }
        animalDao.deleteById(animal.id)
    }

    private fun copyUriToFile(uri: Uri, dest: File) {
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output ->
                input.copyTo(output)
            }
        }
    }

    private fun resolveExtension(uri: Uri, fallback: String, allowed: List<String>): String {
        val mime = context.contentResolver.getType(uri)?.lowercase()
        val fromMime = when {
            mime == null -> null
            mime.contains("svg") -> "svg"
            mime.contains("png") -> "png"
            mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
            mime.contains("webp") -> "webp"
            mime.contains("wav") -> "wav"
            mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
            mime.contains("ogg") -> "ogg"
            mime.contains("mp4") || mime.contains("m4a") -> "m4a"
            else -> null
        }
        if (fromMime != null && fromMime in allowed) return fromMime

        var displayName: String? = null
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                displayName = cursor.getString(0)
            }
        }
        val ext = displayName?.substringAfterLast('.', "")?.lowercase()
        return if (ext != null && ext in allowed) ext else fallback
    }
}
