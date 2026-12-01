package app.ani.cine.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ani.cine.BuildConfig
import app.ani.cine.Graph
import app.ani.cine.R
import app.ani.cine.data.AnimeConfigRepo
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

@Composable
private fun Group(title: String, top: Int = 8, content: @Composable () -> Unit) {
    AText(title, Modifier.padding(top = top.dp, bottom = 12.dp), weight = 500, color = C.Mut)
    Column(Modifier.fillMaxWidth().clip(Shp.R2).background(C.S2).padding(horizontal = 16.dp)) { content() }
}

@Composable
private fun ChoiceRow(label: String, options: List<String>, selected: String, onPick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        AText(label, Modifier.padding(bottom = 8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { o -> Chip(o, on = o == selected) { onPick(o) } }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AText(label)
        AText(value, color = C.Mut)
    }
}

@Composable
private fun ToggleRow(label: String, on: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AText(label)
        Box(
            Modifier.width(44.dp).height(26.dp).clip(RoundedCornerShape(13.dp))
                .background(if (on) C.Ac else C.S3).tap { onToggle(!on) }.padding(3.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(Modifier.size(20.dp).clip(CircleShape).background(C.Tx))
        }
    }
}

@Composable
fun SettingsScreen(toast: (String) -> Unit, onLang: () -> Unit = {}) {
    val st = Graph.store
    val p = st.prefs
    val rs by Graph.resolver.status.collectAsState()
    val cfg = AnimeConfigRepo.config
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val speeds = listOf("0.75\u00d7", "1\u00d7", "1.25\u00d7", "1.5\u00d7", "2\u00d7")
    val speedVals = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
    val steps = listOf("5s", "10s", "15s", "30s", "60s")
    val stepVals = listOf(5, 10, 15, 30, 60)
    val sysLang = stringResource(R.string.s_lang_system)
    val bestLabel = stringResource(R.string.s_best)
    val offLabel = stringResource(R.string.s_off)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
        Group(stringResource(R.string.s_playback)) {
            ChoiceRow(stringResource(R.string.s_sub_lang), listOf(offLabel, "English", "Arabic", "French", "Spanish", "Portuguese", "German"), p.subLang) {
                st.updatePrefs(p.copy(subLang = it))
            }
            Hair()
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AText(stringResource(R.string.s_sub_size))
                AniSlider(
                    value = (p.subSize - 16) / 14f,
                    onChange = { st.updatePrefs(p.copy(subSize = (16 + it * 14).roundToInt())) },
                    modifier = Modifier.width(140.dp),
                    track = C.S3,
                )
            }
            Hair()
            ChoiceRow(stringResource(R.string.s_speed), speeds, speeds[speedVals.indexOf(p.speed).coerceAtLeast(1)]) {
                st.updatePrefs(p.copy(speed = speedVals[speeds.indexOf(it)]))
            }
            Hair()
            ChoiceRow(stringResource(R.string.s_seek_step), steps, steps[stepVals.indexOf(p.seekStep).coerceAtLeast(0)]) {
                st.updatePrefs(p.copy(seekStep = stepVals[steps.indexOf(it)]))
            }
            Hair()
            ToggleRow(stringResource(R.string.s_auto_next), p.autoNext) {
                st.updatePrefs(p.copy(autoNext = it))
            }
            Hair()
            ChoiceRow(stringResource(R.string.s_language), listOf(sysLang, "English", "\u0627\u0644\u0639\u0631\u0628\u064a\u0629"), if (p.lang == "system") sysLang else if (p.lang == "ar") "\u0627\u0644\u0639\u0631\u0628\u064a\u0629" else "English") {
                val v = when (it) {
                    sysLang -> "system"
                    "\u0627\u0644\u0639\u0631\u0628\u064a\u0629" -> "ar"
                    else -> "en"
                }
                if (v != p.lang) {
                    st.updatePrefs(p.copy(lang = v))
                    onLang()
                }
            }
            Hair()
            ChoiceRow(stringResource(R.string.download_quality), listOf(bestLabel, "1080p", "720p", "480p"), if (p.quality == "best") bestLabel else p.quality) {
                st.updatePrefs(p.copy(quality = if (it == bestLabel) "best" else it))
            }
        }
        Group(stringResource(R.string.s_source), top = 24) {
            InfoRow(stringResource(R.string.s_resolver), rs.source)
            Hair()
            InfoRow(stringResource(R.string.s_version), rs.version.toString())
            Hair()
            InfoRow(
                stringResource(R.string.s_last_update),
                if (rs.updatedAt > 0) DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(rs.updatedAt)) else stringResource(R.string.s_never),
            )
            if (rs.error != null) {
                Hair()
                AText(rs.error ?: "", Modifier.padding(vertical = 12.dp), size = 12, color = C.Mut)
            }
            Hair()
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn(
                    stringResource(R.string.s_refresh),
                    { scope.launch { toast(Graph.resolver.refresh()?.let { ctx.getString(R.string.s_refresh_failed, it) } ?: ctx.getString(R.string.s_resolver_updated)) } },
                    Modifier.weight(1f), ghost = true,
                )
                Btn(
                    stringResource(R.string.s_home_refresh),
                    { scope.launch { toast(AnimeConfigRepo.refresh()?.let { ctx.getString(R.string.s_refresh_failed, it) } ?: ctx.getString(R.string.s_home_updated)) } },
                    Modifier.weight(1f), ghost = true,
                )
            }
            InfoRow(stringResource(R.string.s_home_source), cfg.source)
        }
        Group(stringResource(R.string.s_about), top = 24) {
            Column(Modifier.padding(vertical = 16.dp)) {
                AText("ani cine", weight = 500)
                AText(
                    "${BuildConfig.VERSION_NAME}\n${stringResource(R.string.s_about_line)}",
                    Modifier.padding(top = 2.dp), size = 12, color = C.Mut, lh = 1.6f,
                )
            }
        }
    }
}
