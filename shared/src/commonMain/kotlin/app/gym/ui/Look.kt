package app.gym.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gym.model.Exercise
import app.gym.resources.Res
import app.gym.resources.barlow_condensed_bold
import app.gym.resources.barlow_condensed_semibold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.decodeToImageBitmap

/** The backdrop of the light 3D theme, so that the player has no visible edge. */
val Page = Color(0xfff4f6f8)
val Ink = Color(0xff17202b)
val Quiet = Color(0xff566271)
val Line = Color(0xffdde3ea)

/** The backdrop of the exercise pictures. */
val Tile = Color(0xffe9eef3)

/** The colour of a working muscle in 3D. [Coral] is the darker one for text on white. */
val Muscle = Color(0xffff5a4e)
val Coral = Color(0xffc23428)
val Good = Color(0xff0a7d47)
val GoodTint = Color(0xffe3f3ea)
val CoralTint = Color(0xfffdebe9)

private val Round = RoundedCornerShape(16.dp)

@Composable
fun Look(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = Ink, onPrimary = Color.White, secondary = Ink, onSecondary = Color.White, secondaryContainer = Line, onSecondaryContainer = Ink,
        background = Page, onBackground = Ink, surface = Page, onSurface = Ink, onSurfaceVariant = Quiet, surfaceVariant = Tile,
        surfaceContainer = Color.White, surfaceContainerHigh = Color.White, surfaceContainerHighest = Tile, surfaceContainerLow = Color.White,
        outline = Color(0xff8793a1), outlineVariant = Line, error = Coral,
    )
    MaterialTheme(colors, content = content)
}

/** The narrow letters of titles and numbers, like the ones on weight plates. */
@Composable
fun titleFont() = FontFamily(Font(Res.font.barlow_condensed_semibold, FontWeight.SemiBold), Font(Res.font.barlow_condensed_bold, FontWeight.Bold))

@Composable
fun Title(text: String, modifier: Modifier = Modifier, size: Int = 34, color: Color = Ink) =
    Text(text, modifier.semantics { heading() }, color, style = TextStyle(fontFamily = titleFont(), fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size * 1.08f).sp))

@Composable
fun Heading(text: String, modifier: Modifier = Modifier) = Title(text, modifier, 23)

@Composable
fun Body(text: String, modifier: Modifier = Modifier, color: Color = Quiet, size: Int = 16) =
    Text(text, modifier, color, fontSize = size.sp, lineHeight = (size * 1.45f).sp)

/** A page that scrolls, with a back button if there is somewhere to go back to. */
@Composable
fun ScrollPage(title: String?, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        if (onBack != null) TopBar(onBack, actions = actions)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = if (onBack == null) 20.dp else 0.dp, bottom = 32.dp),
            Arrangement.spacedBy(16.dp),
        ) {
            if (title != null) Title(title)
            content()
        }
    }
}

@Composable
fun TopBar(onBack: () -> Unit, title: String = "", actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp).heightIn(min = 56.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        IconButton(onBack) { Icon(Icons.Back, "Back", tint = Ink) }
        Title(title, Modifier.weight(1f), 23)
        actions()
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, color: Color = Color.White, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(Round).background(color).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).padding(16.dp),
        Arrangement.spacedBy(8.dp), content = content,
    )
}

@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, modifier.fillMaxWidth().heightIn(min = 54.dp), enabled, RoundedCornerShape(14.dp)) { Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }

@Composable
fun QuietButton(text: String, modifier: Modifier = Modifier, color: Color = Ink, onClick: () -> Unit) =
    OutlinedButton(
        onClick, modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Line),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = color),
    ) { Text(text, fontSize = 16.sp) }

@Composable
fun Pill(text: String, active: Boolean, modifier: Modifier = Modifier, color: Color = Ink, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        modifier.clip(CircleShape).background(if (active) color else Color.White).border(1.dp, if (active) color else Line, CircleShape)
            .selectable(active, role = Role.Button, onClick = onClick).defaultMinSize(minWidth = 48.dp, minHeight = 46.dp).padding(horizontal = 16.dp),
        Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        val ink = if (active) Color.White else Ink
        if (icon != null) Icon(icon, null, Modifier.size(18.dp), ink)
        Text(text, color = ink, fontSize = 15.sp, maxLines = 1)
    }
}

