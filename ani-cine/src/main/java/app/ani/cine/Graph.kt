package app.ani.cine

import android.app.Application
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.offline.DownloadManager
import app.ani.cine.data.AnimeConfigRepo
import app.ani.cine.data.Downloads
import app.ani.cine.data.Repo
import app.ani.cine.data.Resolver
import app.ani.cine.data.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.Executors

/** Process-wide singletons. Created in [CineApplication] so services can use them after process death. */
object Graph {
    lateinit var app: Application
        private set
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val client: OkHttpClient by lazy { OkHttpClient.Builder().build() }
    lateinit var store: Store
        private set
    lateinit var resolver: Resolver
        private set
    lateinit var repo: Repo
        private set

    /** Downloaded HLS data (segments, playlists). Shared by the download manager and offline playback. */
    @get:androidx.annotation.OptIn(UnstableApi::class)
    val cache: SimpleCache by lazy {
        SimpleCache(File(app.filesDir, "cinecache"), NoOpCacheEvictor(), dbProvider)
    }

    /** One provider shared by the cache and the download manager. */
    val dbProvider: StandaloneDatabaseProvider by lazy { StandaloneDatabaseProvider(app) }

    /** Max 2 downloads at once. Requests carry the resolver's headers through [Store.dlHeaders]. */
    val downloadManager: DownloadManager by lazy {
        val http = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
        val upstream = ResolvingDataSource.Factory(http) { spec -> spec.withAdditionalHeaders(store.dlHeaders) }
        DownloadManager(app, dbProvider, cache, upstream, Executors.newFixedThreadPool(6)).also {
            it.maxParallelDownloads = 2
        }
    }

    /** Used by Coil: adds the headers the resolver declares for image hosts. */
    val imageClient: OkHttpClient by lazy {
        client.newBuilder().addInterceptor { chain ->
            val b = chain.request().newBuilder()
            for ((k, v) in resolver.imageHeaders) b.header(k, v)
            chain.proceed(b.build())
        }.build()
    }

    fun init(app: Application) {
        this.app = app
        store = Store(File(app.filesDir, "state.json"), scope)
        resolver = Resolver(app, client)
        repo = Repo(resolver)
        scope.launch(Dispatchers.IO) { runCatching { resolver.init() } }
        Downloads.start()
        AnimeConfigRepo.init(scope)
    }
}
