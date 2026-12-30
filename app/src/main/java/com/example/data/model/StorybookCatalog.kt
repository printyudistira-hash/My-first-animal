package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R
import com.example.ui.components.SpriteChromaKey

/**
 * Clean multi-layer storybook actor definition for every animal on its empty background spread.
 * Coordinates are normalized (0f..1f) relative to the 3:2 open-book spread.
 */
data class AnimalHotspot(
    val animalId: String,
    val expectedAssetFile: String,
    @DrawableRes val spriteSheetRes: Int,
    val chromaKey: SpriteChromaKey = SpriteChromaKey.GREEN,
    val anchorCenterX: Float,        // Resting horizontal center (0f..1f)
    val anchorBottomY: Float,        // Resting feet/baseline Y (0f..1f)
    val displayHeightFrac: Float,    // Natural height relative to spread height (0f..1f)
    val facingDir: Float = 1f,       // +1f right, -1f left (sprites are drawn facing RIGHT)
    val travelRangeX: Float = 0.24f, // Real open-scene travel distance (positive, along facingDir)
    val travelArcY: Float = 0.0f,    // Peak vertical arc height (negative = upward hop/flight)
    val labelCx: Float,
    val labelCy: Float,
    val bubbleCx: Float,
    val bubbleCy: Float,
    val gait: LocomotionGait = LocomotionGait.HEAVY_WALK,
    val motionDescription: String = "Berjalan mantap",
    // Keep legacy compatibility fields so helper consumers keep working cleanly
    val showLabelPill: Boolean = true,
    val left: Float = (anchorCenterX - displayHeightFrac * 0.45f).coerceIn(0f, 1f),
    val top: Float = (anchorBottomY - displayHeightFrac).coerceIn(0f, 1f),
    val right: Float = (anchorCenterX + displayHeightFrac * 0.45f).coerceIn(0f, 1f),
    val bottom: Float = anchorBottomY.coerceIn(0f, 1f)
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

enum class LocomotionGait {
    HEAVY_WALK,       // Sapi, Gajah: slow weighty 4-leg march
    SCUTTLE_FLUTTER,  // Ayam: brisk steps + fluttering wing hop
    TROTTING_SKIP,    // Domba, Babi: cheerful bouncy trot/skip
    PRANCE_RUN,       // Kambing: nimble high-stepping prancing run
    WADDLE_WALK,      // Bebek: classic side-to-side rolling waddle march
    PROWL_RUN,        // Kucing, Singa, Harimau: standing crouched prowl & playful bounding run
    BOUNDING_RUN,     // Anjing: energetic puppy running & mid-air leaping
    FLY_ARC,          // Burung: lifts off perch, soars high across the sky, turns & glides back
    GALLOP,           // Kuda, Zebra: fast authentic galloping run
    BIG_HOP,          // Kelinci, Katak: deep crouch, full stretch parabolic jump, squash land
    LONG_STRIDE_WALK, // Jerapah: tall graceful long-legged walk
    BRANCH_SWING,     // Monyet: playful leaping/swinging bounce near tree branch
    LUMBER_WALK,      // Beruang: warm standing heavy bear walk
    SLITHER_GLIDE,    // Ular: coiled rest -> uncoils into smooth S-wave slithering forward!
    STOMP_MARCH,      // Dinosaurus: mighty two-legged stomping T-Rex march
    WALL_SCURRY       // Tokek, Cicak: quick climbing scurry across wall/beam with gentle tail sway
}

data class StorybookSpread(
    val id: String,
    val title: String,
    val subtitle: String,
    val tabLabel: String,
    val leftPageNumber: String,
    val rightPageNumber: String,
    @DrawableRes val imageRes: Int,       // CLEAN EMPTY painted background layer!
    val backgroundAssetName: String,
    val hasEmbeddedTitleAndLabels: Boolean = false,
    val titleCx: Float,
    val titleCy: Float,
    val hotspots: List<AnimalHotspot>
)

object StorybookCatalog {
    val spreads: List<StorybookSpread> = listOf(
        // Spread 1: Clean Empty Farm Spread + 6 Separate 4-Frame Painted Actors (Hal. 8–9)
        StorybookSpread(
            id = "farm",
            title = "Hewan Peternakan",
            subtitle = "Di peternakan, kita bisa menemukan banyak hewan.",
            tabLabel = "Peternakan",
            leftPageNumber = "8",
            rightPageNumber = "9",
            imageRes = R.drawable.bg_storybook_farm_1798591406294,
            backgroundAssetName = "background_peternakan.png",
            hasEmbeddedTitleAndLabels = false,
            titleCx = 0.24f,
            titleCy = 0.13f,
            hotspots = listOf(
                AnimalHotspot(
                    animalId = "sapi",
                    expectedAssetFile = "sapi.png",
                    spriteSheetRes = R.drawable.sheet_sapi_painted_1798591484435,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.17f, anchorBottomY = 0.66f, displayHeightFrac = 0.40f,
                    facingDir = 1f, travelRangeX = 0.24f, travelArcY = 0f,
                    labelCx = 0.17f, labelCy = 0.68f,
                    bubbleCx = 0.17f, bubbleCy = 0.24f,
                    gait = LocomotionGait.HEAVY_WALK,
                    motionDescription = "Berjalan 4-frame, berkedip & melenguh"
                ),
                AnimalHotspot(
                    animalId = "ayam",
                    expectedAssetFile = "ayam.png",
                    spriteSheetRes = R.drawable.sheet_ayam_1798591460131,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.44f, anchorBottomY = 0.61f, displayHeightFrac = 0.27f,
                    facingDir = -1f, travelRangeX = 0.20f, travelArcY = -0.055f,
                    labelCx = 0.44f, labelCy = 0.63f,
                    bubbleCx = 0.44f, bubbleCy = 0.30f,
                    gait = LocomotionGait.SCUTTLE_FLUTTER,
                    motionDescription = "Berlari kecil, terbang kepak & berkokok"
                ),
                AnimalHotspot(
                    animalId = "domba",
                    expectedAssetFile = "domba.png",
                    spriteSheetRes = R.drawable.sheet_domba_1798591460001,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.25f, anchorBottomY = 0.88f, displayHeightFrac = 0.31f,
                    facingDir = 1f, travelRangeX = 0.26f, travelArcY = -0.045f,
                    labelCx = 0.25f, labelCy = 0.90f,
                    bubbleCx = 0.25f, bubbleCy = 0.52f,
                    gait = LocomotionGait.TROTTING_SKIP,
                    motionDescription = "Berlari lincah melompat & mengembik"
                ),
                AnimalHotspot(
                    animalId = "kambing",
                    expectedAssetFile = "kambing.png",
                    spriteSheetRes = R.drawable.sheet_kambing_1798591461502,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.67f, anchorBottomY = 0.56f, displayHeightFrac = 0.35f,
                    facingDir = -1f, travelRangeX = 0.24f, travelArcY = -0.050f,
                    labelCx = 0.67f, labelCy = 0.58f,
                    bubbleCx = 0.67f, bubbleCy = 0.18f,
                    gait = LocomotionGait.PRANCE_RUN,
                    motionDescription = "Berlari berjingkrak & berbalik arah"
                ),
                AnimalHotspot(
                    animalId = "bebek",
                    expectedAssetFile = "bebek.png",
                    spriteSheetRes = R.drawable.sheet_bebek_1798591461347,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.61f, anchorBottomY = 0.86f, displayHeightFrac = 0.28f,
                    facingDir = 1f, travelRangeX = 0.22f, travelArcY = -0.025f,
                    labelCx = 0.61f, labelCy = 0.88f,
                    bubbleCx = 0.61f, bubbleCy = 0.54f,
                    gait = LocomotionGait.WADDLE_WALK,
                    motionDescription = "Berjalan goyang bebek & mengepak"
                ),
                AnimalHotspot(
                    animalId = "babi",
                    expectedAssetFile = "babi.png",
                    spriteSheetRes = R.drawable.sheet_babi_1798591461864,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.85f, anchorBottomY = 0.81f, displayHeightFrac = 0.30f,
                    facingDir = -1f, travelRangeX = 0.26f, travelArcY = -0.035f,
                    labelCx = 0.85f, labelCy = 0.83f,
                    bubbleCx = 0.85f, bubbleCy = 0.45f,
                    gait = LocomotionGait.TROTTING_SKIP,
                    motionDescription = "Berlari kecil gembira & bersuara"
                )
            )
        ),

        // Spread 2: Clean Empty Backyard Pets Spread + 5 Separate 4-Frame Actors (Hal. 10–11)
        StorybookSpread(
            id = "pets",
            title = "Hewan Peliharaan",
            subtitle = "Teman lucu yang hidup dekat dengan kita.",
            tabLabel = "Peliharaan",
            leftPageNumber = "10",
            rightPageNumber = "11",
            imageRes = R.drawable.bg_storybook_pets_1798591433308,
            backgroundAssetName = "background_peliharaan.png",
            hasEmbeddedTitleAndLabels = false,
            titleCx = 0.22f,
            titleCy = 0.13f,
            hotspots = listOf(
                AnimalHotspot(
                    animalId = "kucing",
                    expectedAssetFile = "kucing.png",
                    spriteSheetRes = R.drawable.sheet_kucing_1798591483104,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.16f, anchorBottomY = 0.66f, displayHeightFrac = 0.33f,
                    facingDir = 1f, travelRangeX = 0.25f, travelArcY = -0.045f,
                    labelCx = 0.16f, labelCy = 0.68f,
                    bubbleCx = 0.16f, bubbleCy = 0.28f,
                    gait = LocomotionGait.PROWL_RUN,
                    motionDescription = "Berjalan, menerkam & mengeong"
                ),
                AnimalHotspot(
                    animalId = "anjing",
                    expectedAssetFile = "anjing.png",
                    spriteSheetRes = R.drawable.sheet_anjing_1798591484415,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.34f, anchorBottomY = 0.88f, displayHeightFrac = 0.32f,
                    facingDir = 1f, travelRangeX = 0.28f, travelArcY = -0.060f,
                    labelCx = 0.34f, labelCy = 0.90f,
                    bubbleCx = 0.34f, bubbleCy = 0.52f,
                    gait = LocomotionGait.BOUNDING_RUN,
                    motionDescription = "Berlari ceria melompat & menggonggong"
                ),
                AnimalHotspot(
                    animalId = "burung",
                    expectedAssetFile = "burung.png",
                    spriteSheetRes = R.drawable.sheet_burung_1798591486460,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.60f, anchorBottomY = 0.58f, displayHeightFrac = 0.25f,
                    facingDir = -1f, travelRangeX = 0.28f, travelArcY = -0.24f,
                    labelCx = 0.60f, labelCy = 0.60f,
                    bubbleCx = 0.60f, bubbleCy = 0.28f,
                    gait = LocomotionGait.FLY_ARC,
                    motionDescription = "Terbang tinggi melintasi langit & berkicau"
                ),
                AnimalHotspot(
                    animalId = "kuda",
                    expectedAssetFile = "kuda.png",
                    spriteSheetRes = R.drawable.sheet_kuda_1798591486448,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.80f, anchorBottomY = 0.54f, displayHeightFrac = 0.43f,
                    facingDir = -1f, travelRangeX = 0.28f, travelArcY = -0.055f,
                    labelCx = 0.80f, labelCy = 0.56f,
                    bubbleCx = 0.80f, bubbleCy = 0.10f,
                    gait = LocomotionGait.GALLOP,
                    motionDescription = "Berlari derap kencang (gallop) & meringkik"
                ),
                AnimalHotspot(
                    animalId = "kelinci",
                    expectedAssetFile = "kelinci.png",
                    spriteSheetRes = R.drawable.sheet_kelinci_1798591487816,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.81f, anchorBottomY = 0.88f, displayHeightFrac = 0.31f,
                    facingDir = -1f, travelRangeX = 0.26f, travelArcY = -0.14f,
                    labelCx = 0.81f, labelCy = 0.90f,
                    bubbleCx = 0.81f, bubbleCy = 0.52f,
                    gait = LocomotionGait.BIG_HOP,
                    motionDescription = "Melompat jauh melengkung & tersenyum"
                )
            )
        ),

        // Spread 3: Clean Empty Jungle Savanna Spread + 6 Separate 4-Frame Actors (Hal. 12–13)
        StorybookSpread(
            id = "jungle",
            title = "Hewan Hutan",
            subtitle = "Ayo kenali hewan hebat di alam bebas!",
            tabLabel = "Hutan",
            leftPageNumber = "12",
            rightPageNumber = "13",
            imageRes = R.drawable.bg_storybook_jungle_clean_1798591456312,
            backgroundAssetName = "background_hutan.png",
            hasEmbeddedTitleAndLabels = false,
            titleCx = 0.22f,
            titleCy = 0.13f,
            hotspots = listOf(
                AnimalHotspot(
                    animalId = "singa",
                    expectedAssetFile = "singa.png",
                    spriteSheetRes = R.drawable.sheet_singa_1798591512498,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.14f, anchorBottomY = 0.88f, displayHeightFrac = 0.34f,
                    facingDir = 1f, travelRangeX = 0.28f, travelArcY = -0.060f,
                    labelCx = 0.14f, labelCy = 0.90f,
                    bubbleCx = 0.14f, bubbleCy = 0.50f,
                    gait = LocomotionGait.PROWL_RUN,
                    motionDescription = "Berjalan gagah, berlari & mengaum"
                ),
                AnimalHotspot(
                    animalId = "gajah",
                    expectedAssetFile = "gajah.png",
                    spriteSheetRes = R.drawable.sheet_gajah_1798591513063,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.27f, anchorBottomY = 0.68f, displayHeightFrac = 0.36f,
                    facingDir = 1f, travelRangeX = 0.22f, travelArcY = 0f,
                    labelCx = 0.27f, labelCy = 0.70f,
                    bubbleCx = 0.27f, bubbleCy = 0.28f,
                    gait = LocomotionGait.HEAVY_WALK,
                    motionDescription = "Melangkah berat & meniup belalai"
                ),
                AnimalHotspot(
                    animalId = "jerapah",
                    expectedAssetFile = "jerapah.png",
                    spriteSheetRes = R.drawable.sheet_jerapah_1798591512097,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.44f, anchorBottomY = 0.66f, displayHeightFrac = 0.48f,
                    facingDir = 1f, travelRangeX = 0.22f, travelArcY = 0f,
                    labelCx = 0.44f, labelCy = 0.68f,
                    bubbleCx = 0.44f, bubbleCy = 0.14f,
                    gait = LocomotionGait.LONG_STRIDE_WALK,
                    motionDescription = "Melangkah anggun berleher panjang"
                ),
                AnimalHotspot(
                    animalId = "monyet",
                    expectedAssetFile = "monyet.png",
                    spriteSheetRes = R.drawable.sheet_monyet_1798591512990,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.76f, anchorBottomY = 0.46f, displayHeightFrac = 0.31f,
                    facingDir = -1f, travelRangeX = 0.22f, travelArcY = -0.095f,
                    labelCx = 0.76f, labelCy = 0.48f,
                    bubbleCx = 0.76f, bubbleCy = 0.11f,
                    gait = LocomotionGait.BRANCH_SWING,
                    motionDescription = "Melompat & berayun riang di dahan"
                ),
                AnimalHotspot(
                    animalId = "zebra",
                    expectedAssetFile = "zebra.png",
                    spriteSheetRes = R.drawable.sheet_zebra_1798591513949,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.64f, anchorBottomY = 0.78f, displayHeightFrac = 0.36f,
                    facingDir = -1f, travelRangeX = 0.28f, travelArcY = -0.055f,
                    labelCx = 0.64f, labelCy = 0.80f,
                    bubbleCx = 0.64f, bubbleCy = 0.36f,
                    gait = LocomotionGait.GALLOP,
                    motionDescription = "Berlari derap cepat & berbalik arah"
                ),
                AnimalHotspot(
                    animalId = "harimau",
                    expectedAssetFile = "harimau.png",
                    spriteSheetRes = R.drawable.sheet_harimau_1798591514738,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.86f, anchorBottomY = 0.88f, displayHeightFrac = 0.33f,
                    facingDir = -1f, travelRangeX = 0.28f, travelArcY = -0.060f,
                    labelCx = 0.86f, labelCy = 0.90f,
                    bubbleCx = 0.86f, bubbleCy = 0.50f,
                    gait = LocomotionGait.PROWL_RUN,
                    motionDescription = "Berlari mengendap, melompat & mengaum"
                )
            )
        ),

        // Spread 4: Clean Empty Pond & Dino Valley Spread + 4 Separate 4-Frame Actors (Hal. 14–15)
        StorybookSpread(
            id = "water_dino",
            title = "Air & Purba",
            subtitle = "Dari kolam segar hingga hutan dinosaurus!",
            tabLabel = "Air & Purba",
            leftPageNumber = "14",
            rightPageNumber = "15",
            imageRes = R.drawable.bg_storybook_water_clean_1798591457958,
            backgroundAssetName = "background_air_purba.png",
            hasEmbeddedTitleAndLabels = false,
            titleCx = 0.45f,
            titleCy = 0.115f,
            hotspots = listOf(
                AnimalHotspot(
                    animalId = "beruang",
                    expectedAssetFile = "beruang.png",
                    spriteSheetRes = R.drawable.sheet_beruang_1798591540300,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.18f, anchorBottomY = 0.50f, displayHeightFrac = 0.33f,
                    facingDir = 1f, travelRangeX = 0.22f, travelArcY = 0f,
                    labelCx = 0.18f, labelCy = 0.52f,
                    bubbleCx = 0.18f, bubbleCy = 0.14f,
                    gait = LocomotionGait.LUMBER_WALK,
                    motionDescription = "Berjalan mantap & mengaum lembut"
                ),
                AnimalHotspot(
                    animalId = "katak",
                    expectedAssetFile = "katak.png",
                    spriteSheetRes = R.drawable.sheet_katak_1798591538358,
                    chromaKey = SpriteChromaKey.MAGENTA,
                    anchorCenterX = 0.15f, anchorBottomY = 0.76f, displayHeightFrac = 0.26f,
                    facingDir = 1f, travelRangeX = 0.24f, travelArcY = -0.17f,
                    labelCx = 0.15f, labelCy = 0.78f,
                    bubbleCx = 0.15f, bubbleCy = 0.44f,
                    gait = LocomotionGait.BIG_HOP,
                    motionDescription = "Melompat tinggi di atas kolam & mengorek"
                ),
                AnimalHotspot(
                    animalId = "ular",
                    expectedAssetFile = "ular.png",
                    spriteSheetRes = R.drawable.sheet_ular_1798591540125,
                    chromaKey = SpriteChromaKey.MAGENTA,
                    anchorCenterX = 0.38f, anchorBottomY = 0.85f, displayHeightFrac = 0.28f,
                    facingDir = -1f, travelRangeX = 0.20f, travelArcY = 0f,
                    labelCx = 0.38f, labelCy = 0.87f,
                    bubbleCx = 0.38f, bubbleCy = 0.52f,
                    gait = LocomotionGait.SLITHER_GLIDE,
                    motionDescription = "Merayap meliuk & menjulurkan lidah"
                ),
                AnimalHotspot(
                    animalId = "dinosaurus",
                    expectedAssetFile = "dinosaurus.png",
                    spriteSheetRes = R.drawable.sheet_dinosaurus_1798591541833,
                    chromaKey = SpriteChromaKey.MAGENTA,
                    anchorCenterX = 0.76f, anchorBottomY = 0.84f, displayHeightFrac = 0.52f,
                    facingDir = -1f, travelRangeX = 0.24f, travelArcY = -0.045f,
                    labelCx = 0.76f, labelCy = 0.86f,
                    bubbleCx = 0.72f, bubbleCy = 0.24f,
                    gait = LocomotionGait.STOMP_MARCH,
                    motionDescription = "Melangkah menghentak bumi & mengaum"
                )
            )
        ),

        // Spread 5: Clean Empty Indonesian Home & Veranda Spread + 5 Separate 4-Frame Actors (Hal. 16–17)
        StorybookSpread(
            id = "home",
            title = "Sekitar Rumah",
            subtitle = "Banyak teman kecil tinggal di dekat kita.",
            tabLabel = "Rumah",
            leftPageNumber = "16",
            rightPageNumber = "17",
            imageRes = R.drawable.bg_storybook_home_v2_1798595763855,
            backgroundAssetName = "background_rumah.png",
            hasEmbeddedTitleAndLabels = false,
            titleCx = 0.76f,
            titleCy = 0.12f,
            hotspots = listOf(
                AnimalHotspot(
                    animalId = "tokek",
                    expectedAssetFile = "tokek.png",
                    spriteSheetRes = R.drawable.sheet_tokek_1798593173671,
                    chromaKey = SpriteChromaKey.MAGENTA,
                    anchorCenterX = 0.27f, anchorBottomY = 0.37f, displayHeightFrac = 0.20f,
                    facingDir = 1f, travelRangeX = 0.22f, travelArcY = 0f,
                    labelCx = 0.27f, labelCy = 0.39f,
                    bubbleCx = 0.27f, bubbleCy = 0.14f,
                    gait = LocomotionGait.WALL_SCURRY,
                    motionDescription = "Merayap di dinding atas & berbunyi to-kek"
                ),
                AnimalHotspot(
                    animalId = "nyamuk",
                    expectedAssetFile = "nyamuk.png",
                    spriteSheetRes = R.drawable.sheet_nyamuk_clean_1798593231776,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.84f, anchorBottomY = 0.62f, displayHeightFrac = 0.17f,
                    facingDir = -1f, travelRangeX = 0.12f, travelArcY = -0.09f,
                    labelCx = 0.84f, labelCy = 0.64f,
                    bubbleCx = 0.84f, bubbleCy = 0.39f,
                    gait = LocomotionGait.FLY_ARC,
                    motionDescription = "Terbang di atas air pot & berdengung"
                ),
                AnimalHotspot(
                    animalId = "cicak",
                    expectedAssetFile = "cicak.png",
                    spriteSheetRes = R.drawable.sheet_cicak_1798593175838,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.44f, anchorBottomY = 0.59f, displayHeightFrac = 0.19f,
                    facingDir = -1f, travelRangeX = 0.18f, travelArcY = -0.015f,
                    labelCx = 0.44f, labelCy = 0.61f,
                    bubbleCx = 0.44f, bubbleCy = 0.34f,
                    gait = LocomotionGait.WALL_SCURRY,
                    motionDescription = "Merayap lincah di tembok & berbunyi cek-cek"
                ),
                AnimalHotspot(
                    animalId = "tikus",
                    expectedAssetFile = "tikus.png",
                    spriteSheetRes = R.drawable.sheet_tikus_1798593176629,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.28f, anchorBottomY = 0.88f, displayHeightFrac = 0.24f,
                    facingDir = 1f, travelRangeX = 0.24f, travelArcY = -0.03f,
                    labelCx = 0.28f, labelCy = 0.90f,
                    bubbleCx = 0.28f, bubbleCy = 0.58f,
                    gait = LocomotionGait.PROWL_RUN,
                    motionDescription = "Berlari cepat di lantai teras & mencicit"
                ),
                AnimalHotspot(
                    animalId = "merpati",
                    expectedAssetFile = "merpati.png",
                    spriteSheetRes = R.drawable.sheet_merpati_1798593197109,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.73f, anchorBottomY = 0.88f, displayHeightFrac = 0.28f,
                    facingDir = -1f, travelRangeX = 0.18f, travelArcY = -0.25f,
                    labelCx = 0.73f, labelCy = 0.90f,
                    bubbleCx = 0.73f, bubbleCy = 0.50f,
                    gait = LocomotionGait.FLY_ARC,
                    motionDescription = "Terbang di halaman & mendekur lembut"
                )
            )
        ),

        // Spread 6: Clean Empty Tropical Backyard Garden Spread + 5 Separate 4-Frame Actors (Hal. 18–19)
        StorybookSpread(
            id = "garden",
            title = "Taman Rumah",
            subtitle = "Ayo dengar suara hewan di halaman!",
            tabLabel = "Taman",
            leftPageNumber = "18",
            rightPageNumber = "19",
            imageRes = R.drawable.bg_storybook_garden_1798593173969,
            backgroundAssetName = "background_taman.png",
            hasEmbeddedTitleAndLabels = false,
            titleCx = 0.25f,
            titleCy = 0.12f,
            hotspots = listOf(
                AnimalHotspot(
                    animalId = "lebah",
                    expectedAssetFile = "lebah.png",
                    spriteSheetRes = R.drawable.sheet_lebah_1798593198893,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.21f, anchorBottomY = 0.56f, displayHeightFrac = 0.22f,
                    facingDir = 1f, travelRangeX = 0.24f, travelArcY = -0.14f,
                    labelCx = 0.21f, labelCy = 0.58f,
                    bubbleCx = 0.21f, bubbleCy = 0.30f,
                    gait = LocomotionGait.FLY_ARC,
                    motionDescription = "Terbang di atas bunga & berdengung bzzz"
                ),
                AnimalHotspot(
                    animalId = "burung_hantu",
                    expectedAssetFile = "burung_hantu.png",
                    spriteSheetRes = R.drawable.sheet_burung_hantu_1798593202901,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.77f, anchorBottomY = 0.37f, displayHeightFrac = 0.31f,
                    facingDir = -1f, travelRangeX = 0.26f, travelArcY = -0.13f,
                    labelCx = 0.77f, labelCy = 0.39f,
                    bubbleCx = 0.77f, bubbleCy = 0.06f,
                    gait = LocomotionGait.FLY_ARC,
                    motionDescription = "Terbang dari dahan mangga & bersuara hu-huu"
                ),
                AnimalHotspot(
                    animalId = "tupai",
                    expectedAssetFile = "tupai.png",
                    spriteSheetRes = R.drawable.sheet_tupai_1798593199939,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.58f, anchorBottomY = 0.65f, displayHeightFrac = 0.29f,
                    facingDir = -1f, travelRangeX = 0.24f, travelArcY = -0.11f,
                    labelCx = 0.58f, labelCy = 0.67f,
                    bubbleCx = 0.58f, bubbleCy = 0.32f,
                    gait = LocomotionGait.BIG_HOP,
                    motionDescription = "Melompat riang di pagar & mengoceh"
                ),
                AnimalHotspot(
                    animalId = "jangkrik",
                    expectedAssetFile = "jangkrik.png",
                    spriteSheetRes = R.drawable.sheet_jangkrik_1798593202187,
                    chromaKey = SpriteChromaKey.MAGENTA,
                    anchorCenterX = 0.34f, anchorBottomY = 0.87f, displayHeightFrac = 0.24f,
                    facingDir = 1f, travelRangeX = 0.22f, travelArcY = -0.14f,
                    labelCx = 0.34f, labelCy = 0.89f,
                    bubbleCx = 0.34f, bubbleCy = 0.58f,
                    gait = LocomotionGait.BIG_HOP,
                    motionDescription = "Melompat di rumput & berbunyi krik-krik"
                ),
                AnimalHotspot(
                    animalId = "angsa",
                    expectedAssetFile = "angsa.png",
                    spriteSheetRes = R.drawable.sheet_angsa_1798593201620,
                    chromaKey = SpriteChromaKey.GREEN,
                    anchorCenterX = 0.74f, anchorBottomY = 0.85f, displayHeightFrac = 0.36f,
                    facingDir = -1f, travelRangeX = 0.26f, travelArcY = -0.025f,
                    labelCx = 0.74f, labelCy = 0.87f,
                    bubbleCx = 0.74f, bubbleCy = 0.44f,
                    gait = LocomotionGait.WADDLE_WALK,
                    motionDescription = "Berjalan goyang gagah & bersuara ngok-ngok"
                )
            )
        )
    )

    fun findSpreadAndHotspot(animalId: String): Pair<StorybookSpread, AnimalHotspot>? {
        for (spread in spreads) {
            val hs = spread.hotspots.firstOrNull { it.animalId == animalId }
            if (hs != null) return spread to hs
        }
        return null
    }
}
