package app.grapheneos.camera.ui.components.timerchip

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.components.motion.crossfadeResizing
import app.grapheneos.camera.ui.components.valuechip.ValueChip
import app.grapheneos.camera.ui.components.valuechip.ValueChipColors
import app.grapheneos.camera.ui.core.preview.CameraPreviewColumn
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val LABEL_GAP = 6.dp
private val LIVE_DOT_SIZE = 8.dp
private const val LIVE_DOT_PULSE_MILLIS = 600
private const val LIVE_DOT_DIMMED_ALPHA = 0.25f

@Composable
internal fun TimerChip(
    elapsed: Duration,
    modifier: Modifier = Modifier,
    label: String? = null,
    isLive: Boolean = false,
    colors: ValueChipColors = ValueChipColors.fromRecordingTheme(),
) {
    ValueChip(
        modifier = modifier,
        colors = colors,
    ) { textStyle ->
        AnimatedVisibility(visible = isLive) {
            LiveDot(
                color = colors.contentColor,
                modifier = Modifier.padding(end = LABEL_GAP),
            )
        }
        AnimatedContent(
            targetState = label,
            transitionSpec = { crossfadeResizing() },
            contentAlignment = Alignment.CenterStart,
        ) { shownLabel ->
            if (shownLabel != null) {
                Text(
                    text = shownLabel,
                    modifier = Modifier.padding(end = LABEL_GAP),
                    style = textStyle,
                    maxLines = 1,
                )
            }
        }
        AnimatedContent(
            targetState = rememberTimerChipFormat().format(elapsed = elapsed),
            transitionSpec = { crossfadeResizing() },
            contentAlignment = Alignment.Center,
            contentKey = { it.length },
        ) { time ->
            Text(
                text = time,
                style = textStyle,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LiveDot(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val pulse = rememberInfiniteTransition(label = "liveDot")
    val alpha = pulse.animateFloat(
        initialValue = 1f,
        targetValue = LIVE_DOT_DIMMED_ALPHA,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = LIVE_DOT_PULSE_MILLIS),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "liveDotAlpha",
    )

    Box(
        modifier = modifier
            .size(size = LIVE_DOT_SIZE)
            .graphicsLayer { this.alpha = alpha.value }
            .background(
                color = color,
                shape = CircleShape,
            ),
    )
}

@PreviewLightDark
@Composable
private fun TimerChipPreview() {
    CameraPreviewColumn {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        ) {
            TimerChip(elapsed = 1.seconds)
            TimerChip(
                elapsed = 1.seconds,
                label = "PAUSED",
            )
            TimerChip(elapsed = 1.hours + 2.minutes + 3.seconds)
        }
    }
}
