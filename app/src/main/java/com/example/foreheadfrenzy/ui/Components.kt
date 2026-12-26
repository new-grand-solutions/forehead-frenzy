package com.example.foreheadfrenzy.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Full-screen gradient; content is centred and capped in width so tablets / unfolded Folds stay tidy. */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    maxContentWidth: androidx.compose.ui.unit.Dp = 720.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().background(AppBackground), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier
                .fillMaxHeight()
                .widthIn(max = maxContentWidth)
                .fillMaxWidth()
                .systemBarsPadding(),
            content = content,
        )
    }
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(Color(0xFFFF8A3D), Color(0xFFFF3D77)),
) {
    Box(
        modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.horizontalGradient(colors))
            .clickable(onClick = onClick)
            .padding(horizontal = 28.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
    }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, background: Color = Color.Black.copy(alpha = 0.25f)) {
    Box(
        modifier.clip(RoundedCornerShape(50)).background(background).padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

/** Shrinks the text until it fits the space it is given, so long answers still work on small screens. */
@Composable
fun AutoSizeText(
    text: String,
    modifier: Modifier = Modifier,
    maxFontSize: TextUnit = 88.sp,
    minFontSize: TextUnit = 18.sp,
    color: Color = Color.White,
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        var size by remember(text, maxWidth, maxHeight, maxFontSize) { mutableStateOf(maxFontSize) }
        Text(
            text = text,
            fontSize = size,
            lineHeight = size * 1.05f,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            color = color,
            modifier = Modifier.fillMaxWidth(),
            onTextLayout = { r ->
                if (r.hasVisualOverflow && size > minFontSize) size = size * 0.9f
            },
        )
    }
}
