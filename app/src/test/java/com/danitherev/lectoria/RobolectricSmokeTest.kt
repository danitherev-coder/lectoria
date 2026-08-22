import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Working-infra smoke for the Robolectric JVM test strategy.
 *
 * Proves Android instrumented-style tests run under AGP 9.3.1 on the JVM at
 * a pinned SDK below compileSdk(37), including application context access.
 * If this class goes red, V0.2 reverts to a device-only androidTest gate
 * per the design fallback.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RobolectricSmokeTest {

    @Test
    fun `application context resolves on the jvm`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals("com.danitherev.lectoria", context.packageName)
    }
}
