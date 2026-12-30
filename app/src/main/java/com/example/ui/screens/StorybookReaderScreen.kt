package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import com.example.audio.AudioPlaybackState
import com.example.audio.AudioStage
import com.example.data.model.AnimalEntity
import com.example.data.model.AnimalHotspot
import com.example.data.model.LocomotionGait
import com.example.data.model.StorybookCatalog
import com.example.data.model.StorybookSpread
import com.example.ui.components.ActorPose
import com.example.ui.components.AnimalSpriteCycle
import com.example.ui.components.LivingAnimalEffects
import com.example.ui.components.SpriteSheetLoader
import com.example.ui.components.StarBurstOverlay
import com.example.ui.components.StorybookAnimalLabelPill
import com.example.ui.components.StorybookSpeechBubble
import com.example.ui.components.WoodenPageNumberBadge
import com.example.ui.components.WoodenStorybookTitleSign
import com.example.ui.components.animals.RealAnimalAssetThumbnail
import com.example.ui.components.computeActorPose
import com.example.ui.components.computeRestPose
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

/**
 * Fullscreen landscape Multi-Layer Interactive Animal Storybook:
 * - Separate EMPTY painted storybook backgrounds (ZERO stretching, ZERO ghosts!)
 * - 31 separate 4-frame transparent-cutout painted animals (real bending joints, blinking eyes, open mouths!)
 * - Real 5-phase turn-around locomotion: outbound walk/run/hop/fly -> blink & open-mouth call ->
 *   smooth flip turn-around -> forward return journey -> turn back & settle!
 */
@Composable
fun StorybookReaderScreen(
    animals: List<AnimalEntity>,
    audioState: AudioPlaybackState,
    volume: Float,
    starsEnabled: Boolean,
    spreadIndex: Int,
    onSelectSpread: (Int) -> Unit,
    onTapAnimal: (AnimalEntity) -> Unit,
    onOpenVolume: () -> Unit,
    onOpenParents: () -> Unit
) {
    val customAnimals = remember(animals) { animals.filter { !it.isBuiltIn } }
    val totalPages = StorybookCatalog.spreads.size + if (customAnimals.isNotEmpty()) 1 else 0
    val safeIndex = spreadIndex.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val animalsById = remember(animals) { animals.associateBy { it.id } }

    var lastTappedId by remember(safeIndex) { mutableStateOf<String?>(null) }
    var animCounter by remember(safeIndex) { mutableIntStateOf(0) }
    var flipForward by remember { mutableStateOf(true) }
    var showToc by remember { mutableStateOf(false) }

    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1F2B1C))
    ) {
        AnimatedContent(
            targetState = safeIndex,
            transitionSpec = {
                (fadeIn(tween(300)) + scaleIn(tween(380, easing = FastOutSlowInEasing), initialScale = 0.97f)) togetherWith
                    (fadeOut(tween(220)) + scaleOut(tween(240), targetScale = 0.98f))
            },
            label = "book_page_flip",
            modifier = Modifier.fillMaxSize()
        ) { pageIdx ->
            val pageFlipAngle = remember(pageIdx) { Animatable(0f) }
            LaunchedEffect(pageIdx) {
                pageFlipAngle.snapTo(if (flipForward) 20f else -20f)
                pageFlipAngle.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationY = pageFlipAngle.value
                        cameraDistance = 16f * density.density
                    },
                contentAlignment = Alignment.Center
            ) {
                if (pageIdx < StorybookCatalog.spreads.size) {
                    val spread = StorybookCatalog.spreads[pageIdx]
                    LayeredSpriteSpread(
                        spread = spread,
                        animalsById = animalsById,
                        audioState = audioState,
                        lastTappedId = lastTappedId,
                        animCounter = animCounter,
                        starsEnabled = starsEnabled,
                        onTapAnimal = { animal ->
                            lastTappedId = animal.id
                            animCounter++
                            onTapAnimal(animal)
                        }
                    )
                } else {
                    CustomAnimalsBookSpread(
                        customAnimals = customAnimals,
                        audioState = audioState,
                        starsEnabled = starsEnabled,
                        onTapAnimal = { animal ->
                            lastTappedId = animal.id
                            animCounter++
                            onTapAnimal(animal)
                        }
                    )
                }
            }
        }

        // Slim corner edge controls inside safeDrawing insets so artwork fills 100% edge-to-edge
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            SlimEdgeControlButton(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                contentDescription = "Daftar Isi",
                onClick = { showToc = true },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 2.dp, top = 2.dp)
                    .testTag("book_toc_button")
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 2.dp, top = 2.dp)
            ) {
                SlimEdgeControlButton(
                    icon = if (volume <= 0.01f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Pengaturan Suara",
                    onClick = onOpenVolume,
                    modifier = Modifier.testTag("book_volume_button")
                )
                SlimEdgeControlButton(
                    icon = Icons.Rounded.Lock,
                    contentDescription = "Area Orang Tua",
                    onClick = onOpenParents,
                    containerColor = Color(0xFFFFF0B8).copy(alpha = 0.88f),
                    modifier = Modifier.testTag("book_parents_button")
                )
            }

            if (totalPages > 1) {
                SlimEdgeControlButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Halaman Sebelumnya",
                    onClick = {
                        flipForward = false
                        onSelectSpread((safeIndex - 1 + totalPages) % totalPages)
                    },
                    iconSize = 26.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 2.dp)
                        .testTag("book_prev_button")
                )

                SlimEdgeControlButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Halaman Berikutnya",
                    onClick = {
                        flipForward = true
                        onSelectSpread((safeIndex + 1) % totalPages)
                    },
                    iconSize = 26.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 2.dp)
                        .testTag("book_next_button")
                )
            }
        }
    }

    if (showToc) {
        TableOfContentsDialog(
            currentIndex = safeIndex,
            customCount = customAnimals.size,
            onSelectPage = { idx ->
                flipForward = idx >= safeIndex
                onSelectSpread(idx)
                showToc = false
            },
            onDismiss = { showToc = false }
        )
    }
}

