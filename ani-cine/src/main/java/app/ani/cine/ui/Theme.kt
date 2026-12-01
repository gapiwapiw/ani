package app.ani.cine.ui

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.ani.cine.R

/** Cinemana visual theme: dark navy/slate background, dark card surfaces, white text, red accent. */
object C {
    val Bg = Color(0xFF051016)
    val S1 = Color(0xFF0C161F)
    val S2 = Color(0xFF141E28)
    val S3 = Color(0xFF1C2836)
    val Ln = Color(0x14FFFFFF)
    val Tx = Color(0xFFFFFFFF)
    val Mut = Color(0xFF90949D)
    val Ac = Color(0xFFC8140B)
    val Ac2 = Color(0xFFE0483C)
    val OnAc = Color(0xFFFFFFFF)
    val Badge = Color(0xFFFAEC58)
    val BadgeTx = Color(0xFF0A0A0A)
    val Logo = Color(0xFFC8140B)
}

/** Almarai (SIL OFL), the Arabic font Cinemana ships; regular + bold. */
val CineFont = FontFamily(
    Font(R.font.almarai_regular, FontWeight.Normal),
    Font(R.font.almarai_regular, FontWeight.Medium),
    Font(R.font.almarai_bold, FontWeight.SemiBold),
    Font(R.font.almarai_bold, FontWeight.Bold),
)

object Shp {
    val R1 = RoundedCornerShape(6.dp)
    val R2 = RoundedCornerShape(12.dp)
    val R3 = RoundedCornerShape(20.dp)
}

object Motion {
    const val D1 = 120
    const val D2 = 200
    const val D3 = 300
    val Ease = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
}

val LocalReducedMotion = compositionLocalOf { false }

@Composable
fun <T> motion(ms: Int): FiniteAnimationSpec<T> {
    val reduced = LocalReducedMotion.current
    return tween(durationMillis = if (reduced) 1 else ms, easing = Motion.Ease)
}

@Composable
fun CineTheme(content: @Composable () -> Unit) {
    val resolver = LocalContext.current.contentResolver
    val reduced = remember {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    CompositionLocalProvider(LocalReducedMotion provides reduced, content = content)
}
