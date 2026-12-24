package app.universal.patch.manager.patcher.worker

import app.universal.patch.manager.patcher.ProgressEvent
import app.universal.patch.manager.patcher.StepId
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class PatchTimingsTest {
    private fun start(i: Int) = ProgressEvent.Started(StepId.ExecutePatch(i))
    private fun done(i: Int) = ProgressEvent.Completed(StepId.ExecutePatch(i))

    @Test
    fun timesPatchesAndCountsDeferredOnes() {
        val timings = PatchTimings()
        timings.record(start(0), 0)
        timings.record(done(0), 10)
        timings.record(start(1), 10)
        timings.record(start(2), 15)
        timings.record(done(2), 45)
        timings.record(done(1), 900)
        val file = File.createTempFile("timings", null).apply { deleteOnExit() }
        timings.write(file, listOf("a", "b", "c"))
        assertEquals(PatchTimeReport(listOf("c" to 30L, "a" to 10L), 1), PatchTimings.read(file))
    }
}
