package app.grapheneos.camera.ui.camerascreen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import app.grapheneos.camera.ui.common.components.rememberTopCutout
import app.grapheneos.camera.ui.components.motion.FADE_IN
import app.grapheneos.camera.ui.components.motion.FADE_OUT
import app.grapheneos.camera.ui.components.motion.POP_IN
import app.grapheneos.camera.ui.components.motion.POP_OUT
import app.grapheneos.camera.ui.components.motion.ProvideContentRotation
import app.grapheneos.camera.ui.core.model.QuickSetting
import app.grapheneos.camera.ui.core.theme.SelfIlluminationTheme
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreen
import app.grapheneos.camera.ui.previewoverlays.screen.PreviewOverlaysScreenModel
import app.grapheneos.camera.ui.quicksettings.components.QuickSettingsSheetState
import app.grapheneos.camera.ui.quicksettings.navigation.QuickSettingsNavKey
import app.grapheneos.camera.ui.quicksettings.screen.QuickSettingsScreen
import app.grapheneos.camera.ui.quicksettings.screen.QuickSettingsScreenModel
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsInsets
import app.grapheneos.camera.ui.quicksettings.screen.model.QuickSettingsNavEvent
import app.grapheneos.camera.ui.statusbar.screen.StatusBarScreen
import app.grapheneos.camera.ui.statusbar.screen.StatusBarScreenModel
import app.grapheneos.camera.ui.viewfinder.components.RecordingFrame
import app.grapheneos.camera.ui.viewfinder.components.RecordingTimer
import app.grapheneos.camera.ui.viewfinder.components.ViewfinderBottomRow
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderOverlay
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderScreenModel
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.CaptureAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.RecordingAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.SettingsAction
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderUiState

private val RECORDING_TIMER_INSET = 16.dp

// Wide enough for a paused timer's label, so a cutout beside the chip still counts as in the way.
private val RECORDING_TIMER_HALF_WIDTH = 72.dp

@Composable
internal fun CameraOverlay(
    viewfinder: ViewfinderScreenModel,
    previewOverlays: PreviewOverlaysScreenModel,
    statusBar: StatusBarScreenModel,
    quickSettings: QuickSettingsScreenModel,
    sheetState: QuickSettingsSheetState,
    sheet: QuickSettingsNavKey?,
    insets: CameraOverlayInsets,
    onSheetOpenChange: (open: Boolean) -> Unit,
    onQuickSettingsNavigate: (QuickSettingsNavEvent) -> Unit,
) {
    ViewfinderOverlay(screenModel = viewfinder) { uiState ->
        val controlsShown = uiState.isSettingsPanelAvailable && !uiState.captureResult.visible
        val isModeSwitching = uiState.modeTabs.isSwitching
        val statusBarVisible = controlsShown && !uiState.recording.isActive && !isModeSwitching
        val controlsEnabled = sheetState.isHidden &&
            !uiState.preview.lastFrameVisible &&
            !isModeSwitching

        Box(modifier = Modifier.fillMaxSize()) {
            PreviewOverlaysScreen(
                previewBounds = insets.previewBounds,
                shutterRowInset = insets.shutterRow,
                screenModel = previewOverlays,
            )
            RecordingLayer(
                uiState = uiState,
                previewBounds = insets.previewBounds,
            )

            AnimatedVisibility(
                visible = statusBarVisible,
                enter = FADE_IN,
                exit = FADE_OUT,
            ) {
                StatusBarLayer(
                    statusBar = statusBar,
                    sheetState = sheetState,
                    enabled = controlsEnabled && statusBarVisible,
                    height = insets.previewBounds.top,
                    onItemClick = { setting ->
                        viewfinder.onAction(SettingsAction.StatusBarClicked(setting))
                    },
                )
            }
            if (controlsShown) {
                BottomRowLayer(
                    uiState = uiState,
                    insets = insets,
                    enabled = controlsEnabled,
                    onAction = viewfinder::onAction,
                )
            }
            QuickSettingsScreen(
                screenModel = quickSettings,
                sheetState = sheetState,
                visible = sheet != null,
                insets = QuickSettingsInsets(
                    previewTop = insets.previewBounds.top,
                    previewBottom = insets.previewBottom,
                    shutterRow = insets.shutterRow,
                ),
                highlight = sheet?.highlight,
                onVisibleChange = onSheetOpenChange,
                onNavigate = onQuickSettingsNavigate,
            )
        }
    }
}

