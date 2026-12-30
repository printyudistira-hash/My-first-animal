package com.example.ui.components.animals

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ImageNotSupported
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import com.example.data.model.AnimalEntity
import com.example.data.model.StorybookCatalog
import com.example.ui.components.SpriteSheetLoader
import java.io.File

/**
 * Renders an animal's transparent cutout thumbnail (no geometric cartoons, no emoji):
 * 1) Parent-uploaded transparent PNG / SVG file from internal offline storage
 * 2) Clean Frame 0 from the animal's 4-frame painted sprite sheet
 * 3) Honest "Gambar belum diunggah" status when a custom animal lacks an image
 */
@Composable
fun RealAnimalAssetThumbnail(
    animal: AnimalEntity,
    modifier: Modifier = Modifier,
    showLabelIfMissing: Boolean = false
) {
    val context = LocalContext.current
    val customFile = remember(animal.customImagePath) {
        animal.customImagePath?.let { File(it) }?.takeIf { it.exists() }
    }

    if (customFile != null) {
        val request = remember(customFile.absolutePath) {
            ImageRequest.Builder(context)
                .data(customFile)
                .decoderFactory(SvgDecoder.Factory())
                .crossfade(true)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = animal.name,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
        return
    }

    val match = remember(animal.id) { StorybookCatalog.findSpreadAndHotspot(animal.id) }
    if (match != null && !animal.visualId.isNullOrBlank()) {
        val hs = match.second
        var frameBmp by remember(hs.spriteSheetRes) {
            mutableStateOf(SpriteSheetLoader.getCached(hs.spriteSheetRes)?.frames?.firstOrNull())
        }
        LaunchedEffect(hs.spriteSheetRes) {
            if (frameBmp == null) {
                val loaded = SpriteSheetLoader.load(context.resources, hs.spriteSheetRes, hs.chromaKey, targetFrameMaxDim = 220)
                frameBmp = loaded?.frames?.firstOrNull()
            }
        }
        val bmp = frameBmp
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = animal.name,
                contentScale = ContentScale.Fit,
                modifier = modifier.padding(4.dp)
            )
        } else {
            Box(modifier = modifier.background(animal.category.containerColor))
        }
        return
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.88f))
            .border(1.5.dp, animal.category.accentColor.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ImageNotSupported,
                contentDescription = "Gambar belum diunggah",
                tint = animal.category.accentColor,
                modifier = Modifier.size(if (showLabelIfMissing) 38.dp else 26.dp)
            )
            if (showLabelIfMissing) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Gambar belum diunggah",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
