package com.policysafeguard.mobile.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policysafeguard.mobile.model.RiskLevel
import com.policysafeguard.mobile.ui.theme.PsColors

@Composable
fun ScoreRing(
    score: Int,
    level: RiskLevel,
    size: Dp = 108.dp
) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(score) {
        target = (score.coerceIn(0, 100) / 100f) * 360f
    }
    val sweep by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "scoreSweep"
    )
    val arcColor = when (level) {
        RiskLevel.SAFE -> PsColors.Safe
        RiskLevel.CAUTION -> PsColors.Caution
        RiskLevel.DANGEROUS -> PsColors.Danger
    }

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = 10.dp.toPx()
            drawArc(
                color = PsColors.Border,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (sweep > 0f) {
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                fontSize = 29.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PsColors.TextPrimary
            )
            Text(
                text = "/ 100",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = PsColors.TextMuted
            )
        }
    }
}
