package app.universal.patch.manager.ui.component.bundle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import app.universal.patch.manager.domain.bundles.BundleIcon
import app.universal.patch.manager.domain.bundles.BundleIconRepository
import app.universal.patch.manager.domain.bundles.PatchBundleSource
import org.koin.compose.koinInject

/** The bundle's repository image, else its owner's avatar, else the source glyph. */
@Composable
internal fun BundleSourceIcon(src: PatchBundleSource, modifier: Modifier = Modifier) {
    val icons = koinInject<BundleIconRepository>()
    val icon by produceState(BundleIcon(), src.uid, src.updatedAt) { value = icons.resolve(src) }
    CatalogIcon(icon.url, fallbackUrl = icon.avatar, modifier = modifier)
}
