package app.ani.cine.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ani.cine.R
import app.ani.cine.Graph
import app.ani.cine.data.SearchOut
import app.ani.cine.data.ShowGroup
import app.ani.cine.data.ShowMeta
import app.ani.cine.data.toShow
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun SearchField(q: String, onQ: (String) -> Unit, modifier: Modifier = Modifier) {
    var focused by remember { mutableStateOf(false) }
    val border by animateColorAsState(if (focused) C.Ac2 else C.Ln, motion(Motion.D2), label = "qborder")
    Box(modifier.height(44.dp).clip(Shp.R2).background(C.S2)) {
        AIcon(AniIcons.Search, C.Mut, 20.dp, Modifier.align(Alignment.CenterEnd).padding(end = 12.dp))
        BasicTextField(
            value = q,
            onValueChange = onQ,
            singleLine = true,
            textStyle = TextStyle(color = C.Tx, fontSize = 16.sp, fontFamily = CineFont),
            cursorBrush = SolidColor(C.Ac2),
            modifier = Modifier.fillMaxSize().padding(start = 14.dp, end = 40.dp)
                .wrapContentHeight(Alignment.CenterVertically)
                .onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                Box {
                    if (q.isEmpty()) AText(stringResource(R.string.search_hint), size = 16, color = C.Mut)
                    inner()
                }
            },
        )
    }
}

private sealed interface SState {
    data object Idle : SState
    data object Loading : SState
    data class Done(val out: SearchOut) : SState
    data class Err(val msg: String) : SState
}

private data class RecentItem(val g: ShowGroup, val year: String, val genre: String, val rating: String)

private fun genreAr(genre: String): String = when (genre.lowercase(Locale.ROOT)) {
    "action" -> "أكشن"
    "comedy" -> "كوميديا"
    "crime" -> "جريمة"
    "drama" -> "دراما"
    "fantasy" -> "خيال"
    "adventure" -> "مغامرة"
    "sci-fi", "science fiction" -> "خيال علمي"
    "animation" -> "أنيميشن"
    "romance" -> "رومانسي"
    "horror" -> "رعب"
    else -> genre
}

/** One recent-search row: poster, title, year + genre, IMDb-style badge. Long-press to remove. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentRow(item: RecentItem, onOpen: (ShowGroup) -> Unit, onRemove: () -> Unit) {
    var ask by remember { mutableStateOf(false) }
    val show = item.g.toShow()
    Row(
        Modifier.fillMaxWidth().combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = { onOpen(item.g) },
            onLongClick = { ask = true },
        ).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Poster(show, Modifier.width(56.dp), small = true)
        Column(Modifier.weight(1f)) {
            AText(show.title, weight = 500, maxLines = 1)
            val genreLine = listOf(item.year, item.genre).filter { it.isNotBlank() }.joinToString(" - ")
            if (genreLine.isNotBlank()) {
                AText(genreLine, Modifier.padding(top = 2.dp), size = 12, color = C.Mut, maxLines = 1)
            }
        }
        if (item.rating.isNotBlank()) {
            Box(Modifier.clip(RoundedCornerShape(4.dp)).background(C.Badge).padding(horizontal = 6.dp, vertical = 2.dp)) {
                AText("IMDb ${item.rating}", size = 12, weight = 600, color = C.BadgeTx, maxLines = 1)
            }
        }
    }
    ConfirmDialog(
        visible = ask,
        title = stringResource(R.string.remove_from_recent),
        text = stringResource(R.string.remove_from_recent_msg, show.title),
        confirm = stringResource(R.string.remove),
        dismiss = stringResource(R.string.cancel),
        onConfirm = { ask = false; onRemove() },
        onDismiss = { ask = false },
    )
}

/** App-styled confirmation dialog (no Material components). */
@Composable
fun ConfirmDialog(
    visible: Boolean,
    title: String,
    text: String,
    confirm: String,
    dismiss: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(visible, enter = fadeIn(motion(Motion.D2)), exit = fadeOut(motion(Motion.D2))) {
        Box(
            Modifier.fillMaxSize().background(Color(0x8C000000))
                .plainClick(onDismiss).padding(horizontal = 40.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.animateEnterExit(
                    enter = scaleIn(motion(Motion.D2), initialScale = 0.95f),
                    exit = scaleOut(motion(Motion.D2), targetScale = 0.95f),
                ).fillMaxWidth().clip(Shp.R3).background(C.S2).plainClick { }
                    .padding(20.dp),
            ) {
                AText(title, size = 16, weight = 600)
                AText(text, Modifier.padding(top = 8.dp), color = C.Mut, lh = 1.5f)
                Row(
                    Modifier.fillMaxWidth().padding(top = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    Btn(dismiss, onDismiss, ghost = true)
                    Btn(confirm, onConfirm)
                }
            }
        }
    }
}

@Composable
fun SearchScreen(q: String, mode: String, onQ: (String) -> Unit, onOpen: (ShowGroup) -> Unit) {
    val st = Graph.store
    var state by remember(q, mode) { mutableStateOf<SState>(SState.Idle) }
    LaunchedEffect(q, mode) {
        if (q.isBlank()) return@LaunchedEffect
        state = SState.Loading
        delay(450)
        state = try {
            // Text queries are intentionally not saved to search history.
            SState.Done(Graph.repo.search(q.trim(), mode))
        } catch (e: Exception) {
            SState.Err(e.message ?: "Something went wrong")
        }
    }
    val recents = st.recentA.mapNotNull { st.group(it) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        if (q.isBlank()) {
            if (recents.isNotEmpty()) {
                SectionHeader(stringResource(R.string.recent_searches), stringResource(R.string.clear)) {
                    recents.forEach { st.removeRecent(it.key) }
                }
                recents.forEach { g ->
                    val meta by produceState<ShowMeta?>(null, g.name) {
                        value = runCatching { Graph.repo.info(g.name) }.getOrNull()
                    }
                    val genre = meta?.genres?.firstOrNull().orEmpty()
                    val locGenre = if (Locale.getDefault().language == "ar") genreAr(genre) else genre
                    RecentRow(RecentItem(g, meta?.year.orEmpty(), locGenre, meta?.rating.orEmpty()), onOpen) {
                        st.removeRecent(g.key)
                    }
                }
            } else {
                Empty(
                    stringResource(R.string.find_something),
                    stringResource(R.string.type_a_title),
                    Modifier.padding(horizontal = 16.dp),
                )
            }
            return@Column
        }
        Spacer(Modifier.height(16.dp))
        when (val s = state) {
            SState.Idle, SState.Loading ->
                AText(stringResource(R.string.searching), Modifier.padding(horizontal = 16.dp), color = C.Mut)
            is SState.Err ->
                Empty(stringResource(R.string.search_failed), s.msg, Modifier.padding(horizontal = 16.dp))
            is SState.Done ->
                if (s.out.groups.isEmpty()) {
                    Empty(
                        stringResource(R.string.no_results, q),
                        stringResource(R.string.no_results_hint),
                        Modifier.padding(horizontal = 16.dp),
                    )
                } else {
                    s.out.groups.chunked(3).forEach { row ->
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            row.forEach { g ->
                                ShowCard(g.toShow(), g.subLabel(), null, Modifier.weight(1f)) { onOpen(g) }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
        }
    }
}
