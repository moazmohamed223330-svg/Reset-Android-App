package com.example.myapplication

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SplashTop = Color(0xFFF26A1B)
private val SplashBottom = Color(0xFFD9480F)

@Composable
fun SplashScreen() {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    val fade by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "splashAlpha"
    )
    val zoom by animateFloatAsState(
        targetValue = if (shown) 1f else 0.82f,
        animationSpec = tween(durationMillis = 600),
        label = "splashScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SplashTop, SplashBottom)))
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    alpha = fade
                    scaleX = zoom
                    scaleY = zoom
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // The "Re" mark
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(34.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Re",
                    fontSize = 54.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SplashBottom
                )
            }

            Spacer(Modifier.height(22.dp))

            Text(
                "ReSET",
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 6.sp
            )

            Spacer(Modifier.height(10.dp))

            Text(
                stringResource(R.string.rs_brand_slogan),
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.9f)
            )
        }

        Text(
            stringResource(R.string.rs_splash_tagline),
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 40.dp)
        )
    }
}
