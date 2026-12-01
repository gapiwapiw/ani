package app.ani.cine

import android.Manifest
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import app.ani.cine.ui.CineApp
import app.ani.cine.ui.CineTheme
import java.util.Locale

class CineMainActivity : ComponentActivity() {
    private val notifPerm = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /** Called before the first download so the progress notification can show. Safe to call repeatedly. */
    fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    /** Wrap the base context with the app language stored in prefs (system / en / ar). */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent { CineTheme { CineApp() } }
    }
}

object LocaleHelper {
    fun wrap(base: Context): Context {
        val lang = try {
            val f = java.io.File(base.filesDir, "state.json")
            if (f.exists()) org.json.JSONObject(f.readText())
                .optJSONObject("prefs")?.optString("lang", "system") ?: "system"
            else "system"
        } catch (e: Exception) { "system" }
        if (lang == "system") return base
        val loc = Locale.forLanguageTag(lang)
        Locale.setDefault(loc)
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocale(loc)
        cfg.setLayoutDirection(loc)
        return base.createConfigurationContext(cfg)
    }
}
