package eu.zerocatch.safety.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.zerocatch.safety.R
import eu.zerocatch.safety.domain.SafetyRules
import eu.zerocatch.safety.ui.theme.SosRed
import eu.zerocatch.safety.ui.theme.SosRedDark
import kotlinx.coroutines.delay

@Composable
fun SosButton(
    enabled: Boolean,
    active: Boolean,
    onTriggered: () -> Unit,
    onActiveTap: () -> Unit,
) {
    var holding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    val animated by animateFloatAsState(targetValue = progress, label = "sos-progress")

    LaunchedEffect(holding) {
        if (!holding) {
            progress = 0f
            return@LaunchedEffect
        }
        val start = System.currentTimeMillis()
        while (holding) {
            val elapsed = System.currentTimeMillis() - start
            progress = (elapsed / SafetyRules.SOS_HOLD_MS.toFloat()).coerceIn(0f, 1f)
            if (elapsed >= SafetyRules.SOS_HOLD_MS) {
                holding = false
                progress = 0f
                onTriggered()
                break
            }
            delay(16)
        }
    }

    Box(
        modifier = Modifier
            .size(220.dp)
            .shadow(16.dp, CircleShape)
            .clip(CircleShape)
            .pointerInput(enabled, active) {
                detectTapGestures(
                    onPress = {
                        if (active) {
                            onActiveTap()
                            return@detectTapGestures
                        }
                        if (!enabled) return@detectTapGestures
                        holding = true
                        try {
                            tryAwaitRelease()
                        } finally {
                            holding = false
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(220.dp)) {
            drawCircle(color = if (active) SosRedDark else SosRed)
            drawCircle(
                color = Color.White.copy(alpha = 0.18f),
                radius = size.minDimension / 2.3f,
            )
            drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        Text(
            text = if (active) stringResource(R.string.sos_active_short) else stringResource(R.string.sos_label),
            color = Color.White,
            fontSize = 36.sp,
            fontWeight = FontWeight.Black,
        )
    }
    Text(
        text = if (active) stringResource(R.string.sos_cancel_hint) else stringResource(R.string.sos_hold_hint),
        style = MaterialTheme.typography.bodyLarge,
    )
}
