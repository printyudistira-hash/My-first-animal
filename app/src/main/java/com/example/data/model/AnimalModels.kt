package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.DinoHillBack
import com.example.ui.theme.DinoHillFront
import com.example.ui.theme.DinoSkyBottom
import com.example.ui.theme.DinoSkyTop
import com.example.ui.theme.FarmHillBack
import com.example.ui.theme.FarmHillFront
import com.example.ui.theme.FarmSkyBottom
import com.example.ui.theme.FarmSkyTop
import com.example.ui.theme.JungleHillBack
import com.example.ui.theme.JungleHillFront
import com.example.ui.theme.JungleSkyBottom
import com.example.ui.theme.JungleSkyTop
import com.example.ui.theme.PetFloor
import com.example.ui.theme.PetRug
import com.example.ui.theme.PetWallBottom
import com.example.ui.theme.PetWallTop
import com.example.ui.theme.WaterBack
import com.example.ui.theme.WaterFront
import com.example.ui.theme.WaterSkyBottom
import com.example.ui.theme.WaterSkyTop

enum class AnimalCategory(
    val key: String,
    val label: String,
    val subtitle: String,
    val accentColor: Color,
    val containerColor: Color,
    val skyTop: Color,
    val skyBottom: Color,
    val hillBack: Color,
    val hillFront: Color,
    val representativeVisualId: String
) {
    FARM(
        key = "farm",
        label = "Hewan Ternak",
        subtitle = "Sapi, Kambing, Ayam",
        accentColor = Color(0xFFEA8C1A),
        containerColor = Color(0xFFFFF0C7),
        skyTop = FarmSkyTop,
        skyBottom = FarmSkyBottom,
        hillBack = FarmHillBack,
        hillFront = FarmHillFront,
        representativeVisualId = "sapi"
    ),
    PETS(
        key = "pets",
        label = "Hewan Peliharaan",
        subtitle = "Kucing, Anjing, Kelinci",
        accentColor = Color(0xFFF0675B),
        containerColor = Color(0xFFFFE5DD),
        skyTop = PetWallTop,
        skyBottom = PetWallBottom,
        hillBack = PetFloor,
        hillFront = PetRug,
        representativeVisualId = "kucing"
    ),
    JUNGLE(
        key = "jungle",
        label = "Hewan Hutan",
        subtitle = "Gajah, Singa, Monyet",
        accentColor = Color(0xFF28A464),
        containerColor = Color(0xFFD8F6E2),
        skyTop = JungleSkyTop,
        skyBottom = JungleSkyBottom,
        hillBack = JungleHillBack,
        hillFront = JungleHillFront,
        representativeVisualId = "gajah"
    ),
    WATER(
        key = "water",
        label = "Hewan Air",
        subtitle = "Bebek, Katak",
        accentColor = Color(0xFF1E97D4),
        containerColor = Color(0xFFD4F2FF),
        skyTop = WaterSkyTop,
        skyBottom = WaterSkyBottom,
        hillBack = WaterBack,
        hillFront = WaterFront,
        representativeVisualId = "katak"
    ),
    PREHISTORIC(
        key = "prehistoric",
        label = "Hewan Prasejarah",
        subtitle = "Dinosaurus",
        accentColor = Color(0xFF7B57E8),
        containerColor = Color(0xFFEBE2FF),
        skyTop = DinoSkyTop,
        skyBottom = DinoSkyBottom,
        hillBack = DinoHillBack,
        hillFront = DinoHillFront,
        representativeVisualId = "dinosaurus"
    ),
    HOME(
        key = "home",
        label = "Sekitar Rumah",
        subtitle = "Tokek, Cicak, Tikus",
        accentColor = Color(0xFFD97828),
        containerColor = Color(0xFFFFEBD6),
        skyTop = PetWallTop,
        skyBottom = PetWallBottom,
        hillBack = PetFloor,
        hillFront = FarmHillBack,
        representativeVisualId = "tokek"
    );

    companion object {
        fun fromKey(key: String): AnimalCategory =
            entries.firstOrNull { it.key == key } ?: FARM
    }
}

enum class AnimationStyle(val key: String, val label: String) {
    TAIL_WAG("tail_wag", "Ekor Bergoyang"),
    HOP("hop", "Melompat Lucu"),
    TRUNK_SWING("trunk_swing", "Belalai Bergerak"),
    WING_FLAP("wing_flap", "Mengepakkan Sayap"),
    SLITHER("slither", "Meliukkan Tubuh"),
    HEAD_NOD("head_nod", "Menggeleng Kepala"),
    SWIM_BOB("swim_bob", "Berenang Lembut"),
    ROAR_BOUNCE("roar_bounce", "Menggeram Ceria"),
    NECK_SWAY("neck_sway", "Leher Bergoyang"),
    STOMP("stomp", "Langkah Besar"),
    PLAYFUL_JUMP("playful_jump", "Meloncat Riang"),
    HAPPY_SHAKE("happy_shake", "Goyang Bahagia");

    companion object {
        fun fromKey(key: String): AnimationStyle =
            entries.firstOrNull { it.key == key } ?: HAPPY_SHAKE
    }
}

enum class AssetStatus {
    COMPLETE,
    MISSING_IMAGE,
    MISSING_AUDIO,
    MISSING_BOTH
}
