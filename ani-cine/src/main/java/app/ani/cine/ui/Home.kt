package app.ani.cine.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ani.cine.R
import app.ani.cine.Graph
import app.ani.cine.data.AnimeConfigRepo
import app.ani.cine.data.AnimePick
import app.ani.cine.data.ShowGroup
import app.ani.cine.data.ShowMeta
import app.ani.cine.data.toShow
import coil3.compose.AsyncImage
import java.util.Locale

private data class CardModel(val g: ShowGroup?, val pick: AnimePick, val sub: String, val p: Float? = null)

@Composable
private fun PosterCard(m: CardModel, width: androidx.compose.ui.unit.Dp, onOpen: (ShowGroup) -> Unit) {
    val show = m.g?.toShow() ?: app.ani.cine.data.Show(
        key = "", title = m.pick.name.ifBlank { m.pick.title }, thumb = m.pick.thumb,
        hue = m.pick.title.hashCode().mod(360).toFloat(),
    )
    Column(Modifier.width(width).tap { m.g?.let(onOpen) }) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(Shp.R2).background(if (show.none) C.S2 else show.bg())) {
            AText(show.title.take(1), Modifier.align(Alignment.Center), size = 24, weight = 500, color = show.fg())
            if (show.thumb.isNotBlank()) {
                AsyncImage(
                    model = show.thumb, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        AText(show.title, Modifier.padding(top = 6.dp), maxLines = 1, size = 12, color = C.Tx)
        if (m.sub.isNotBlank()) AText(m.sub, Modifier.padding(top = 1.dp), maxLines = 1, size = 12, color = C.Mut)
    }
}

/** Big featured hero poster with the IMDb-style badge, like Cinemana's home top row. */
@Composable
private fun HeroCard(m: CardModel, width: androidx.compose.ui.unit.Dp, onOpen: (ShowGroup) -> Unit) {
    val show = m.g?.toShow() ?: app.ani.cine.data.Show(
        key = "", title = m.pick.name.ifBlank { m.pick.title }, thumb = m.pick.thumb,
        hue = m.pick.title.hashCode().mod(360).toFloat(),
    )
    val meta by produceState<ShowMeta?>(null, m.pick.title) {
        if (m.pick.rating.isBlank() || m.pick.year.isBlank()) value = runCatching { Graph.repo.info(m.pick.title) }.getOrNull()
    }
    val rating = m.pick.rating.ifBlank { meta?.rating.orEmpty() }
    val year = m.pick.year.ifBlank { meta?.year.orEmpty() }
    Column(Modifier.width(width).tap { m.g?.let(onOpen) }) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(Shp.R2).background(if (show.none) C.S2 else show.bg())) {
            AText(show.title.take(1), Modifier.align(Alignment.Center), size = 32, weight = 500, color = show.fg())
            if (show.thumb.isNotBlank()) {
                AsyncImage(
                    model = show.thumb, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (rating.isNotBlank()) {
                Box(
                    Modifier.align(Alignment.TopStart).padding(6.dp)
                        .clip(RoundedCornerShape(4.dp)).background(C.Badge).padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    AText("IMDb $rating", size = 10, weight = 600, color = C.BadgeTx, maxLines = 1)
                }
            }
        }
        AText(show.title, Modifier.padding(top = 8.dp), maxLines = 1, size = 14, weight = 500)
        Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (year.isNotBlank()) AText(year, size = 12, color = C.Mut)
            if (m.pick.tag.isNotBlank()) AText(m.pick.tag.uppercase(Locale.ROOT), size = 12, color = C.Ac2, weight = 500)
        }
    }
}

/** Resolve one configured title to a show group (cached in AnimeConfigRepo). */
@Composable
private fun rememberGroup(title: String): ShowGroup? {
    val resolved by AnimeConfigRepo.resolved
    return resolved[title]
}

/** "2 seasons, +1 more" style label for a card. */
@Composable
fun ShowGroup.subLabel(): String {
    val n = seasons.count { it.kind == "season" }
    val o = seasons.size - n
    val a = when (n) { 0 -> ""; 1 -> stringResource(R.string.one_season); else -> stringResource(R.string.seasons_fmt, n) }
    val b = if (o > 0) (if (n == 0) stringResource(R.string.entries_fmt, o) else stringResource(R.string.plus_more_fmt, o)) else ""
    return listOf(a, b).filter { it.isNotEmpty() }.joinToString(", ")
}

@Composable
fun HomeScreen(onOpen: (ShowGroup) -> Unit) {
    val st = Graph.store
    val cfg = AnimeConfigRepo.config
    val cont = st.hist.values.sortedByDescending { it.t }
        .mapNotNull { h -> st.group(h.gk)?.let { g -> h to g } }
        .distinctBy { it.second.key }.take(12)
        .map { (h, g) ->
            val frac = if (h.dur > 0) (h.pos / h.dur).toFloat() else 0f
            if (frac > 0.92f) CardModel(g, AnimePick(title = g.name), stringResource(R.string.watched_episode, h.ep))
            else CardModel(
                g, AnimePick(title = g.name),
                stringResource(R.string.episode_left, h.ep, maxOf(1, Math.round((h.dur - h.pos) / 60.0).toInt())),
                frac,
            )
        }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        if (cfg.featured.isEmpty() && cont.isEmpty() && cfg.rows.isEmpty()) {
            Empty(
                stringResource(R.string.nothing_here),
                stringResource(R.string.get_started),
                Modifier.padding(horizontal = 16.dp),
            )
        }
        if (cfg.featured.isNotEmpty()) {
            SectionHeader(stringResource(R.string.featured))
            val w = 132.dp
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(cfg.featured, key = { it.title }) { pick ->
                    val g = rememberGroup(pick.title)
                    HeroCard(CardModel(g, pick, ""), w, onOpen)
                }
            }
        }
        if (cont.isNotEmpty()) {
            SectionHeader(stringResource(R.string.continue_watching))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(cont, key = { it.g!!.key }) { m ->
                    PosterCard(m, 108.dp, onOpen)
                }
            }
        }
        cfg.rows.forEach { row ->
            val title = if (java.util.Locale.getDefault().language == "ar" && row.titleAr.isNotBlank()) row.titleAr
            else row.title.ifBlank { row.id }
            SectionHeader(title)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(row.picks, key = { it.title }) { pick ->
                    val g = rememberGroup(pick.title)
                    PosterCard(CardModel(g, pick, ""), 108.dp, onOpen)
                }
            }
        }
    }
}
