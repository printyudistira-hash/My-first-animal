package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AnimalAudioManager
import com.example.audio.AudioPlaybackState
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.PreferencesRepository
import com.example.data.model.AnimalCategory
import com.example.data.model.AnimalEntity
import com.example.data.model.AnimationStyle
import com.example.data.model.StorybookCatalog
import com.example.data.repository.AnimalRepository
import com.example.ui.components.SpriteSheetLoader
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppRoute {
    data object Booting : AppRoute
    data object Storybook : AppRoute
    data object ParentCorner : AppRoute
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repository = AnimalRepository(application, db.animalDao())
    private val prefsRepo = PreferencesRepository(application)
    val audioManager = AnimalAudioManager(application)

    val animals: StateFlow<List<AnimalEntity>> = repository.allAnimals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<AppPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val audioState: StateFlow<AudioPlaybackState> = audioManager.state

    private val _route = MutableStateFlow<AppRoute>(AppRoute.Booting)
    val route: StateFlow<AppRoute> = _route.asStateFlow()

    private val _bootProgress = MutableStateFlow(0f)
    val bootProgress: StateFlow<Float> = _bootProgress.asStateFlow()

    private val _spreadIndex = MutableStateFlow(0)
    val spreadIndex: StateFlow<Int> = _spreadIndex.asStateFlow()

    private val _parentMessage = MutableStateFlow<String?>(null)
    val parentMessage: StateFlow<String?> = _parentMessage.asStateFlow()

    private val _showVolumeDialog = MutableStateFlow(false)
    val showVolumeDialog: StateFlow<Boolean> = _showVolumeDialog.asStateFlow()

    private val _showParentGate = MutableStateFlow(false)
    val showParentGate: StateFlow<Boolean> = _showParentGate.asStateFlow()

    private var lastBootTapMs = 0L

    init {
        val warmUpJob = viewModelScope.launch {
            repository.ensureSeeded()
            val res = getApplication<Application>().resources
            StorybookCatalog.spreads.firstOrNull()?.hotspots?.forEach { hs ->
                runCatching {
                    SpriteSheetLoader.load(res, hs.spriteSheetRes, hs.chromaKey)
                }
            }
        }
        viewModelScope.launch {
            val totalDurationMs = 3200L
            val tickMs = 40L
            val steps = (totalDurationMs / tickMs).toInt()
            for (i in 1..steps) {
                delay(tickMs)
                if (_route.value !is AppRoute.Booting) return@launch
                _bootProgress.value = (i.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
            }
            warmUpJob.join()
            // If a toddler just tapped an animal on the boot screen, let its happy sound finish gently!
            while (_route.value is AppRoute.Booting) {
                val sinceTap = System.currentTimeMillis() - lastBootTapMs
                if (lastBootTapMs == 0L || sinceTap >= 1800L) break
                delay(120L)
            }
            finishBooting()
        }
    }

    fun playBootAnimal(animalId: String) {
        lastBootTapMs = System.currentTimeMillis()
        val match = animals.value.firstOrNull { it.id == animalId } ?: return
        val prefs = preferences.value
        audioManager.playAnimalInteraction(
            animal = match,
            volume = prefs.volume.coerceAtMost(prefs.maxSafeVolume),
            ttsEnabled = false
        )
    }

    fun finishBooting() {
        if (_route.value is AppRoute.Booting) {
            _bootProgress.value = 1f
            _route.value = AppRoute.Storybook
        }
    }

    fun selectSpread(index: Int) {
        audioManager.stopAll()
        _spreadIndex.value = index
    }

    fun openHome() {
        audioManager.stopAll()
        _route.value = AppRoute.Storybook
    }

    fun navigateBack() {
        audioManager.stopAll()
        _route.value = AppRoute.Storybook
    }

    fun requestParentCorner() {
        audioManager.stopAll()
        _showParentGate.value = true
    }

    fun dismissParentGate() {
        _showParentGate.value = false
    }

    fun enterParentCornerUnlocked() {
        _showParentGate.value = false
        _route.value = AppRoute.ParentCorner
    }

    fun openVolumeDialog() {
        _showVolumeDialog.value = true
    }

    fun dismissVolumeDialog() {
        _showVolumeDialog.value = false
    }

    fun animalsForCategory(all: List<AnimalEntity>, categoryKey: String): List<AnimalEntity> {
        return if (categoryKey == "all") all else all.filter { it.categoryKey == categoryKey }
    }

    fun playAnimal(animal: AnimalEntity) {
        val prefs = preferences.value
        audioManager.playAnimalInteraction(
            animal = animal,
            volume = prefs.volume.coerceAtMost(prefs.maxSafeVolume),
            ttsEnabled = prefs.ttsEnabled
        )
    }

    fun setVolume(value: Float) {
        viewModelScope.launch {
            prefsRepo.setVolume(value, preferences.value.maxSafeVolume)
        }
    }

    fun setMaxSafeVolume(value: Float) {
        viewModelScope.launch {
            prefsRepo.setMaxSafeVolume(value)
        }
    }

    fun setTtsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setTtsEnabled(enabled)
        }
    }

    fun setStarsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setStarsEnabled(enabled)
        }
    }

    fun addNewAnimal(
        name: String,
        shortDescription: String,
        soundText: String,
        category: AnimalCategory,
        animationStyle: AnimationStyle
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val nextOrder = (animals.value.maxOfOrNull { it.displayOrder } ?: 20) + 1
            repository.addNewAnimal(
                name = name,
                shortDescription = shortDescription,
                soundText = soundText,
                category = category,
                animationStyle = animationStyle,
                nextOrder = nextOrder
            )
            _parentMessage.value = "Hewan \"$name\" ditambahkan! Unggah gambar & audio agar lengkap."
        }
    }

    fun uploadImage(animal: AnimalEntity, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                repository.saveCustomImage(animal, uri)
            }.onSuccess {
                _parentMessage.value = "Gambar untuk ${animal.name} berhasil disimpan offline."
            }.onFailure {
                _parentMessage.value = "Gagal menyimpan gambar. Coba file PNG atau SVG lain."
            }
        }
    }

    fun uploadAudio(animal: AnimalEntity, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                repository.saveCustomAudio(animal, uri)
            }.onSuccess {
                _parentMessage.value = "Audio untuk ${animal.name} berhasil disimpan offline."
            }.onFailure {
                _parentMessage.value = "Gagal menyimpan audio. Coba file MP3 atau WAV lain."
            }
        }
    }

    fun clearImage(animal: AnimalEntity) {
        viewModelScope.launch {
            repository.clearImageAsset(animal)
            _parentMessage.value = "Gambar ${animal.name} dikosongkan."
        }
    }

    fun restoreDefaultImage(animal: AnimalEntity) {
        viewModelScope.launch {
            repository.restoreDefaultImage(animal)
            _parentMessage.value = "Gambar bawaan ${animal.name} dipulihkan."
        }
    }

    fun clearAudio(animal: AnimalEntity) {
        viewModelScope.launch {
            repository.clearAudioAsset(animal)
            _parentMessage.value = "Audio ${animal.name} dikosongkan."
        }
    }

    fun restoreDefaultAudio(animal: AnimalEntity) {
        viewModelScope.launch {
            repository.restoreDefaultAudio(animal)
            _parentMessage.value = "Audio bawaan ${animal.name} dipulihkan."
        }
    }

    fun deleteAnimal(animal: AnimalEntity) {
        viewModelScope.launch {
            repository.deleteAnimal(animal)
            _parentMessage.value = "${animal.name} telah dihapus."
        }
    }

    fun resetAllDefaults() {
        viewModelScope.launch {
            audioManager.stopAll()
            repository.resetToDefaultAnimals()
            _parentMessage.value = "Semua ${com.example.data.local.DefaultAnimals.list.size} hewan bawaan telah dipulihkan."
        }
    }

    fun consumeParentMessage() {
        _parentMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }
}
