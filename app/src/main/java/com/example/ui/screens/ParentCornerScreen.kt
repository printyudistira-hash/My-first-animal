package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppPreferences
import com.example.data.model.AnimalCategory
import com.example.data.model.AnimalEntity
import com.example.data.model.AnimationStyle
import com.example.data.model.AssetStatus
import com.example.data.model.StorybookCatalog
import com.example.ui.components.RoundKidButton
import com.example.ui.components.animals.RealAnimalAssetThumbnail
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.StatusCompleteBg
import com.example.ui.theme.StatusCompleteFg
import com.example.ui.theme.StatusIncompleteBg
import com.example.ui.theme.StatusIncompleteFg
import kotlin.math.roundToInt

/**
 * Parent-only Asset Management & Safety Settings screen.
 * Separated from toddler views by a Parental Gate.
 * Supports:
 * - Adding new animals dynamically without changing code
 * - Uploading PNG transparent / SVG images via zero-permission OpenDocument picker
 * - Uploading MP3 / WAV audio via zero-permission OpenDocument picker
 * - Showing honest asset completeness status (never substitutes another animal's sound)
 */
@Composable
fun ParentCornerScreen(
    animals: List<AnimalEntity>,
    preferences: AppPreferences,
    statusMessage: String?,
    onConsumeMessage: () -> Unit,
    onBack: () -> Unit,
    onAddAnimal: (String, String, String, AnimalCategory, AnimationStyle) -> Unit,
    onUploadImage: (AnimalEntity, android.net.Uri) -> Unit,
    onUploadAudio: (AnimalEntity, android.net.Uri) -> Unit,
    onClearImage: (AnimalEntity) -> Unit,
    onRestoreDefaultImage: (AnimalEntity) -> Unit,
    onClearAudio: (AnimalEntity) -> Unit,
    onRestoreDefaultAudio: (AnimalEntity) -> Unit,
    onDeleteAnimal: (AnimalEntity) -> Unit,
    onTestPlay: (AnimalEntity) -> Unit,
    onToggleTts: (Boolean) -> Unit,
    onToggleStars: (Boolean) -> Unit,
    onMaxVolumeChange: (Float) -> Unit,
    onResetDefaults: () -> Unit
) {
    BackHandler { onBack() }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        if (!statusMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusMessage)
            onConsumeMessage()
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var pendingImageTarget by remember { mutableStateOf<AnimalEntity?>(null) }
    var pendingAudioTarget by remember { mutableStateOf<AnimalEntity?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = pendingImageTarget
        if (uri != null && target != null) {
            onUploadImage(target, uri)
        }
        pendingImageTarget = null
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = pendingAudioTarget
        if (uri != null && target != null) {
            onUploadAudio(target, uri)
        }
        pendingAudioTarget = null
    }

    Scaffold(
        containerColor = CreamBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("parent_add_animal_fab")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah Hewan")
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah Hewan", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 840.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundKidButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    onClick = onBack,
                    size = 50.dp,
                    iconSize = 26.dp,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("parent_back_button")
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pengaturan & Aset",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Area khusus orang tua • 100% offline",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Kelola Hewan (${animals.size})", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("parent_tab_assets")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Suara & Aman", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("parent_tab_audio")
                )
            }

            if (selectedTab == 0) {
                val completeCount = animals.count { it.assetStatus == AssetStatus.COMPLETE }
                val incompleteCount = animals.size - completeCount

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (incompleteCount == 0) StatusCompleteBg else StatusIncompleteBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (incompleteCount == 0) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (incompleteCount == 0) StatusCompleteFg else StatusIncompleteFg
                                )
                                Column {
                                    Text(
                                        text = "$completeCount lengkap • $incompleteCount belum lengkap",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (incompleteCount == 0) StatusCompleteFg else StatusIncompleteFg
                                    )
                                    Text(
                                        text = "Latar belakang dan ${com.example.data.local.DefaultAnimals.list.size} hewan sudah terpisah dengan animasi sprite 4-frame serta rekaman suara asli offline (efek suara khusus untuk Dinosaurus). Anda tetap dapat mengganti gambar atau rekaman MP3/WAV untuk tiap hewan.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    items(animals, key = { it.id }) { animal ->
                        ParentAnimalAssetCard(
                            animal = animal,
                            onTestPlay = { onTestPlay(animal) },
                            onPickImage = {
                                pendingImageTarget = animal
                                imagePicker.launch(arrayOf("image/png", "image/svg+xml", "image/jpeg", "image/webp"))
                            },
                            onPickAudio = {
                                pendingAudioTarget = animal
                                audioPicker.launch(arrayOf("audio/mpeg", "audio/wav", "audio/x-wav", "audio/*"))
                            },
                            onClearImage = { onClearImage(animal) },
                            onRestoreImage = { onRestoreDefaultImage(animal) },
                            onClearAudio = { onClearAudio(animal) },
                            onRestoreAudio = { onRestoreDefaultAudio(animal) },
                            onDelete = { onDeleteAnimal(animal) }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Safety Assurance Card
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = StatusCompleteBg),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = StatusCompleteFg,
                                modifier = Modifier.size(34.dp)
                            )
                            Column {
                                Text(
                                    text = "Aman untuk Anak Usia 1–3 Tahun",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StatusCompleteFg
                                )
                                Text(
                                    text = "Tanpa iklan • Tanpa pembelian dalam aplikasi • Tanpa tautan eksternal • Tanpa akun anak • Bekerja penuh secara offline.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Audio & Visual Controls
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Narasi Bahasa Indonesia", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Urutan: Suara hewan → nama hewan secara pelan & lembut.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = preferences.ttsEnabled,
                                    onCheckedChange = onToggleTts,
                                    modifier = Modifier.testTag("parent_tts_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Efek Bintang Apresiasi", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Bintang kecil melayang lembut saat hewan disentuh.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = preferences.starsEffectEnabled,
                                    onCheckedChange = onToggleStars,
                                    modifier = Modifier.testTag("parent_stars_switch")
                                )
                            }

                            Column {
                                Text(
                                    text = "Batas Volume Aman: ${(preferences.maxSafeVolume * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Mencegah suara terlalu keras bagi telinga balita.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Slider(
                                    value = preferences.maxSafeVolume,
                                    onValueChange = onMaxVolumeChange,
                                    valueRange = 0.25f..1.0f
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("parent_reset_all_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Reset ke ${com.example.data.local.DefaultAnimals.list.size} Hewan Bawaan", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddAnimalDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, desc, soundText, cat, animStyle ->
                onAddAnimal(name, desc, soundText, cat, animStyle)
                showAddDialog = false
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Semua Hewan?", style = MaterialTheme.typography.headlineMedium) },
            text = { Text("Semua hewan tambahan dan file unggahan kustom akan dihapus, lalu dikembalikan ke ${com.example.data.local.DefaultAnimals.list.size} hewan bawaan.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetDefaults()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ParentAnimalAssetCard(
    animal: AnimalEntity,
    onTestPlay: () -> Unit,
    onPickImage: () -> Unit,
    onPickAudio: () -> Unit,
    onClearImage: () -> Unit,
    onRestoreImage: () -> Unit,
    onClearAudio: () -> Unit,
    onRestoreAudio: () -> Unit,
    onDelete: () -> Unit
) {
    val hsInfo = remember(animal.id) { StorybookCatalog.findSpreadAndHotspot(animal.id)?.second }
    val layerModeLabel = when {
        !animal.customImagePath.isNullOrBlank() -> "Gambar kustom"
        hsInfo != null -> "Sprite 4-frame terpisah"
        else -> "Belum ada gambar"
    }
    val audioModeLabel = when {
        !animal.customAudioPath.isNullOrBlank() -> "Rekaman kustom (MP3/WAV)"
        animal.soundProfileId == "dinosaurus" -> "Efek suara bawaan"
        !animal.soundProfileId.isNullOrBlank() -> "Suara asli bawaan"
        else -> "Audio kosong"
    }
    val statusText = when (animal.assetStatus) {
        AssetStatus.COMPLETE -> "$layerModeLabel • $audioModeLabel"
        AssetStatus.MISSING_IMAGE -> "Gambar belum lengkap"
        AssetStatus.MISSING_AUDIO -> "Audio belum lengkap"
        AssetStatus.MISSING_BOTH -> "Gambar & Audio belum lengkap"
    }
    val isComplete = animal.assetStatus == AssetStatus.COMPLETE

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(animal.category.containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    RealAnimalAssetThumbnail(
                        animal = animal,
                        showLabelIfMissing = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = animal.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${animal.category.label} • ${hsInfo?.motionDescription ?: animal.animationStyle.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isComplete) StatusCompleteBg else StatusIncompleteBg
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isComplete) StatusCompleteFg else StatusIncompleteFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                IconButton(onClick = onTestPlay) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Coba suara ${animal.name}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                if (!animal.isBuiltIn) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus ${animal.name}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickImage,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PNG/SVG", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPickAudio,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("MP3/WAV", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            if (animal.isBuiltIn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = if (animal.hasImage) onClearImage else onRestoreImage) {
                        Text(
                            if (animal.customImagePath != null || animal.visualId != null) "Kosongkan Gbr" else "Pulihkan Gbr",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    TextButton(onClick = if (animal.hasAudio) onClearAudio else onRestoreAudio) {
                        Text(
                            if (animal.customAudioPath != null || animal.soundProfileId != null) "Kosongkan Audio" else "Pulihkan Audio",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddAnimalDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, AnimalCategory, AnimationStyle) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var soundText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AnimalCategory.WATER) }
    var selectedAnim by remember { mutableStateOf(AnimationStyle.SWIM_BOB) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Tambah Hewan Baru", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Hewan (cth: Ikan)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_animal_name_input")
                )
                OutlinedTextField(
                    value = soundText,
                    onValueChange = { soundText = it },
                    label = { Text("Teks Bunyi (cth: Blub! Blub!)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Deskripsi singkat") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Kategori", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnimalCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                Text("Animasi", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        AnimationStyle.SWIM_BOB,
                        AnimationStyle.HOP,
                        AnimationStyle.TAIL_WAG,
                        AnimationStyle.WING_FLAP,
                        AnimationStyle.HAPPY_SHAKE
                    ).forEach { style ->
                        FilterChip(
                            selected = selectedAnim == style,
                            onClick = { selectedAnim = style },
                            label = { Text(style.label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                Text(
                    text = "Setelah disimpan, unggah gambar PNG/SVG dan audio MP3/WAV dari daftar hewan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, desc, soundText, selectedCategory, selectedAnim)
                    }
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("add_animal_save_button")
            ) {
                Text("Simpan")
            }
        }
    )
}
