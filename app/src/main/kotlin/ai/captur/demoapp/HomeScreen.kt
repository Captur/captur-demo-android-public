package ai.captur.demoapp

import ai.captur.captursdk.BuildConfig as CapturSdkBuildConfig
import ai.captur.demoapp.ui.theme.CapturTheme
import ai.captur.demoapp.ui.theme.Gray300
import ai.captur.demoapp.ui.theme.Gray600
import ai.captur.demoapp.ui.theme.Hairline
import ai.captur.demoapp.ui.theme.Ink
import ai.captur.demoapp.ui.theme.MonoCaption
import ai.captur.demoapp.ui.theme.OffWhite
import ai.captur.demoapp.ui.theme.Paper
import ai.captur.demoapp.ui.theme.StateCrimson
import ai.captur.demoapp.ui.theme.StateSuccess
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private val CardShape = RoundedCornerShape(12.dp)

@Composable
internal fun HomeScreen(
    state: CaptureUiState,
    onPrepareSession: () -> Unit,
    onDisableAutoChange: (Boolean) -> Unit,
    onPrepareCamera: () -> Unit,
    onStartCamera: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhite),
    ) {
        TitleBar()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Header()
            ActionButton(
                title = if (state.isPreparingSession) "Preparing Session" else "Prepare Session",
                iconRes = R.drawable.ic_prepare_session,
                isLoading = state.isPreparingSession,
                enabled = !state.isPreparingSession && state.session == null,
                onClick = onPrepareSession,
            )

            state.session?.let { session ->
                StatusCard(
                    title = "Session ready",
                    iconRes = R.drawable.ic_ready,
                    monoLines = listOf(
                        "policy ${session.policyType} · session ${session.sessionId}",
                        "ref ${session.reference}",
                    ),
                )
                if (!state.isCameraReady) {
                    DisableAutoToggle(
                        checked = state.disableAuto,
                        enabled = !state.isPreparingCamera,
                        onCheckedChange = onDisableAutoChange,
                    )
                    ActionButton(
                        title = if (state.isPreparingCamera) "Preparing Camera" else "Prepare Camera",
                        iconRes = R.drawable.ic_camera,
                        isLoading = state.isPreparingCamera,
                        enabled = !state.isPreparingCamera,
                        onClick = onPrepareCamera,
                    )
                }
            }

            if (state.isCameraReady) {
                StatusCard(
                    title = "Camera ready",
                    iconRes = R.drawable.ic_camera,
                    monoLines = listOf("auto-capture ${if (state.disableAuto) "off" else "on"}"),
                    caption = "controller prepared",
                )
                ActionButton(
                    title = "Start Camera",
                    iconRes = R.drawable.ic_start_camera,
                    isLoading = false,
                    enabled = !state.isCameraPresented,
                    onClick = onStartCamera,
                )
            }

            state.errorMessage?.let { ErrorBanner(message = it) }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Captur SDK ${CapturSdkBuildConfig.SDK_VERSION}",
                style = MonoCaption,
                color = Gray600,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun TitleBar() {
    Column(modifier = Modifier.statusBarsPadding()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "Captur", style = MaterialTheme.typography.titleMedium, color = Ink)
        }
        HorizontalDivider(color = Hairline)
    }
}

@Composable
private fun Header() {
    Column(
        modifier = Modifier.padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_viewfinder),
                contentDescription = null,
                tint = Ink,
                modifier = Modifier.size(24.dp),
            )
            Text(text = "Camera SDK Example", style = MaterialTheme.typography.titleLarge, color = Ink)
        }
        Text(
            text = "Prepare a session, prepare the camera controller, then start the camera when the capture step begins.",
            style = MaterialTheme.typography.bodyMedium,
            color = Gray600,
        )
    }
}

@Composable
private fun ActionButton(
    title: String,
    @DrawableRes iconRes: Int,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Ink,
            contentColor = Paper,
            disabledContainerColor = if (isLoading) Ink else Gray300,
            disabledContentColor = Paper,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Paper,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = title, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun StatusCard(
    title: String,
    @DrawableRes iconRes: Int,
    monoLines: List<String>,
    caption: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Paper)
            .border(width = 1.dp, color = Hairline, shape = CardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = StateSuccess,
                modifier = Modifier.size(16.dp),
            )
            Text(text = title, style = MaterialTheme.typography.labelMedium, color = StateSuccess)
        }
        monoLines.forEach { Text(text = it, style = MonoCaption, color = Gray600) }
        caption?.let { Text(text = it, style = MaterialTheme.typography.bodySmall, color = Gray600) }
    }
}

@Composable
private fun DisableAutoToggle(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Paper)
            .border(width = 1.dp, color = Hairline, shape = CardShape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Disable auto-capture",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Ink,
            )
            Text(
                text = "Applied when the camera is prepared",
                style = MaterialTheme.typography.bodySmall,
                color = Gray600,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Paper,
                checkedTrackColor = Ink,
                uncheckedThumbColor = Paper,
                uncheckedTrackColor = Gray300,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(StateCrimson.copy(alpha = 0.08f))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_alert),
            contentDescription = null,
            tint = StateCrimson,
            modifier = Modifier.size(16.dp),
        )
        Text(text = message, style = MaterialTheme.typography.bodySmall, color = StateCrimson)
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun HomeScreenIdlePreview() {
    CapturTheme {
        HomeScreen(CaptureUiState(), {}, {}, {}, {})
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun HomeScreenSessionReadyPreview() {
    CapturTheme {
        HomeScreen(
            state = CaptureUiState(
                session = SessionSummary(
                    policyType = "eBike",
                    sessionId = "e27ea58b",
                    reference = "example-6f1c2a9e-0d4b-4b8e-9a51-3c7d2f0e8b14",
                ),
            ),
            onPrepareSession = {},
            onDisableAutoChange = {},
            onPrepareCamera = {},
            onStartCamera = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun HomeScreenErrorPreview() {
    CapturTheme {
        HomeScreen(
            state = CaptureUiState(
                errorMessage = "Couldn't prepare a capture session: No configuration found for the requested parameters",
            ),
            onPrepareSession = {},
            onDisableAutoChange = {},
            onPrepareCamera = {},
            onStartCamera = {},
        )
    }
}