/** A row of [Pill]s that runs off the side of the screen. */
@Composable
fun Pills(modifier: Modifier = Modifier, side: Dp = 20.dp, content: @Composable RowScope.() -> Unit) =
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = side), Arrangement.spacedBy(8.dp), content = content)

@Composable
fun Badge(text: String, color: Color = Ink, back: Color = Line) =
    Text(text, Modifier.clip(RoundedCornerShape(6.dp)).background(back).padding(horizontal = 8.dp, vertical = 3.dp), color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)

@Composable
fun PremiumBadge() = Badge("Premium", Color.White, Ink)

/** A text size that ignores the size of text in the phone's settings, for the few labels that have no room to grow. */
@Composable
fun fixed(size: Dp): TextUnit = with(LocalDensity.current) { size.toSp() }

/** One exercise in a list. */
@Composable
fun ExerciseRow(exercise: Exercise, detail: String, modifier: Modifier = Modifier, onClick: () -> Unit, end: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().clip(Round).clickable(role = Role.Button, onClick = onClick).padding(vertical = 6.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Picture(exercise, Modifier.size(68.dp).clip(RoundedCornerShape(14.dp)))
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(exercise.name, color = Ink, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(detail, color = Quiet, fontSize = 14.sp, lineHeight = 19.sp)
        }
        end()
    }
}

/** Small enough to keep: phones with 2 GB of memory can't hold all 680 pictures. */
private object Pictures {
    private const val MOST = 48
    private val kept = LinkedHashMap<String, ImageBitmap>()

    operator fun get(id: String) = kept[id]

    /** Reads beside the main thread, so that a long list scrolls smoothly. */
    suspend fun load(id: String): ImageBitmap {
        kept[id]?.let { return it }
        val picture = withContext(Dispatchers.Default) { Res.readBytes("files/thumbs/$id.webp").decodeToImageBitmap() }
        if (kept.size >= MOST) kept.remove(kept.keys.first())
        kept[id] = picture
        return picture
    }
}

@Composable
fun Picture(exercise: Exercise, modifier: Modifier = Modifier) {
    val picture by produceState(Pictures[exercise.id], exercise.id) { value = Pictures.load(exercise.id) }
    Box(modifier.background(Tile)) { picture?.let { Image(it, null, Modifier.fillMaxSize()) } }
}

object Icons {
    val Train = icon("M6.5 7v10M17.5 7v10M3.5 9.5v5M20.5 9.5v5M6.5 12h11")
    val Plans = icon("M5 6h14M5 12h14M5 18h9")
    val Search = icon("M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0 -14M16.2 16.2L20.5 20.5")
    val Chart = icon("M4 19h16M5 14.5l4.5 -5l4 3l5.5 -7")
    val Settings = icon("M4 7h9M17 7h3M15 5v4M4 17h3M11 17h9M9 15v4")
    val Back = icon("M15 5l-7 7l7 7")
    val Next = icon("M9 5l7 7l-7 7")
    val Check = icon("M5 12.5l4.5 4.5l9.5 -10")
    val Close = icon("M6 6l12 12M18 6l-12 12")
    val Play = icon("M8 5.5l10.5 6.5l-10.5 6.5z")
    val Pause = icon("M9 6v12M15 6v12")
    val Plus = icon("M12 5v14M5 12h14")
    val Minus = icon("M5 12h14")
    val Lock = icon("M6 11h12v9h-12zM8.5 11v-3a3.5 3.5 0 0 1 7 0v3")
    val Up = icon("M12 19v-14M6 11l6 -6l6 6")
    val Down = icon("M12 5v14M6 13l6 6l6 -6")
    val Trash = icon("M5 7h14M9.5 7v-2.5h5v2.5M7 7l1 12.5h8l1 -12.5")
    val Timer = icon("M12 6a7.5 7.5 0 1 0 0 15a7.5 7.5 0 1 0 0 -15M12 10v4M9.5 3h5")
    val Edit = icon("M4.5 19.5l1 -4.5l10.5 -10.5l3.5 3.5l-10.5 10.5z")

    private fun icon(path: String): ImageVector = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(addPathNodes(path), stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        .build()
}