@Composable
private fun SlimEdgeControlButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFFFFF9E6).copy(alpha = 0.84f),
    iconColor: Color = Color(0xFF5D3410),
    iconSize: androidx.compose.ui.unit.Dp = 20.dp
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(containerColor)
                .border(1.5.dp, Color(0xFF9C5B21).copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun LayeredSpriteSpread(
    spread: StorybookSpread,
    animalsById: Map<String, AnimalEntity>,
    audioState: AudioPlaybackState,
    lastTappedId: String?,
    animCounter: Int,
    starsEnabled: Boolean,
    onTapAnimal: (AnimalEntity) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    // Decode & chroma-key all 4-frame sprite sheets for the active spread in parallel off main thread
    val spriteCycles = remember(spread.id) { mutableStateMapOf<String, AnimalSpriteCycle>() }
    LaunchedEffect(spread.id) {
        spread.hotspots.forEach { hs ->
            val cached = SpriteSheetLoader.getCached(hs.spriteSheetRes)
            if (cached != null) {
                spriteCycles[hs.animalId] = cached
            } else {
                launch {
                    val loaded = SpriteSheetLoader.load(context.resources, hs.spriteSheetRes, hs.chromaKey)
                    if (loaded != null) {
                        spriteCycles[hs.animalId] = loaded
                    }
                }
            }
        }
    }

    // One 3.8s full turn-around locomotion clock running strictly for the tapped animal
    val actorClock = remember(spread.id) { Animatable(0f) }
    LaunchedEffect(animCounter) {
        if (animCounter > 0 && lastTappedId != null) {
            actorClock.snapTo(0f)
            actorClock.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 3800, easing = LinearEasing)
            )
        }
    }

    val activeHotspot: AnimalHotspot? = remember(spread, lastTappedId) {
        lastTappedId?.let { id -> spread.hotspots.firstOrNull { it.animalId == id } }
    }
    val activeAnimal: AnimalEntity? = activeHotspot?.let { animalsById[it.animalId] }
    val isPlayingActive = activeAnimal != null &&
        audioState.activeAnimalId == activeAnimal.id &&
        audioState.stage != AudioStage.IDLE
    val isAnimActive = activeHotspot != null && (actorClock.value > 0f && actorClock.value < 1f || isPlayingActive)

    val effectiveProgress = when {
        actorClock.value > 0f && actorClock.value < 1f -> actorClock.value
        isPlayingActive -> 0.48f + (audioState.mouthAmplitude.coerceIn(0f, 1f) * 0.04f)
        else -> 0f
    }

    // Compute live poses for all animals (untouched animals stay 100% still at rest pose!)
    val posesById: Map<String, ActorPose> = spread.hotspots.associate { hs ->
        val isThisActive = isAnimActive && activeHotspot?.animalId == hs.animalId
        val pose = if (isThisActive) {
            computeActorPose(
                hs = hs,
                progress = effectiveProgress,
                isPlayingAudio = isPlayingActive,
                mouthAmplitude = if (isPlayingActive) audioState.mouthAmplitude else 0f
            )
        } else {
            computeRestPose(hs)
        }
        hs.animalId to pose
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F2E8))
    ) {
        val bookW = constraints.maxWidth.toFloat()
        val bookH = constraints.maxHeight.toFloat()

        // Match ContentScale.Crop geometry for 3:2 painted spreads so EVERY animal stays locked to its scene landmark with ZERO stretching!
        val imgAspect = 1.5f
        val viewAspect = if (bookH > 0f) bookW / bookH else imgAspect
        val sceneW: Float
        val sceneH: Float
        val sceneOffX: Float
        val sceneOffY: Float
        if (viewAspect >= imgAspect) {
            sceneW = bookW
            sceneH = bookW / imgAspect
            sceneOffX = 0f
            sceneOffY = (bookH - sceneH) * 0.5f
        } else {
            sceneH = bookH
            sceneW = bookH * imgAspect
            sceneOffX = (bookW - sceneW) * 0.5f
            sceneOffY = 0f
        }

        val edgePadX = with(density) { 10.dp.toPx() }
        val topSafePx = with(density) { 6.dp.toPx() }
        val bottomLabelSafePx = with(density) { 34.dp.toPx() }
        val labelHalfWPx = with(density) { 42.dp.roundToPx() }
        val labelHalfHPx = with(density) { 14.dp.roundToPx() }

        // Helper mapping normalized 3:2 scene coordinates into exact full-frame screen pixels
        fun mapX(nx: Float) = sceneOffX + nx * sceneW
        fun mapY(ny: Float) = sceneOffY + ny * sceneH

        // Clamp a moving/resting actor vertically & horizontally so ultra-wide phones never slice off heads or feet
        fun computeActorRect(hs: AnimalHotspot, pose: ActorPose, aspect: Float): Triple<Int, Int, Pair<Float, Float>> {
            val actorHPx = hs.displayHeightFrac * sceneH
            val actorWPx = actorHPx * aspect
            val rawLeft = mapX(pose.centerX) - actorWPx * 0.5f
            val rawBottom = mapY(pose.bottomY)
            val clampedBottom = rawBottom.coerceIn(
                (actorHPx + topSafePx).coerceAtMost(bookH),
                (bookH - with(density) { 12.dp.toPx() }).coerceAtLeast(actorHPx)
            )
            val clampedLeft = rawLeft.coerceIn(-actorWPx * 0.12f, (bookW - actorWPx * 0.88f).coerceAtLeast(0f))
            return Triple(
                clampedLeft.roundToInt(),
                (clampedBottom - actorHPx).roundToInt(),
                actorWPx to actorHPx
            )
        }

        // LAYER 1: 100% FULL-FRAME CLEAN EMPTY painted storybook background (ZERO borders, ZERO stretching!)
        Image(
            painter = painterResource(spread.imageRes),
            contentDescription = spread.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Sort hotspots back-to-front by feet baseline Y so foreground animals (e.g. singa) always sit in front of background animals (e.g. gajah)
        val depthSortedHotspots = remember(spread.hotspots) {
            spread.hotspots.sortedBy { it.anchorBottomY }
        }

        // LAYER 2: Realistic Ground Contact Shadows underneath EVERY animal (shrink & soften when airborne!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            depthSortedHotspots.forEach { hs ->
                if (hs.gait == LocomotionGait.BRANCH_SWING) return@forEach
                val animal = animalsById[hs.animalId] ?: return@forEach
                if (!animal.hasImage) return@forEach
                val pose = posesById[hs.animalId] ?: return@forEach
                val cycle = spriteCycles[hs.animalId]
                val aspect = cycle?.aspectRatio ?: 1.15f
                val actorH = hs.displayHeightFrac * sceneH
                val actorW = actorH * aspect
                val shadowScale = (1f - pose.liftAmount * 0.56f).coerceIn(0.32f, 1.05f)
                val baseAlpha = if (hs.gait == LocomotionGait.WALL_SCURRY) 0.16f else 0.28f
                val shadowAlpha = (baseAlpha - pose.liftAmount * 0.14f).coerceIn(0.05f, 0.30f)
                val sw = actorW * 0.72f * shadowScale
                val sh = (actorH * 0.12f * shadowScale).coerceAtLeast(7f)
                val sx = mapX(pose.centerX)
                val rawGroundY = mapY(hs.anchorBottomY)
                val sy = rawGroundY.coerceIn(
                    (actorH + topSafePx).coerceAtMost(bookH),
                    (bookH - with(density) { 12.dp.toPx() }).coerceAtLeast(actorH)
                ) - sh * 0.25f
                drawOval(
                    color = Color(0xFF1A280A).copy(alpha = shadowAlpha),
                    topLeft = Offset(sx - sw * 0.5f, sy - sh * 0.5f),
                    size = Size(sw, sh)
                )
            }
        }

        // LAYER 3: Clean Name Pills placed IN FRONT of every animal!
        depthSortedHotspots.forEach { hs ->
            val animal = animalsById[hs.animalId] ?: return@forEach
            val isThisActive = isAnimActive && activeHotspot?.animalId == hs.animalId
            val pillX = (mapX(hs.labelCx).roundToInt() - labelHalfWPx)
                .coerceIn(edgePadX.roundToInt(), (bookW - with(density) { 92.dp.toPx() }).roundToInt().coerceAtLeast(0))
            val pillY = (mapY(hs.labelCy).roundToInt() - labelHalfHPx)
                .coerceIn(topSafePx.roundToInt(), (bookH - bottomLabelSafePx).roundToInt().coerceAtLeast(0))
            StorybookAnimalLabelPill(
                text = animal.name,
                isActive = isThisActive,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTapAnimal(animal)
                },
                modifier = Modifier
                    .offset { IntOffset(x = pillX, y = pillY) }
                    .zIndex(if (isThisActive) 13f else 9f)
                    .testTag("spread_label_${animal.id}")
            )
        }

        // LAYER 4: Separate 4-frame transparent painted Animal Actors (depth-ordered so singa sits cleanly ahead of gajah!)
        depthSortedHotspots.forEach { hs ->
            val animal = animalsById[hs.animalId] ?: return@forEach
            val pose = posesById[hs.animalId] ?: return@forEach
            val isThisActive = isAnimActive && activeHotspot?.animalId == hs.animalId
            val customFile = remember(animal.customImagePath) {
                animal.customImagePath?.let { File(it) }?.takeIf { it.exists() }
            }
            val cycle = spriteCycles[hs.animalId]
            val aspect = cycle?.aspectRatio ?: 1.15f
            val (leftPx, topPx, dims) = computeActorRect(hs, pose, aspect)
            val actorWPx = dims.first
            val actorHPx = dims.second
            val depthZ = if (isThisActive) 8f else (1f + hs.anchorBottomY * 3f)

            Box(
                modifier = Modifier
                    .zIndex(depthZ)
                    .offset { IntOffset(leftPx, topPx) }
                    .size(
                        width = with(density) { actorWPx.coerceAtLeast(48f).toDp() },
                        height = with(density) { actorHPx.coerceAtLeast(48f).toDp() }
                    )
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 0.88f)
                        scaleX = pose.scaleX * pose.scaleMag * pose.squashX
                        scaleY = pose.scaleMag * pose.squashY
                        rotationZ = pose.rotationDeg
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTapAnimal(animal)
                        }
                    )
                    .testTag("spread_animal_${animal.id}"),
                contentAlignment = Alignment.BottomCenter
            ) {
                if (customFile != null) {
                    val req = remember(customFile.absolutePath) {
                        ImageRequest.Builder(context)
                            .data(customFile)
                            .decoderFactory(SvgDecoder.Factory())
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = req,
                        contentDescription = animal.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (animal.hasImage && cycle != null) {
                    val frameBmp = cycle.frames[pose.frameIndex.coerceIn(0, cycle.frames.lastIndex)]
                    Image(
                        bitmap = frameBmp.asImageBitmap(),
                        contentDescription = animal.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (isThisActive) {
                    StarBurstOverlay(
                        triggerKey = animCounter,
                        enabled = starsEnabled,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // LAYER 5: Full-spread synchronized locomotion FX pixel-locked to the cropped scene box!
        val currentActiveHs = activeHotspot
        val activePose = currentActiveHs?.let { posesById[it.animalId] }
        if (isAnimActive && currentActiveHs != null && activePose != null) {
            LivingAnimalEffects(
                hotspot = currentActiveHs,
                pose = activePose,
                animProgress = effectiveProgress,
                mouthAmplitude = if (isPlayingActive) audioState.mouthAmplitude else 0f,
                sceneOffsetX = sceneOffX,
                sceneOffsetY = sceneOffY,
                sceneWidth = sceneW,
                sceneHeight = sceneH,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(12f)
            )
        }

        // LAYER 6: Clean wooden title sign & safe-inset page badges
        val titleX = (mapX(spread.titleCx).roundToInt() - with(density) { 118.dp.roundToPx() })
            .coerceIn(with(density) { 58.dp.roundToPx() }, (bookW - with(density) { 246.dp.toPx() }).roundToInt().coerceAtLeast(0))
        val titleY = (mapY(spread.titleCy).roundToInt() - with(density) { 30.dp.roundToPx() })
            .coerceIn(with(density) { 8.dp.roundToPx() }, (bookH - with(density) { 80.dp.toPx() }).roundToInt().coerceAtLeast(0))
        WoodenStorybookTitleSign(
            title = spread.title,
            subtitle = spread.subtitle,
            modifier = Modifier
                .zIndex(3f)
                .offset { IntOffset(x = titleX, y = titleY) }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .zIndex(3f)
        ) {
            WoodenPageNumberBadge(
                pageNumber = spread.leftPageNumber,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 10.dp)
            )
            WoodenPageNumberBadge(
                pageNumber = spread.rightPageNumber,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 10.dp)
            )
        }

        // LAYER 7: Dynamic speech bubble hovering above the moving animal while active
        if (activeHotspot != null && activeAnimal != null && activePose != null) {
            val missingAudio = !activeAnimal.hasAudio
            val activeAspect = spriteCycles[activeHotspot.animalId]?.aspectRatio ?: 1.15f
            val (_, activeTopPx, _) = computeActorRect(activeHotspot, activePose, activeAspect)
            AnimatedVisibility(
                visible = isAnimActive,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier
                    .zIndex(14f)
                    .offset {
                        val targetX = mapX(activePose.centerX).roundToInt() - with(density) { 64.dp.roundToPx() }
                        val targetY = activeTopPx - with(density) { 52.dp.roundToPx() }
                        IntOffset(
                            x = targetX.coerceIn(10, (bookW - with(density) { 136.dp.toPx() }).roundToInt().coerceAtLeast(10)),
                            y = targetY.coerceIn(10, (bookH - with(density) { 54.dp.toPx() }).roundToInt().coerceAtLeast(10))
                        )
                    }
            ) {
                val text = when {
                    missingAudio -> "Audio belum lengkap"
                    audioState.activeAnimalId == activeAnimal.id && audioState.stage == AudioStage.SPEAKING_NAME -> activeAnimal.name
                    else -> activeAnimal.soundText
                }
                StorybookSpeechBubble(text = text, isWarning = missingAudio)
            }
        }

        // Tactile center book spine fold shadow
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(16.dp)
                .fillMaxHeight()
                .zIndex(15f)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.13f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
private fun TableOfContentsDialog(
    currentIndex: Int,
    customCount: Int,
    onSelectPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = Color(0xFFFFFBF0),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Daftar Isi Buku", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF472106))
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup",
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .padding(12.dp)
                )
            }
        },
        text = {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(StorybookCatalog.spreads.indices.toList()) { idx ->
                    val sp = StorybookCatalog.spreads[idx]
                    val selected = idx == currentIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(142.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) Color(0xFFFFE58F) else Color.White)
                            .border(
                                width = if (selected) 2.5.dp else 1.2.dp,
                                color = if (selected) Color(0xFFC96A08) else Color(0xFFE5D4B7),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable { onSelectPage(idx) }
                            .padding(8.dp)
                            .testTag("toc_page_${sp.id}")
                    ) {
                        Image(
                            painter = painterResource(sp.imageRes),
                            contentDescription = sp.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.5f)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = sp.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF472106),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Hal. ${sp.leftPageNumber}–${sp.rightPageNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF7A5328)
                        )
                    }
                }
                if (customCount > 0) {
                    val cIdx = StorybookCatalog.spreads.size
                    val selected = cIdx == currentIndex
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .width(142.dp)
                                .height(138.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (selected) Color(0xFFFFE58F) else Color.White)
                                .border(
                                    width = if (selected) 2.5.dp else 1.2.dp,
                                    color = if (selected) Color(0xFFC96A08) else Color(0xFFE5D4B7),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable { onSelectPage(cIdx) }
                                .padding(8.dp)
                        ) {
                            Text("Hewan Tambahan", style = MaterialTheme.typography.labelLarge, color = Color(0xFF472106))
                            Spacer(Modifier.height(4.dp))
                            Text("$customCount hewan", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF7A5328))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
private fun CustomAnimalsBookSpread(
    customAnimals: List<AnimalEntity>,
    audioState: AudioPlaybackState,
    starsEnabled: Boolean,
    onTapAnimal: (AnimalEntity) -> Unit
) {
    var localTrigger by remember { mutableIntStateOf(0) }
    var tappedId by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFB5EBFF), Color(0xFFE7FAFF), Color(0xFF9DE06F), Color(0xFF6BC24C))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            WoodenStorybookTitleSign(
                title = "Hewan Tambahan",
                subtitle = "Hewan baru yang ditambahkan orang tua."
            )
            Spacer(Modifier.height(14.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(customAnimals, key = { it.id }) { animal ->
                    val isPlaying = audioState.activeAnimalId == animal.id && audioState.stage != AudioStage.IDLE
                    Box(
                        modifier = Modifier
                            .width(156.dp)
                            .fillMaxHeight()
                            .clickable {
                                tappedId = animal.id
                                localTrigger++
                                onTapAnimal(animal)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(modifier = Modifier.size(126.dp), contentAlignment = Alignment.Center) {
                                RealAnimalAssetThumbnail(
                                    animal = animal,
                                    showLabelIfMissing = true,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(20.dp))
                                )
                                if (isPlaying) {
                                    StarBurstOverlay(
                                        triggerKey = if (tappedId == animal.id) localTrigger else 0,
                                        enabled = starsEnabled,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            StorybookAnimalLabelPill(
                                text = animal.name,
                                isActive = isPlaying,
                                onClick = {
                                    tappedId = animal.id
                                    localTrigger++
                                    onTapAnimal(animal)
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
