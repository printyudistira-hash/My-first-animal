package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppRoute
import com.example.ui.MainViewModel
import com.example.ui.components.ParentalGateDialog
import com.example.ui.components.VolumeControlDialog
import com.example.ui.screens.KenzoMiniZooBootScreen
import com.example.ui.screens.ParentCornerScreen
import com.example.ui.screens.StorybookReaderScreen
import com.example.ui.theme.MyFirstAnimalsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Immersive fullscreen picture-book mode (bars reveal on gentle edge swipe)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        setContent {
            MyFirstAnimalsTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MyFirstAnimalsApp()
                }
            }
        }
    }
}

@Composable
fun MyFirstAnimalsApp(viewModel: MainViewModel = viewModel()) {
    val animals by viewModel.animals.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val route by viewModel.route.collectAsStateWithLifecycle()
    val bootProgress by viewModel.bootProgress.collectAsStateWithLifecycle()
    val spreadIndex by viewModel.spreadIndex.collectAsStateWithLifecycle()
    val showVolume by viewModel.showVolumeDialog.collectAsStateWithLifecycle()
    val showParentGate by viewModel.showParentGate.collectAsStateWithLifecycle()
    val parentMessage by viewModel.parentMessage.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = route,
        transitionSpec = {
            if (initialState is AppRoute.Booting) {
                fadeIn(animationSpec = tween(450)) togetherWith fadeOut(animationSpec = tween(450))
            } else {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
            }
        },
        label = "screen_transition"
    ) { currentRoute ->
        when (currentRoute) {
            is AppRoute.Booting -> {
                KenzoMiniZooBootScreen(
                    bootProgress = bootProgress,
                    onEnterNow = { viewModel.finishBooting() },
                    onTapAnimal = { viewModel.playBootAnimal(it) }
                )
            }

            is AppRoute.Storybook -> {
                StorybookReaderScreen(
                    animals = animals,
                    audioState = audioState,
                    volume = preferences.volume,
                    starsEnabled = preferences.starsEffectEnabled,
                    spreadIndex = spreadIndex,
                    onSelectSpread = { viewModel.selectSpread(it) },
                    onTapAnimal = { viewModel.playAnimal(it) },
                    onOpenVolume = { viewModel.openVolumeDialog() },
                    onOpenParents = { viewModel.requestParentCorner() }
                )
            }

            is AppRoute.ParentCorner -> {
                ParentCornerScreen(
                    animals = animals,
                    preferences = preferences,
                    statusMessage = parentMessage,
                    onConsumeMessage = { viewModel.consumeParentMessage() },
                    onBack = { viewModel.openHome() },
                    onAddAnimal = { name, desc, sound, cat, anim ->
                        viewModel.addNewAnimal(name, desc, sound, cat, anim)
                    },
                    onUploadImage = { animal, uri -> viewModel.uploadImage(animal, uri) },
                    onUploadAudio = { animal, uri -> viewModel.uploadAudio(animal, uri) },
                    onClearImage = { viewModel.clearImage(it) },
                    onRestoreDefaultImage = { viewModel.restoreDefaultImage(it) },
                    onClearAudio = { viewModel.clearAudio(it) },
                    onRestoreDefaultAudio = { viewModel.restoreDefaultAudio(it) },
                    onDeleteAnimal = { viewModel.deleteAnimal(it) },
                    onTestPlay = { viewModel.playAnimal(it) },
                    onToggleTts = { viewModel.setTtsEnabled(it) },
                    onToggleStars = { viewModel.setStarsEnabled(it) },
                    onMaxVolumeChange = { viewModel.setMaxSafeVolume(it) },
                    onResetDefaults = { viewModel.resetAllDefaults() }
                )
            }
        }
    }

    if (showVolume) {
        VolumeControlDialog(
            volume = preferences.volume,
            maxSafeVolume = preferences.maxSafeVolume,
            onVolumeChange = { viewModel.setVolume(it) },
            onDismiss = { viewModel.dismissVolumeDialog() }
        )
    }

    if (showParentGate) {
        ParentalGateDialog(
            onUnlocked = { viewModel.enterParentCornerUnlocked() },
            onDismiss = { viewModel.dismissParentGate() }
        )
    }
}
