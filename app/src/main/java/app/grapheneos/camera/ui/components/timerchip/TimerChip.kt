package app.grapheneos.camera.ui.components.timerchip

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

private val LABEL_GAP = 6.dp
private val LIVE_DOT_SIZE = 8.dp
private const val LIVE_DOT_FADE_MILLIS = 150
private val LIVE_DOT_REST = 850.milliseconds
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
    val alpha = remember { Animatable(initialValue = 1f) }

    // Rests between short fades: a pulse that never stops redraws the screen on every frame of
    // a recording, which costs a slow phone more than the rest of the viewfinder.
    LaunchedEffect(alpha) {
        while (true) {
            delay(LIVE_DOT_REST)
            alpha.animateTo(
                targetValue = when (alpha.targetValue) {
                    1f -> LIVE_DOT_DIMMED_ALPHA
                    else -> 1f
                },
                animationSpec = tween(durationMillis = LIVE_DOT_FADE_MILLIS),
            )
        }
    }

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
