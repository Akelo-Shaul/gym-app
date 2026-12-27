package app.gym.test3d

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The backdrop of the light 3D theme, so that the player has no visible edge. */
val Page = Color(0xfff4f6f8)
val Ink = Color(0xff17202b)
val Quiet = Color(0xff5c6876)
val Line = Color(0xffdde3ea)
val Good = Color(0xff0a7d47)
val Fair = Color(0xff9a5b00)
val Bad = Color(0xffc62f24)

@Composable
fun Look(content: @Composable () -> Unit) {
    MaterialTheme(lightColorScheme(primary = Ink, onPrimary = Color.White, background = Page, surface = Page, onSurface = Ink), content = content)
}

@Composable
fun Pill(text: String, active: Boolean, modifier: Modifier = Modifier, color: Color = Ink, onClick: () -> Unit) {
    val fill = if (active) color else Color.White
    Box(
        modifier.clip(CircleShape).background(fill).border(1.dp, if (active) fill else Line, CircleShape)
            .selectable(active, onClick = onClick).defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).padding(horizontal = 16.dp),
        Alignment.Center,
    ) {
        Text(text, color = if (active) Color.White else Ink, fontSize = 15.sp, maxLines = 1)
    }
}
