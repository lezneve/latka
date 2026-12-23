package app.universal.patch.manager.patcher.runtime

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RuntimeResourceSampleTest {
    @Test
    fun onlyRuntimeSamplesAreFiltered() {
        val sample = mapOf("message" to "UPM resources: used=64 max=512 time=3000")
        assertTrue(isRuntimeResourceSample("log", sample))
        assertTrue(isRuntimeResourceSample("memory", mapOf("max" to 512)))
        assertFalse(isRuntimeResourceSample("event", sample))
        assertFalse(isRuntimeResourceSample("log", mapOf("message" to "Merging resources")))
        assertFalse(isRuntimeResourceSample("log", emptyMap()))
    }
}
