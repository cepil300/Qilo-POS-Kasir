package com.example

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import com.example.util.NetworkConnectivityObserver
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NetworkConnectivityObserverTest {

    @Test
    fun `hasValidatedInternet requires both internet and validated capabilities`() {
        assertTrue(NetworkConnectivityObserver.hasValidatedInternet(hasInternet = true, hasValidated = true))
        assertFalse(NetworkConnectivityObserver.hasValidatedInternet(hasInternet = true, hasValidated = false))
        assertFalse(NetworkConnectivityObserver.hasValidatedInternet(hasInternet = false, hasValidated = true))
        assertFalse(NetworkConnectivityObserver.hasValidatedInternet(hasInternet = false, hasValidated = false))
    }

    @Test
    fun `isOnline reflects active validated network and offline state via ConnectivityManager`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val shadowCm = shadowOf(cm)

        // Default active network present in Robolectric -> configure explicit capabilities
        val activeNetwork = cm.activeNetwork
        if (activeNetwork != null) {
            val unvalidatedCaps = ShadowNetworkCapabilities.newInstance()
            shadowOf(unvalidatedCaps).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            shadowCm.setNetworkCapabilities(activeNetwork, unvalidatedCaps)
            assertFalse(NetworkConnectivityObserver.isOnline(context))

            val validatedCaps = ShadowNetworkCapabilities.newInstance()
            shadowOf(validatedCaps).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            shadowOf(validatedCaps).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            shadowCm.setNetworkCapabilities(activeNetwork, validatedCaps)
            assertTrue(NetworkConnectivityObserver.isOnline(context))
        }

        // Setting active network to null marks device offline
        shadowCm.setDefaultNetworkActive(false)
        shadowCm.setActiveNetworkInfo(null)
        shadowCm.setNetworkCapabilities(activeNetwork, null)
        assertFalse(NetworkConnectivityObserver.isOnline(context))
    }
}
