package ai.captur.demoapp

import ai.captur.captursdk.api.CapturSession
import ai.captur.captursdk.api.CapturSessionPrepareListener
import ai.captur.captursdk.api.camera.CapturCameraConfiguration
import ai.captur.captursdk.api.camera.CapturCameraControlError
import ai.captur.captursdk.api.camera.CapturCameraController
import ai.captur.captursdk.api.camera.CapturCameraControllerCreateListener
import ai.captur.captursdk.api.camera.CapturCameraControllerError
import ai.captur.captursdk.api.camera.CapturCameraLens
import ai.captur.captursdk.api.camera.CapturCameraPosition
import ai.captur.captursdk.api.camera.CapturEvents
import ai.captur.captursdk.api.camera.CapturEventsListener
import ai.captur.captursdk.api.camera.CapturPredictionDecision
import ai.captur.captursdk.api.models.CapturLocation
import ai.captur.captursdk.api.models.CapturSessionError
import android.app.Application
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class SessionSummary(
    val policyType: String,
    val sessionId: String,
    val reference: String,
)

internal data class CaptureUiState(
    val session: SessionSummary? = null,
    val isCameraReady: Boolean = false,
    val isPreparingSession: Boolean = false,
    val isPreparingCamera: Boolean = false,
    val isCameraPresented: Boolean = false,
    val disableAuto: Boolean = false,
    val isCapturing: Boolean = false,
    val errorMessage: String? = null,
    val captureErrorMessage: String? = null,
    val capturedImage: ImageBitmap? = null,
    val capturedDecision: CapturPredictionDecision? = null,
    val predictionDecision: CapturPredictionDecision? = null,
)

internal class CapturCameraViewModel(application: Application) : AndroidViewModel(application) {

    private val capturApplication = application as CapturApplication
    private var capturSession: CapturSession? = null

    private val _cameraController = MutableStateFlow<CapturCameraController?>(null)
    val cameraController: StateFlow<CapturCameraController?> = _cameraController.asStateFlow()

    private val _uiState = MutableStateFlow(CaptureUiState())
    val uiState: StateFlow<CaptureUiState> = _uiState.asStateFlow()

    fun prepareSession() {
        val state = _uiState.value
        if (state.session != null || state.isPreparingSession) return

        _uiState.update { it.copy(isPreparingSession = true, errorMessage = null) }
        viewModelScope.launch {
            val sdk = try {
                capturApplication.awaitCaptur()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isPreparingSession = false, errorMessage = e.message)
                }
                return@launch
            }

