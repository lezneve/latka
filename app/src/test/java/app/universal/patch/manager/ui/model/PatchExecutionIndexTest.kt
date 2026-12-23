package app.universal.patch.manager.ui.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PatchExecutionIndexTest {
    private val selection = mapOf(1 to setOf("c", "a"), 2 to setOf("b"))

    @Test
    fun indexesFollowTheGloballySortedKeys() {
        assertEquals(mapOf(1 to setOf("a", "c")), selection.withoutExecutionIndexes(setOf(1)))
    }

    @Test
    fun removingEveryPatchLeavesNoBundles() {
        assertEquals(emptyMap<Int, Set<String>>(), selection.withoutExecutionIndexes(setOf(0, 1, 2)))
    }
}
