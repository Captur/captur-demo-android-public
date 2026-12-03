package ai.captur.demoapp

import ai.captur.captursdk.api.camera.CapturCameraControlError
import ai.captur.captursdk.api.camera.CapturCameraController
import ai.captur.captursdk.api.camera.CapturCameraScreen
import ai.captur.captursdk.api.camera.CapturPredictionDecision
import ai.captur.demoapp.ui.theme.AccentAmber
import ai.captur.demoapp.ui.theme.CapturTheme
import ai.captur.demoapp.ui.theme.StateCrimson
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private val PanelShape = RoundedCornerShape(12.dp)

@Composable
internal fun CameraCaptureScreen(
    controller: CapturCameraController,
    state: CaptureUiState,
    onClose: () -> Unit,
    onCapture: () -> Unit,
    onRetake: () -> Unit,
    onControlResult: (CapturCameraControlError?) -> Unit,
) {
    BackHandler(onBack = onClose)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        CapturCameraScreen(capturCameraController = controller)

        val capturedImage = state.capturedImage
        val capturedDecision = state.capturedDecision
        if (capturedImage != null && capturedDecision != null) {
            ImageReviewScreen(
                image = capturedImage,
                decision = capturedDecision,
                onRetake = onRetake,
                onUseImage = onClose,
            )
        } else {
            CaptureControls(
                predictionDecision = state.predictionDecision,
                errorMessage = state.captureErrorMessage,
                isCapturing = state.isCapturing,
                onClose = onClose,
                onCapture = onCapture,
            ) {
                CameraControlsOverlay(
                    controller = controller,
                    onControlResult = onControlResult,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun CaptureControls(
    predictionDecision: CapturPredictionDecision?,
    errorMessage: String?,
    isCapturing: Boolean,
    onClose: () -> Unit,
    onCapture: () -> Unit,
    cameraControls: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        CloseButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 20.dp, top = 18.dp),
        )

        cameraControls()

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            predictionDecision?.let { InferencePanel(decision = it) }
            errorMessage?.let { CaptureErrorBanner(message = it) }
            ShutterButton(isCapturing = isCapturing, onClick = onCapture)
        }
    }
}

@Composable
private fun InferencePanel(decision: CapturPredictionDecision) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PanelShape)
            .background(Color.Black.copy(alpha = 0.62f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PanelRow(
            label = "Decision",
            value = decision.title ?: decision.value.displayName(),
            valueColor = Color.White,
        )
        decision.reasonCode?.let { reasonCode ->
            PanelRow(label = "Guidance", value = reasonCode.displayName(), valueColor = AccentAmber)
        }
    }
}

@Composable
private fun PanelRow(label: String, value: String, valueColor: Color) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
            color = Color.White.copy(alpha = 0.8f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Close" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_close),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun CaptureErrorBanner(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PanelShape)
            .background(StateCrimson.copy(alpha = 0.85f))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_alert),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp),
        )
        Text(text = message, style = MaterialTheme.typography.bodySmall, color = Color.White)
    }
}

@Composable
private fun ShutterButton(isCapturing: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(82.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.25f))
            .clickable(enabled = !isCapturing, onClick = onClick)
            .semantics { contentDescription = "Capture" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(70.dp)
                .border(width = 4.dp, color = Color.White, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (isCapturing) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(28.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                )
            }
        }
    }
}

@Preview(backgroundColor = 0xFF2A2A2A, showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun CaptureControlsPreview() {
    CapturTheme {
        CaptureControls(
            predictionDecision = CapturPredictionDecision(
                value = "retry",
                title = "Retry",
                reasonCode = "move_closer",
            ),
            errorMessage = null,
            isCapturing = false,
            onClose = {},
            onCapture = {},
        ) {}
    }
}