            sdk.prepareSession(
                reference = "example-${UUID.randomUUID()}",
                policyType = POLICY_TYPE,
                location = captureLocation(),
                listener = object : CapturSessionPrepareListener {
                    override fun onSuccess(session: CapturSession) {
                        Log.d(
                            TAG,
                            "Captur session ${session.sessionID} | policy ${session.policyType} | ref ${session.reference}",
                        )
                        capturSession = session
                        _uiState.update {
                            it.copy(
                                isPreparingSession = false,
                                session = SessionSummary(
                                    policyType = session.policyType,
                                    sessionId = session.sessionID.toString().take(8),
                                    reference = session.reference,
                                ),
                            )
                        }
                    }

                    override fun onFailed(error: CapturSessionError) {
                        _uiState.update {
                            it.copy(isPreparingSession = false, errorMessage = error.displayMessage())
                        }
                    }
                },
            )
        }
    }

    fun setDisableAuto(disableAuto: Boolean) {
        _uiState.update { it.copy(disableAuto = disableAuto) }
    }

    fun onCameraPermissionDenied() {
        _uiState.update {
            it.copy(errorMessage = "Camera permission is required before preparing the camera.")
        }
    }

    fun prepareCamera() {
        val session = capturSession ?: return
        if (_cameraController.value != null || _uiState.value.isPreparingCamera) return

        resetCaptureState()
        _uiState.update { it.copy(isPreparingCamera = true, errorMessage = null) }
        session.prepareCamera(
            location = captureLocation(),
            eventsListener = object : CapturEventsListener {
                override fun onCapturEvent(event: CapturEvents) {
                    handleCapturEvent(event)
                }
            },
            cameraConfiguration = CapturCameraConfiguration(
                position = CapturCameraPosition.BACK,
                lens = CapturCameraLens.WIDE,
                disableAuto = _uiState.value.disableAuto,
            ),
            listener = object : CapturCameraControllerCreateListener {
                override fun onSuccess(controller: CapturCameraController) {
                    _cameraController.value = controller
                    _uiState.update { it.copy(isPreparingCamera = false, isCameraReady = true) }
                }

                override fun onFailed(error: CapturCameraControllerError) {
                    _uiState.update {
                        it.copy(
                            isPreparingCamera = false,
                            errorMessage = error.message ?: error.type.value.displayName(),
                        )
                    }
                }
            },
        )
    }

    fun startCamera() {
        if (_cameraController.value == null) return
        _uiState.update { it.copy(isCameraPresented = true) }
    }

    fun closeCapture() {
        _cameraController.value?.close()
        _cameraController.value = null
        capturSession = null
        _uiState.update {
            it.copy(session = null, isCameraReady = false, isCameraPresented = false)
        }
        resetCaptureState()
    }

    fun captureImage() {
        val controller = _cameraController.value ?: return
        if (_uiState.value.isCapturing) return

        _uiState.update { it.copy(isCapturing = true, captureErrorMessage = null) }
        controller.captureImage()
    }

    fun retake() {
        val controller = _cameraController.value ?: return
        controller.retake()
        _uiState.update {
            it.copy(
                capturedImage = null,
                capturedDecision = null,
                captureErrorMessage = null,
                predictionDecision = null,
            )
        }
    }

    fun onControlResult(error: CapturCameraControlError?) {
        _uiState.update {
            it.copy(captureErrorMessage = error?.let { e -> e.message ?: e.type.name.displayName() })
        }
    }

    private fun handleCapturEvent(event: CapturEvents) {
        logCapturEvent(event)

        when (event) {
            is CapturEvents.Prediction -> _uiState.update {
                it.copy(predictionDecision = event.decision)
            }

            is CapturEvents.FinalDecision -> {
                val image = BitmapFactory.decodeByteArray(event.imageData, 0, event.imageData.size)
                _uiState.update {
                    if (image != null) {
                        it.copy(
                            isCapturing = false,
                            predictionDecision = event.decision,
                            capturedImage = image.asImageBitmap(),
                            capturedDecision = event.decision,
                        )
                    } else {
                        it.copy(
                            isCapturing = false,
                            predictionDecision = event.decision,
                            captureErrorMessage = "The captured image couldn't be read.",
                        )
                    }
                }
            }

            is CapturEvents.Failed -> _uiState.update {
                it.copy(
                    isCapturing = false,
                    captureErrorMessage = event.error.message ?: event.error.type.value.displayName(),
                    predictionDecision = null,
                )
            }
        }
    }

    private fun logCapturEvent(event: CapturEvents) {
        when (event) {
            is CapturEvents.Prediction -> Log.d(
                TAG,
                "camera event: prediction decision=${event.decision.value} reason=${event.decision.reasonCode}",
            )

            is CapturEvents.FinalDecision -> Log.d(
                TAG,
                "camera event: finalDecision trigger=${event.trigger.value} decision=${event.decision.value} imageBytes=${event.imageData.size}",
            )

            is CapturEvents.Failed -> Log.d(
                TAG,
                "camera event: failed error=${event.error.type.value} ${event.error.message.orEmpty()}",
            )
        }
    }

    private fun resetCaptureState() {
        _uiState.update {
            it.copy(
                captureErrorMessage = null,
                capturedImage = null,
                capturedDecision = null,
                predictionDecision = null,
                isCapturing = false,
            )
        }
    }

    private fun captureLocation() = CapturLocation(
        latitude = 51.5072,
        longitude = -0.1276,
    )

    override fun onCleared() {
        _cameraController.value?.close()
        _cameraController.value = null
        capturSession = null
        super.onCleared()
    }

    private companion object {
        const val TAG = "CapturExample"
        const val POLICY_TYPE = "eBike"
    }
}

private fun CapturSessionError.displayMessage(): String = when (type) {
    CapturSessionError.Type.AUTHENTICATION_FAILED -> "Captur API key was rejected, please check the key."
    CapturSessionError.Type.DISABLED -> "Captur is disabled for this workspace."
    CapturSessionError.Type.PENDING_IMAGE_LIMIT_REACHED ->
        "Too many images are waiting to upload. Try again after uploads complete."
    CapturSessionError.Type.NO_CONNECTION -> "No connection. Check the network and try again."
    CapturSessionError.Type.SERVER_ERROR,
    CapturSessionError.Type.UNKNOWN -> message
        ?.let { "Couldn't prepare a capture session: $it" }
        ?: "Couldn't prepare a capture session, please try again."
}
