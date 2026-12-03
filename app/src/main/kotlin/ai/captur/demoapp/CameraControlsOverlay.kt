package ai.captur.demoapp

import ai.captur.captursdk.api.camera.CapturCameraControlError
import ai.captur.captursdk.api.camera.CapturCameraController
import ai.captur.captursdk.api.camera.ControlsState
import ai.captur.demoapp.ui.theme.CapturTheme
import ai.captur.demoapp.ui.theme.Ink
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
internal fun CameraControlsOverlay(
    controller: CapturCameraController,
    onControlResult: (CapturCameraControlError?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val controlsState by controller.controlsState.collectAsState()
    val isTorchOn = (controlsState as? ControlsState.Wired)?.state?.torchOn == true

    CameraControls(
        isTorchOn = isTorchOn,
        onTorch = { onControlResult(controller.toggleTorch()) },
        onFlip = { onControlResult(controller.togglePosition()) },
        onLens = { onControlResult(controller.toggleLens()) },
        onZoom = { onControlResult(controller.toggleZoom()) },
        modifier = modifier,
    )
}

@Composable
private fun CameraControls(
    isTorchOn: Boolean,
    onTorch: () -> Unit,
    onFlip: () -> Unit,
    onLens: () -> Unit,
    onZoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.15f))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ControlButton(
            title = "Torch",
            iconRes = R.drawable.ic_torch,
            accessibilityLabel = "Toggle torch",
            isActive = isTorchOn,
            onClick = onTorch,
        )
        ControlButton(
            title = "Flip",
            iconRes = R.drawable.ic_flip,
            accessibilityLabel = "Toggle camera position",
            onClick = onFlip,
        )
        ControlButton(
            title = "Lens",
            iconRes = R.drawable.ic_lens,
            accessibilityLabel = "Toggle camera lens",
            onClick = onLens,
        )
        ControlButton(
            title = "Zoom",
            iconRes = R.drawable.ic_zoom,
            accessibilityLabel = "Toggle zoom",
            onClick = onZoom,
        )
    }
}

@Composable
private fun ControlButton(
    title: String,
    @DrawableRes iconRes: Int,
    accessibilityLabel: String,
    isActive: Boolean = false,
    onClick: () -> Unit,
) {
    val contentColor = if (isActive) Ink else Color.White
    Box(
        modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .background(if (isActive) Color.White else Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = accessibilityLabel
                stateDescription = title
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Preview(backgroundColor = 0xFF2A2A2A, showBackground = true)
@Composable
private fun CameraControlsPreview() {
    CapturTheme {
        CameraControls(
            isTorchOn = true,
            onTorch = {},
            onFlip = {},
            onLens = {},
            onZoom = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
