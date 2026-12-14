package ai.captur.demoapp

import ai.captur.captursdk.api.Captur
import ai.captur.captursdk.api.models.CapturSDKInitResult
import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.atomic.AtomicBoolean

class CapturApplication : Application() {

    @Volatile
    private var pending = CompletableDeferred<Captur>()

    @Volatile
    private var ready: Captur? = null

    private val initialising = AtomicBoolean(false)
    private val retryArmed = AtomicBoolean(false)

    private val connectivityManager by lazy {
        getSystemService(ConnectivityManager::class.java)
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        private var validatedNetwork: Network? = null

        override fun onAvailable(network: Network) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                connectivityManager?.getNetworkCapabilities(network)
                    ?.let { onCapabilitiesChanged(network, it) }
            }
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val validated =
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            if (!validated) {
                if (validatedNetwork == network) validatedNetwork = null
                return
            }
            if (validatedNetwork == network) return
            validatedNetwork = network
            Log.d(TAG, "Network is validated, retrying Captur initialisation")
            initialise()
        }

        override fun onLost(network: Network) {
            if (validatedNetwork == network) validatedNetwork = null
        }
    }

    override fun onCreate() {
        super.onCreate()
        initialise()
    }

    suspend fun awaitCaptur(): Captur = ready ?: pending.await()

    private fun initialise() {
        if (ready != null) return
        if (!initialising.compareAndSet(false, true)) return
        if (pending.isCompleted) pending = CompletableDeferred()

        if (BuildConfig.API_KEY.isBlank()) {
            Log.w(TAG, "CAPTUR_API_KEY is not set in local.properties")
            pending.completeExceptionally(
                IllegalStateException("No Captur API key. Add CAPTUR_API_KEY to local.properties and rebuild."),
            )
            initialising.set(false)
            return
        }

        // BASE_URL selects the Captur gateway; blank means the default production gateway.
        Captur.initialise(
            context = this,
            apiKey = BuildConfig.API_KEY,
            baseURL = BuildConfig.BASE_URL.takeIf { it.isNotBlank() },
        ) { result ->
            val retryWhenOnline = when (result) {
                is CapturSDKInitResult.Success -> {
                    Log.d(TAG, "Captur SDK initialised")
                    ready = result.captur
                    pending.complete(result.captur)
                    false
                }

                is CapturSDKInitResult.Failure -> {
                    Log.w(TAG, "Captur SDK init failed: ${result.type} ${result.message} ${result.detail.orEmpty()}")
                    pending.completeExceptionally(
                        IllegalStateException("Captur SDK init failed: ${result.message}"),
                    )
                    result.type == CapturSDKInitResult.Failure.Type.NOT_CONNECTED
                }
            }

            initialising.set(false)
            if (retryWhenOnline) armRetry() else disarmRetry()
        }
    }

    private fun armRetry() {
        if (!retryArmed.compareAndSet(false, true)) return
        val manager = connectivityManager
        if (manager == null) {
            retryArmed.set(false)
            return
        }
        runCatching { manager.registerDefaultNetworkCallback(networkCallback) }
            .onFailure { retryArmed.set(false) }
    }

    private fun disarmRetry() {
        if (!retryArmed.compareAndSet(true, false)) return
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
    }

    private companion object {
        const val TAG = "CapturApplication"
    }
}
