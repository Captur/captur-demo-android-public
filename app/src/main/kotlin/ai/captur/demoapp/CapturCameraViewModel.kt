package ai.captur.demoapp

import ai.captur.captursdk.api.CapturSession
import ai.captur.captursdk.api.CapturSessionPrepareListener
import ai.captur.captursdk.api.camera.AttemptFinished
import ai.captur.captursdk.api.camera.CapturCameraConfiguration
import ai.captur.captursdk.api.camera.CapturCameraControlError
import ai.captur.captursdk.api.camera.CapturCameraController
import ai.captur.captursdk.api.camera.CapturCameraControllerCreateListener
import ai.captur.captursdk.api.camera.CapturCameraControllerError
import ai.captur.captursdk.api.camera.CapturCameraLens
import ai.captur.captursdk.api.camera.CapturCameraPosition
import ai.captur.captursdk.api.camera.CapturEventsListener
import ai.captur.captursdk.api.camera.CapturPredictionDecision
import ai.captur.captursdk.api.camera.CapturPredictionError
import ai.captur.captursdk.api.camera.PredictionResult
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
    val attemptFailed: Boolean = false,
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
                            it.copy(isPreparingSession = false, errorMessage = error.message)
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
                override fun onPrediction(result: PredictionResult) {
                    handlePrediction(result)
                }

                override fun onAttemptFinished(result: AttemptFinished) {
                    handleAttemptFinished(result)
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
                    // These errors end the session; Prepare Session starts a new one.
                    val needsNewSession = error.type in SESSION_ENDING_ERRORS
                    if (needsNewSession) capturSession = null
                    _uiState.update {
                        it.copy(
                            isPreparingCamera = false,
                            errorMessage = error.message,
                            session = if (needsNewSession) null else it.session,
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
        // After a failed attempt, the shutter starts a new one.
        if (_uiState.value.attemptFailed) {
            retake()
            return
        }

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
                attemptFailed = false,
            )
        }
    }

    fun onControlResult(error: CapturCameraControlError?) {
        _uiState.update {
            it.copy(captureErrorMessage = error?.message)
        }
    }

    private fun handlePrediction(result: PredictionResult) {
        when (result) {
            is PredictionResult.Success -> {
                Log.d(
                    TAG,
                    "prediction decision=${result.decision.value} reason=${result.decision.reasonCode}",
                )
                _uiState.update { it.copy(predictionDecision = result.decision) }
            }

            is PredictionResult.Failure -> {
                Log.d(TAG, "prediction failed type=${result.error.type.value} ${result.error.detail.orEmpty()}")
                // A failed manual capture: re-enable the shutter and show the message.
                // A frame that couldn't be analysed is only logged; analysis continues.
                if (result.error.type == CapturPredictionError.Type.IMAGE_CAPTURE_FAILED) {
                    _uiState.update {
                        it.copy(isCapturing = false, captureErrorMessage = result.error.message)
                    }
                }
            }
        }
    }

    private fun handleAttemptFinished(result: AttemptFinished) {
        when (result) {
            is AttemptFinished.Success -> {
                val finalDecision = result.finalDecision
                Log.d(
                    TAG,
                    "attempt finished trigger=${finalDecision.trigger.value} decision=${finalDecision.decision.value} " +
                        "imageBytes=${finalDecision.imageData.size}",
                )
                val image = BitmapFactory.decodeByteArray(finalDecision.imageData, 0, finalDecision.imageData.size)
                _uiState.update {
                    if (image != null) {
                        it.copy(
                            isCapturing = false,
                            predictionDecision = finalDecision.decision,
                            capturedImage = image.asImageBitmap(),
                            capturedDecision = finalDecision.decision,
                        )
                    } else {
                        it.copy(
                            isCapturing = false,
                            attemptFailed = true,
                            predictionDecision = finalDecision.decision,
                            captureErrorMessage = "The captured image couldn't be read.",
                        )
                    }
                }
            }

            is AttemptFinished.Failure -> {
                Log.d(TAG, "attempt failed type=${result.error.type.value} ${result.error.detail.orEmpty()}")
                _uiState.update {
                    it.copy(
                        isCapturing = false,
                        attemptFailed = true,
                        captureErrorMessage = result.error.message,
                        predictionDecision = null,
                    )
                }
            }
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
                attemptFailed = false,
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

        val SESSION_ENDING_ERRORS = setOf(
            CapturCameraControllerError.Type.SESSION_CLOSED,
            CapturCameraControllerError.Type.SESSION_EXPIRED,
            CapturCameraControllerError.Type.INVALID_MODEL,
            CapturCameraControllerError.Type.MODEL_LOAD_FAILED,
        )
    }
}
