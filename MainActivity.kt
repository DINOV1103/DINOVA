package uz.dinova.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.core.Strings
import uz.dinova.app.data.AppSettings
import uz.dinova.app.data.LanguageStore
import uz.dinova.app.data.ThemeMode
import uz.dinova.app.notify.Notifier
import uz.dinova.app.ui.DarkColors
import uz.dinova.app.ui.DinovaBackground
import uz.dinova.app.ui.LightColors
import uz.dinova.app.ui.DinovaRoot
import uz.dinova.app.ui.DinovaTheme
import uz.dinova.app.ui.LocalAppContainer
import uz.dinova.app.ui.LocalAppSettings
import uz.dinova.app.ui.OnboardingScreen
import uz.dinova.app.ui.PendingAction
import java.util.Locale

/** Ilova tilini Activity konfiguratsiyasiga qo'llash (DatePicker va tizim matnlari uchun). */
object LocaleHelper {
    fun wrap(base: Context, lang: String): Context {
        val locale = Locale.forLanguageTag(lang)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }
}

class MainActivity : ComponentActivity() {

    private val pending = MutableStateFlow<PendingAction?>(null)
    private var appliedLang = "uz"
    @Volatile private var ready = false

    override fun attachBaseContext(newBase: Context) {
        appliedLang = LanguageStore.get(newBase)
        super.attachBaseContext(LocaleHelper.wrap(newBase, appliedLang))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { !ready }
        val container = (application as DinovaApp).container
        if (savedInstanceState == null) handleIntent(intent)

        setContent {
            val settingsState by container.settings.settings.collectAsStateWithLifecycle<AppSettings?>(initialValue = null)
            val pendingAction by pending.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            val st = settingsState ?: return@setContent
            ready = true

            val dark = when (st.theme) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                )
                onDispose { }
            }
            // Til o'zgarsa — Activity konfiguratsiyasini yangilash
            LaunchedEffect(st.language) {
                if (st.language != appliedLang) {
                    LanguageStore.save(this@MainActivity, st.language)
                    recreate()
                }
            }

            CompositionLocalProvider(
                LocalAppContainer provides container,
                LocalAppSettings provides st,
                LocalStrings provides Strings.of(st.language),
            ) {
                DinovaTheme(dark = dark) {
                    DinovaBackground {
                        val scrim = if (dark) DarkColors.bg else LightColors.bg
                        if (!st.onboarded) {
                            OnboardingScreen(
                                settings = st,
                                onLanguage = { lang -> scope.launch { container.settings.update { it.copy(language = lang) } } },
                                onFinish = { name, lang ->
                                    scope.launch {
                                        container.settings.update { it.copy(userName = name, language = lang, onboarded = true) }
                                    }
                                }
                            )
                        } else {
                            DinovaRoot(pending = pendingAction, onPendingConsumed = { pending.value = null })
                        }
                        // Status bar ostidagi kontent o'qilishi uchun yumshoq fon
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .windowInsetsTopHeight(WindowInsets.statusBars)
                                .background(Brush.verticalGradient(listOf(scrim.copy(alpha = 0.95f), scrim.copy(alpha = 0.75f))))
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as DinovaApp).container.refreshStale()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val action: PendingAction? = when {
            intent.hasExtra(Notifier.EXTRA_RESCHEDULE_TASK) ->
                PendingAction.Reschedule(intent.getLongExtra(Notifier.EXTRA_RESCHEDULE_TASK, -1))
            intent.hasExtra(Notifier.EXTRA_OPEN_TASK) ->
                PendingAction.OpenTask(intent.getLongExtra(Notifier.EXTRA_OPEN_TASK, -1))
            intent.hasExtra(Notifier.EXTRA_OPEN_ROUTE) ->
                intent.getStringExtra(Notifier.EXTRA_OPEN_ROUTE)?.let { PendingAction.OpenRoute(it) }
            else -> null
        }
        intent.removeExtra(Notifier.EXTRA_RESCHEDULE_TASK)
        intent.removeExtra(Notifier.EXTRA_OPEN_TASK)
        intent.removeExtra(Notifier.EXTRA_OPEN_ROUTE)
        if (action != null) pending.value = action
    }
}
