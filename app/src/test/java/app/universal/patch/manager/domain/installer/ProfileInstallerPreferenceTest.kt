package app.universal.patch.manager.domain.installer

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class ProfileInstallerPreferenceTest {
    @Test
    fun `profile auto install survives both parameter handoffs`() {
        val selected = source("SelectedAppInfoViewModel.kt")
        val params = selected.substringAfter("suspend fun getPatcherParams()")
            .substringBefore("private fun ")
        val patcher = source("PatcherViewModel.kt").substringAfter("fun maybeAutoInstall()")
            .substringBefore("fun installWithToken(")
        assertTrue(params.contains("autoInstall = profile?.autoInstall == true"))
        assertTrue(patcher.contains("input.autoInstall &&"))
        assertTrue(selected.substringAfter("private fun loadProfileConfiguration(")
            .substringBefore("val sourcesList").contains("installerTokenMatchesPatchMode("))
    }

    private fun source(name: String): String = sequenceOf(
        File("app/src/main/java/app/universal/patch/manager/ui/viewmodel/$name"),
        File("src/main/java/app/universal/patch/manager/ui/viewmodel/$name")
    ).first { it.isFile }.readText()
}
