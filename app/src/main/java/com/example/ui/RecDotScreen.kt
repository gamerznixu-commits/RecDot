package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.GlyphRuntimeStatus
import com.example.data.MonitorStatus
import com.example.data.RecDotUiState
import com.example.ui.components.BlinkStyleCard
import com.example.ui.components.DiagnosticsBottomSheet
import com.example.ui.components.Phone3aPreviewCard
import com.example.ui.components.RecLightToggleCard
import com.example.ui.components.TestBlinkButton
import com.example.ui.components.TuningSlidersCard
import com.example.ui.components.ZoneSegmentSelectorCard
import com.example.ui.theme.NothingBlack
import com.example.ui.theme.NothingHairline
import com.example.ui.theme.NothingMuted
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurface
import com.example.ui.theme.NothingWhite

@Composable
fun RecDotRoute(
    viewModel: RecDotViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
        // Always start monitor even if notifications are declined (service runs silently or degrades cleanly)
        viewModel.setArmed(true)
    }

    val handleToggleArmed: (Boolean) -> Unit = { wantArmed ->
        if (wantArmed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.diagnostics.notificationPermissionGranted) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setArmed(wantArmed)
        }
    }

    RecDotScreen(
        uiState = uiState,
        onToggleArmed = handleToggleArmed,
        onToggleSimulatedCamera = viewModel::toggleSimulatedCamera,
        onToggleTestBlink = viewModel::toggleTestBlink,
        onSelectSegmentMode = viewModel::setSegmentMode,
        onSelectDotTarget = viewModel::setSingleDotTarget,
        onSelectBlinkStyle = viewModel::setBlinkStyle,
        onSpeedChange = viewModel::setSpeed,
        onBrightnessChange = viewModel::setBrightness,
        onOpenDiagnostics = { viewModel.setDiagnosticsSheetVisible(true) },
        onCloseDiagnostics = { viewModel.setDiagnosticsSheetVisible(false) }
    )
}

@Composable
fun RecDotScreen(
    uiState: RecDotUiState,
    onToggleArmed: (Boolean) -> Unit,
    onToggleSimulatedCamera: () -> Unit,
    onToggleTestBlink: () -> Unit,
    onSelectSegmentMode: (com.example.data.SegmentMode) -> Unit,
    onSelectDotTarget: (com.example.data.SingleDotTarget) -> Unit,
    onSelectBlinkStyle: (com.example.data.BlinkStyle) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onOpenDiagnostics: () -> Unit,
    onCloseDiagnostics: () -> Unit
) {
    val isHardwareLinked = uiState.diagnostics.runtimeStatus == GlyphRuntimeStatus.LINKED_PHONE_3A

    Scaffold(
        containerColor = NothingBlack,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(NothingBlack)
        ) {
            val isWide = maxWidth >= 600.dp

            if (isWide) {
                // Tablet / unfolded foldable side-by-side canonical layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    RecDotHeader(
                        monitorStatus = uiState.monitorStatus,
                        onOpenDiagnostics = onOpenDiagnostics
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.46f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Phone3aPreviewCard(
                                settings = uiState.settings,
                                segmentLevels = uiState.segmentLevels,
                                monitorStatus = uiState.monitorStatus,
                                isTesting = uiState.isTestingBlink,
                                isHardwareLinked = isHardwareLinked,
                                onSelectDotTarget = onSelectDotTarget
                            )
                            TestBlinkButton(
                                isTesting = uiState.isTestingBlink,
                                onClick = onToggleTestBlink
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.54f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            RecLightToggleCard(
                                isArmed = uiState.settings.isArmed,
                                monitorStatus = uiState.monitorStatus,
                                isSimulatedCamActive = uiState.isCameraActive && uiState.diagnostics.activeCameraIds.isEmpty(),
                                onToggleArmed = onToggleArmed,
                                onToggleSimulatedCamera = onToggleSimulatedCamera
                            )
                            ZoneSegmentSelectorCard(
                                segmentMode = uiState.settings.segmentMode,
                                singleDotTarget = uiState.settings.singleDotTarget,
                                onSelectMode = onSelectSegmentMode,
                                onSelectDotTarget = onSelectDotTarget
                            )
                            BlinkStyleCard(
                                selectedStyle = uiState.settings.blinkStyle,
                                onSelectStyle = onSelectBlinkStyle
                            )
                            TuningSlidersCard(
                                settings = uiState.settings,
                                onSpeedChange = onSpeedChange,
                                onBrightnessChange = onBrightnessChange
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            } else {
                // Compact handheld vertical layout
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        RecDotHeader(
                            monitorStatus = uiState.monitorStatus,
                            onOpenDiagnostics = onOpenDiagnostics
                        )

                        Phone3aPreviewCard(
                            settings = uiState.settings,
                            segmentLevels = uiState.segmentLevels,
                            monitorStatus = uiState.monitorStatus,
                            isTesting = uiState.isTestingBlink,
                            isHardwareLinked = isHardwareLinked,
                            onSelectDotTarget = onSelectDotTarget
                        )

                        TestBlinkButton(
                            isTesting = uiState.isTestingBlink,
                            onClick = onToggleTestBlink
                        )

                        RecLightToggleCard(
                            isArmed = uiState.settings.isArmed,
                            monitorStatus = uiState.monitorStatus,
                            isSimulatedCamActive = uiState.isCameraActive && uiState.diagnostics.activeCameraIds.isEmpty(),
                            onToggleArmed = onToggleArmed,
                            onToggleSimulatedCamera = onToggleSimulatedCamera
                        )

                        ZoneSegmentSelectorCard(
                            segmentMode = uiState.settings.segmentMode,
                            singleDotTarget = uiState.settings.singleDotTarget,
                            onSelectMode = onSelectSegmentMode,
                            onSelectDotTarget = onSelectDotTarget
                        )

                        BlinkStyleCard(
                            selectedStyle = uiState.settings.blinkStyle,
                            onSelectStyle = onSelectBlinkStyle
                        )

                        TuningSlidersCard(
                            settings = uiState.settings,
                            onSpeedChange = onSpeedChange,
                            onBrightnessChange = onBrightnessChange
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    if (uiState.showDiagnosticsSheet) {
        DiagnosticsBottomSheet(
            diagnostics = uiState.diagnostics,
            onDismiss = onCloseDiagnostics
        )
    }
}

@Composable
private fun RecDotHeader(
    monitorStatus: MonitorStatus,
    onOpenDiagnostics: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.header_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = NothingWhite
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (monitorStatus == MonitorStatus.RECORDING) NothingRed
                            else if (monitorStatus == MonitorStatus.ARMED) NothingWhite
                            else NothingRed.copy(alpha = 0.7f)
                        )
                )
            }
            Text(
                text = stringResource(R.string.header_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = NothingMuted
            )
        }

        Surface(
            shape = CircleShape,
            color = NothingSurface,
            border = BorderStroke(1.dp, NothingHairline)
        ) {
            IconButton(
                onClick = onOpenDiagnostics,
                modifier = Modifier.testTag("diagnostics_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(R.string.cd_diagnostics),
                    tint = NothingWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
