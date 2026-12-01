package app.ani.cine.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.ani.cine.BuildConfig
import app.ani.cine.Graph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** One card in the featured hero row or a genre shelf. */
data class AnimePick(
    val title: String,
    val name: String = "",
    val thumb: String = "",
    val rating: String = "",
    val year: String = "",
    val tag: String = "",
    val desc: String = "",
)

data class AnimeRow(val id: String, val title: String, val titleAr: String, val picks: List<AnimePick>)

data class AnimeConfig(
    val version: Int = 0,
    val featured: List<AnimePick> = emptyList(),
    val rows: List<AnimeRow> = emptyList(),
    val source: String = "bundled",
) {
    val isEmpty: Boolean get() = featured.isEmpty() && rows.isEmpty()

    companion object {
        fun fromJson(text: String, source: String): AnimeConfig {
            val o = JSONObject(text)
            fun pick(j: JSONObject): AnimePick = AnimePick(
                title = j.optString("title"),
                name = j.optString("name"),
                thumb = j.optString("thumb"),
                rating = j.optString("rating"),
                year = j.optString("year"),
                tag = j.optString("tag"),
                desc = j.optString("desc"),
            )
            val featured = o.optJSONArray("featured")?.let { a ->
                (0 until a.length()).mapNotNull { i ->
                    val p = pick(a.optJSONObject(i) ?: return@mapNotNull null)
                    if (p.title.isBlank()) null else p
                }
            } ?: emptyList()
            val rows = o.optJSONArray("rows")?.let { a ->
                (0 until a.length()).mapNotNull { i ->
                    val r = a.optJSONObject(i) ?: return@mapNotNull null
                    val titles = r.optJSONArray("titles") ?: return@mapNotNull null
                    val picks = (0 until titles.length()).mapNotNull { k ->
                        val t = titles.optString(k)
                        if (t.isBlank()) null else AnimePick(title = t)
                    }
                    if (picks.isEmpty()) null
                    else AnimeRow(
                        id = r.optString("id", "row$i"),
                        title = r.optString("title"),
                        titleAr = r.optString("titleAr"),
                        picks = picks,
                    )
                }
            } ?: emptyList()
            return AnimeConfig(o.optInt("version", 1), featured, rows, source)
        }
    }
}

/**
 * The home menu content. Loaded from [BuildConfig.ANIME_URL] (a plain anime.json in the ani repo
 * so it can be edited by hand), then the bundled assets copy. Refresh re-fetches.
 */
object AnimeConfigRepo {
    var config by mutableStateOf(AnimeConfig())
        private set

    /** Resolved title -> ShowGroup, so cards open the same show the resolver knows. */
    var resolved by mutableStateOf<Map<String, ShowGroup>>(emptyMap())
        private set

    private val failed = HashSet<String>()

    fun init(scope: kotlinx.coroutines.CoroutineScope) {
        scope.launch(Dispatchers.IO) {
            load()
            resolveAll()
        }
    }

    suspend fun load() {
        val remote = withContext(Dispatchers.IO) {
            if (BuildConfig.ANIME_URL.isBlank()) null
            else runCatching {
                Graph.client.newCall(okhttp3.Request.Builder().url(BuildConfig.ANIME_URL).build())
                    .execute().use { r -> if (r.isSuccessful) r.body.string() else null }
            }.getOrNull()
        }
        config = if (remote != null) {
            runCatching { AnimeConfig.fromJson(remote, "remote") }.getOrElse { bundled() }
        } else bundled()
    }

    private fun bundled(): AnimeConfig = runCatching {
        val s = Graph.app.assets.open("anime.json").bufferedReader().readText()
        AnimeConfig.fromJson(s, "bundled")
    }.getOrDefault(AnimeConfig())

    suspend fun refresh(): String? {
        load()
        resolveAll()
        return if (config.isEmpty) "Empty config" else null
    }

    /** Turn each configured title into a resolver group (best effort, cached). */
    suspend fun resolveAll() {
        val out = resolved.toMutableMap()
        val all = config.featured.map { it.title } + config.rows.flatMap { it.picks.map { p -> p.title } }
        for (t in all.distinct()) {
            if (t in out || t in failed) continue
            try {
                val g = Graph.repo.search(t, "sub").groups.firstOrNull {
                    it.name.equals(t, true) || it.name.startsWith(t, true)
                } ?: Graph.repo.search(t, "sub").groups.firstOrNull()
                if (g != null) {
                    out[t] = g
                    Graph.store.remember(g)
                } else failed.add(t)
            } catch (e: Exception) {
                failed.add(t)
            }
            resolved = out.toMap()
        }
    }
}
