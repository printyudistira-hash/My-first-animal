package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val WoodLight = Color(0xFFF3B562)
private val WoodMid = Color(0xFFDF903C)
private val WoodDark = Color(0xFF8C4918)
private val WoodInk = Color(0xFF472106)
private val CreamBannerTop = Color(0xFFFFF8C9)
private val CreamBannerBottom = Color(0xFFFFE796)
private val LabelBorder = Color(0xFFBA7A1B)

@Composable
fun WoodenStorybookTitleSign(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .shadow(6.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(WoodLight, WoodMid)))
                .border(2.5.dp, WoodDark, RoundedCornerShape(22.dp))
                .padding(horizontal = 18.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = WoodInk,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(0.dp))
        Box(
            modifier = Modifier
                .offset(y = (-4).dp)
                .shadow(3.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(CreamBannerTop, CreamBannerBottom)))
                .border(1.8.dp, LabelBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = WoodInk,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StorybookAnimalLabelPill(
    text: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (isActive) {
        Brush.verticalGradient(listOf(Color(0xFFFFF08A), Color(0xFFFFC933)))
    } else {
        Brush.verticalGradient(listOf(CreamBannerTop, CreamBannerBottom))
    }
    Box(
        modifier = modifier
            .shadow(if (isActive) 8.dp else 4.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(
                width = if (isActive) 2.5.dp else 1.8.dp,
                color = if (isActive) Color(0xFFC96A08) else LabelBorder,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            ),
            color = WoodInk,
            maxLines = 1
        )
    }
}

@Composable
fun WoodenPageNumberBadge(
    pageNumber: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(34.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(WoodLight, WoodMid)))
            .border(2.dp, WoodDark, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = pageNumber,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            ),
            color = WoodInk
        )
    }
}

@Composable
fun StorybookSpeechBubble(
    text: String,
    isWarning: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (isWarning) {
        Brush.verticalGradient(listOf(Color(0xFFFFEAE4), Color(0xFFFFCEBF)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFFDF0), Color(0xFFFFDF6B)))
    }
    val border = if (isWarning) Color(0xFFBD3C1F) else Color(0xFFD9820B)
    Box(
        modifier = modifier
            .shadow(8.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(bgBrush)
            .border(2.5.dp, border, RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (isWarning) Color(0xFF8C2109) else WoodInk,
            maxLines = 1
        )
    }
}
