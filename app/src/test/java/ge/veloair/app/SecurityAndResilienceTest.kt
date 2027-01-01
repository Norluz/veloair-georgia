package ge.veloair.app

import ge.veloair.app.data.AirInterpolator
import ge.veloair.app.data.AppUpdater
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.CyclingAdvisor
import ge.veloair.app.data.EmojiHelper
import ge.veloair.app.data.LiveCrowdRadar
import ge.veloair.app.data.PollutantReading
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.SafeHttpClient
import ge.veloair.app.data.WalkingAdvisor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityAndResilienceTest {

    @Test
    fun updaterBlocksUntrustedAndHttpUrls() {
        assertTrue(SafeHttpClient.isTrustedGithubUrl("https://github.com/Norluz/veloair-georgia/releases/download/v1.9.1/ihaeri.apk"))
        assertTrue(SafeHttpClient.isTrustedGithubUrl("https://objects.githubusercontent.com/github-production-release-asset/file.apk"))
        assertTrue(SafeHttpClient.isTrustedGithubUrl("https://release-assets.githubusercontent.com/file.apk"))

        // Downgrade & spoofed domains MUST be rejected
        assertFalse(SafeHttpClient.isTrustedGithubUrl("http://github.com/Norluz/veloair-georgia/file.apk"))
        assertFalse(SafeHttpClient.isTrustedGithubUrl("https://github.com.evil.example/file.apk"))
        assertFalse(SafeHttpClient.isTrustedGithubUrl("https://evil-githubusercontent.com/file.apk"))
        assertFalse(SafeHttpClient.isTrustedGithubUrl("javascript:alert(1)"))
        assertFalse(SafeHttpClient.isTrustedGithubUrl(""))
    }

    @Test
    fun geoCoordinatesRejectOutOfBoundsAndNaN() {
        assertTrue(SafeHttpClient.isValidGeoCoord(41.7151, 44.7871))
        assertFalse(SafeHttpClient.isValidGeoCoord(91.0, 44.7))
        assertFalse(SafeHttpClient.isValidGeoCoord(-89.0, 44.7))
        assertFalse(SafeHttpClient.isValidGeoCoord(41.7, 181.0))
        assertFalse(SafeHttpClient.isValidGeoCoord(Double.NaN, 44.7))
        assertFalse(SafeHttpClient.isValidGeoCoord(Double.POSITIVE_INFINITY, 44.7))
    }

    @Test
    fun pollutantEvaluationHandlesFuzzedExtremeValues() {
        assertEquals(AqiLevel.NO_DATA, PollutantType.PM25.evaluateLevel(null))
        assertEquals(AqiLevel.NO_DATA, PollutantType.PM25.evaluateLevel(Double.NaN))
        assertEquals(AqiLevel.NO_DATA, PollutantType.PM25.evaluateLevel(Double.POSITIVE_INFINITY))
        assertEquals(AqiLevel.NO_DATA, PollutantType.PM25.evaluateLevel(-50.0))
        assertEquals(AqiLevel.NO_DATA, PollutantType.PM25.evaluateLevel(999_999.0))
        assertEquals(AqiLevel.GOOD, PollutantType.PM25.evaluateLevel(5.0))
        assertEquals(AqiLevel.VERY_POOR, PollutantType.PM25.evaluateLevel(250.0))
    }

    @Test
    fun cyclingAndWalkingAdvisorsNeverCrashOnExtremeOrEmptyData() {
        val emptyCycling = CyclingAdvisor.assess(emptyMap())
        assertEquals(0, emptyCycling.score)
        val emptyWalking = WalkingAdvisor.assess(emptyMap(), emptyCycling.bestWindowKa)
        assertEquals(0, emptyWalking.score)

        val extremeMap = mapOf(
            PollutantType.PM25 to PollutantReading(PollutantType.PM25, 5000.0, null, AqiLevel.VERY_POOR, emptyList()),
            PollutantType.NO2 to PollutantReading(PollutantType.NO2, 9999.0, null, AqiLevel.VERY_POOR, emptyList())
        )
        val c = CyclingAdvisor.assess(extremeMap)
        val w = WalkingAdvisor.assess(extremeMap, c.bestWindowKa)
        assertTrue(c.score in 5..100)
        assertTrue(w.score in 8..100)
    }

    @Test
    fun inputSanitizerStripsControlCharsAndCapsLength() {
        val malicious = "  hello\u0000\u0007\u001Bworld" + "A".repeat(500)
        val clean = SafeHttpClient.sanitizeInput(malicious, 50)
        assertEquals(50, clean.length)
        assertFalse(clean.contains('\u0000'))
        assertFalse(clean.contains('\u001B'))
    }

    @Test
    fun versionComparisonHandlesEdgeCases() {
        assertTrue(AppUpdater.isNewerVersion("1.9.1", "1.9.0"))
        assertTrue(AppUpdater.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(AppUpdater.isNewerVersion("1.9.0", "1.9.0"))
        assertFalse(AppUpdater.isNewerVersion("1.8.9", "1.9.0"))
        assertFalse(AppUpdater.isNewerVersion("invalid", "1.9.0"))
    }

    @Test
    fun interpolatorHandlesEmptyStationsSafely() {
        val result = AirInterpolator.estimateForPoint(41.7151, 44.7871, "Test", emptyList())
        assertEquals(null, result)
    }

    @Test
    fun firebaseRtdbUrlValidationBlocksUntrustedHosts() {
        assertTrue(LiveCrowdRadar.isValidFirebaseRtdbUrl("https://ihaeri-default-rtdb.europe-west1.firebasedatabase.app"))
        assertTrue(LiveCrowdRadar.isValidFirebaseRtdbUrl("https://ihaeri.firebaseio.com"))
        assertFalse(LiveCrowdRadar.isValidFirebaseRtdbUrl("http://ihaeri.firebaseio.com"))
        assertFalse(LiveCrowdRadar.isValidFirebaseRtdbUrl("https://evil.example.com/firebaseio.com"))
        assertTrue(EmojiHelper.weatherEmoji(0).isNotBlank())
    }
}
