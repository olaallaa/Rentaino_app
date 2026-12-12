package com.retaino.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retaino.app.R
import com.retaino.app.ui.components.PrimaryButton

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit) {
    val pages = listOf(
        "Save what matters.\nLearn for tomorrow.",
        "Space it out.\nSee each card right before you forget it.",
        "Build a streak.\nWatch your memory grow."
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scheme = MaterialTheme.colorScheme
    val waveColor = scheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
    ) {
        // Soft waves at the bottom, as in the design
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            val back = Path().apply {
                moveTo(0f, h * 0.30f)
                cubicTo(w * 0.30f, h * 0.05f, w * 0.60f, h * 0.55f, w, h * 0.15f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(back, waveColor.copy(alpha = 0.07f))
            val front = Path().apply {
                moveTo(0f, h * 0.55f)
                cubicTo(w * 0.35f, h * 0.30f, w * 0.65f, h * 0.80f, w, h * 0.45f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(front, waveColor.copy(alpha = 0.10f))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))
            Image(
                painter = painterResource(R.drawable.logo_brain),
                contentDescription = "Retaino logo",
                modifier = Modifier.size(190.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Retaino",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground
            )
            Spacer(Modifier.height(12.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
            ) { page ->
                Text(
                    pages[page],
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onBackground,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.weight(1f))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(pages.size) { i ->
                    Box(
                        Modifier
                            .size(if (i == pagerState.currentPage) 10.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (i == pagerState.currentPage) scheme.primary
                                else scheme.primary.copy(alpha = 0.25f)
                            )
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            PrimaryButton("Get Started", onGetStarted, icon = Icons.AutoMirrored.Filled.ArrowForward)
        }
    }
}
