package app.universal.patch.manager.ui.component

import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.universal.patch.manager.R
import com.google.accompanist.drawablepainter.rememberDrawablePainter

/** latka's own icon, for the places that show the app itself. */
@Composable
internal fun ManagerIconImage(contentDescription: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val drawable = remember(context) { AppCompatResources.getDrawable(context, R.mipmap.ic_launcher) }
    Image(
        painter = rememberDrawablePainter(drawable),
        contentDescription = contentDescription,
        modifier = modifier
    )
}
