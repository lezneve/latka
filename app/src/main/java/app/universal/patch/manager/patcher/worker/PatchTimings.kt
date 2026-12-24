package app.universal.patch.manager.patcher.worker

import app.universal.patch.manager.patcher.ProgressEvent
import app.universal.patch.manager.patcher.StepId
import java.io.File

/**
 * Time from a patch's start to its result. A result that arrives after another patch has started
 * was deferred to finalization, so its time would be wrong: it is counted, not timed.
 */
internal class PatchTimings {
    private val started = mutableMapOf<Int, Long>()
    private val millis = mutableMapOf<Int, Long>()
    private val deferred = mutableSetOf<Int>()

    @Synchronized
    fun record(event: ProgressEvent, now: Long) {
        if (event is ProgressEvent.Started && event.stepId == StepId.LoadPatches) {
            started.clear()
            millis.clear()
            deferred.clear()
            return
        }
        val index = (event.stepId as? StepId.ExecutePatch)?.index ?: return
        when (event) {
            is ProgressEvent.Started -> {
                deferred += started.keys
                started.clear()
                deferred -= index
                millis -= index
                started[index] = now
            }
            is ProgressEvent.Completed -> started.remove(index)?.let { millis[index] = now - it }
            else -> Unit
        }
    }

    @Synchronized
    fun write(file: File, names: List<String>) {
        file.writeText(buildString {
            appendLine(deferred.size)
            millis.entries.sortedByDescending { it.value }.forEach { (index, time) ->
                names.getOrNull(index)?.let { appendLine("$time\t$it") }
            }
        })
    }

    companion object {
        fun fileFor(output: File) = File(output.path + ".timings")

        fun read(file: File): PatchTimeReport? = runCatching {
            val lines = file.readLines().filter { it.isNotBlank() }
            val patches = lines.drop(1).map {
                val (time, name) = it.split('\t', limit = 2)
                name to time.toLong()
            }
            PatchTimeReport(patches, lines.first().toInt()).takeIf { patches.isNotEmpty() }
        }.getOrNull()
    }
}

/** [patches] are name to milliseconds, slowest first. */
data class PatchTimeReport(val patches: List<Pair<String, Long>>, val deferred: Int)