@Composable
private fun RecordingLayer(
    uiState: ViewfinderUiState,
    previewBounds: DpRect,
) {
    val isRecording = uiState.recording.timerVisible

    RecordingHaptics(isRecording = isRecording)
    AnimatedVisibility(
        visible = isRecording,
        modifier = Modifier
            .offset(
                x = previewBounds.left,
                y = previewBounds.top,
            )
            .size(
                width = previewBounds.right - previewBounds.left,
                height = previewBounds.bottom - previewBounds.top,
            ),
        enter = FADE_IN,
        exit = FADE_OUT,
    ) {
        RecordingFrame(modifier = Modifier.fillMaxSize())
    }
    val density = LocalDensity.current
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val cutout = rememberTopCutout(coordinates = coordinates)
    val cutoutBottom = with(density) {
        timerCutoutClearance(
            cutout = cutout,
            areaWidth = coordinates?.size?.width?.toFloat() ?: 0f,
            timerHalfWidth = RECORDING_TIMER_HALF_WIDTH.toPx(),
        ).toDp()
    }

    Box(
        modifier = Modifier
            .offset(x = previewBounds.left)
            .width(previewBounds.right - previewBounds.left)
            .fillMaxHeight()
            .onPlaced { coordinates = it }
            .padding(top = max(previewBounds.top, cutoutBottom) + RECORDING_TIMER_INSET),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = isRecording,
            enter = POP_IN,
            exit = POP_OUT,
        ) {
            ProvideContentRotation(degrees = uiState.iconRotationDegrees) {
                RecordingTimer(recording = uiState.recording)
            }
        }
    }
}

@Composable
private fun RecordingHaptics(isRecording: Boolean) {
    val haptics = LocalHapticFeedback.current
    val wasRecording = remember { mutableStateOf(isRecording) }

    LaunchedEffect(isRecording) {
        if (isRecording != wasRecording.value) {
            wasRecording.value = isRecording
            haptics.performHapticFeedback(
                when {
                    isRecording -> HapticFeedbackType.ToggleOn
                    else -> HapticFeedbackType.ToggleOff
                },
            )
        }
    }
}

@Composable
private fun StatusBarLayer(
    statusBar: StatusBarScreenModel,
    sheetState: QuickSettingsSheetState,
    enabled: Boolean,
    height: Dp,
    onItemClick: (QuickSetting) -> Unit,
) {
    StatusBarScreen(
        screenModel = statusBar,
        enabled = enabled,
        onItemClick = onItemClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer { alpha = 1f - sheetState.visibleFraction() },
    )
}

@Composable
private fun BoxScope.BottomRowLayer(
    uiState: ViewfinderUiState,
    insets: CameraOverlayInsets,
    enabled: Boolean,
    onAction: (ViewfinderAction) -> Unit,
) {
    val recording = uiState.recording
    if (recording.isActive && !recording.muteToggleVisible) return

    SelfIlluminationTheme(
        selfIlluminating = uiState.isSelfIlluminating,
    ) {
        ProvideContentRotation(degrees = uiState.iconRotationDegrees) {
            ViewfinderBottomRow(
                isVideoMode = uiState.mode.isVideo,
                showsMuteToggle = recording.muteToggleVisible,
                isMuted = recording.isMuted,
                showsNearbyShare = uiState.nearbyShareVisible,
                onQuickSettingsClick = {
                    if (enabled) {
                        onAction(SettingsAction.QuickSettingsButtonClicked)
                    }
                },
                onMuteToggleClick = { onAction(RecordingAction.MuteToggleClicked) },
                onNearbyShareClick = {
                    if (enabled) {
                        onAction(CaptureAction.NearbyShareClicked)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = insets.bottomRow),
            )
        }
    }
}
