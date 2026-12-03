package ai.captur.demoapp

import ai.captur.demoapp.ui.theme.CapturTheme
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private val viewModel: CapturCameraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CapturTheme {
                AppNavigation(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AppNavigation(viewModel: CapturCameraViewModel) {
    val state by viewModel.uiState.collectAsState()
    val cameraController by viewModel.cameraController.collectAsState()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) viewModel.prepareCamera() else viewModel.onCameraPermissionDenied()
        },
    )

    val controller = cameraController
    if (state.isCameraPresented && controller != null) {
        CameraCaptureScreen(
            controller = controller,
            state = state,
            onClose = viewModel::closeCapture,
            onCapture = viewModel::captureImage,
            onRetake = viewModel::retake,
            onControlResult = viewModel::onControlResult,
        )
    } else {
        HomeScreen(
            state = state,
            onPrepareSession = viewModel::prepareSession,
            onDisableAutoChange = viewModel::setDisableAuto,
            onPrepareCamera = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) viewModel.prepareCamera() else permissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onStartCamera = viewModel::startCamera,
        )
    }
}
