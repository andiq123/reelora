package tv.reelora.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.os.Build
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.KeyEvent
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.focusable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import androidx.tv.material3.darkColorScheme
import coil3.compose.AsyncImage
import coil3.request.crossfade
import coil3.request.ImageRequest
import kotlinx.coroutines.Job
import android.os.SystemClock
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalTime
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val LocalDialogReady = staticCompositionLocalOf { false }
internal val LocalInternet = staticCompositionLocalOf { false }
internal val LocalForeground = staticCompositionLocalOf { true }
internal val LocalDeviceStatsEnabled = staticCompositionLocalOf { true }

private val RowBringIntoViewSpec = object : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val margin = 24f
        val end = offset + size
        if (offset >= margin && end <= containerSize - margin) return 0f
        return if (offset < margin) offset - margin else end - containerSize + margin
    }
}

// Keeps a focused card inside the shared screen margin once a row has scrolled.
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun rememberRowBringIntoView(): BringIntoViewSpec {
    val margin = with(LocalDensity.current) { ScreenMargin.toPx() }
    return remember(margin) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val end = offset + size
                if (offset >= margin && end <= containerSize - margin) return 0f
                return if (offset < margin) offset - margin else end - containerSize + margin
            }
        }
    }
}

private data class TheaterFeature(val item: MediaItem, val trailer: Trailer)
internal enum class WeatherLoadState { Loading, Ready, Error }
@Immutable
private data class LauncherApp(
    val name: String,
    val component: ComponentName,
    val icon: android.graphics.drawable.Drawable,
    val banner: android.graphics.drawable.Drawable?,
)

// System screens must not join the launcher's Home task: Home redirects can clear it.
private fun Context.openAndroidSettings(action: String = Settings.ACTION_SETTINGS, data: Uri? = null) {
    for (candidate in listOf(action, Settings.ACTION_SETTINGS).distinct()) {
        try {
            startActivity(Intent(candidate, if (candidate == action) data else null)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: ActivityNotFoundException) {
            // Some TV vendors do not expose the requested settings page.
        } catch (_: SecurityException) {
            // Fall back to the public settings entry when a vendor restricts a page.
        }
    }
    android.widget.Toast.makeText(this, getString(R.string.device_settings_unavailable), android.widget.Toast.LENGTH_SHORT).show()
}

// Some Fire OS versions answer this action with a compliance stub ("CTSDummyIntentHandler") that shows nothing.
private fun Context.homeSettingsAreStubbed(): Boolean =
    Intent(Settings.ACTION_HOME_SETTINGS).resolveActivity(packageManager)?.className?.contains("Dummy") == true

// App-icon launches enter the same Home task without constructing a second Compose tree.
class LauncherEntryActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            .setClass(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}

class MainActivity : ComponentActivity() {
    private val inputEvents = Channel<Unit>(Channel.CONFLATED)
    private lateinit var updater: AppUpdater
    private val foreground = MutableStateFlow(false)
    private val appRevision = MutableStateFlow(0)
    private val packageChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            appRevision.value += 1
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        updater = AppUpdater(this)
        val packageFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(packageChanges, packageFilter, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(packageChanges, packageFilter)
        setContent { ReeloraApp(inputEvents, foreground, appRevision, updater) }
    }

    override fun onResume() {
        super.onResume()
        foreground.value = true
        updater.resume()
    }

    override fun onPause() {
        foreground.value = false
        updater.pause()
        super.onPause()
    }
    override fun onDestroy() {
        updater.close()
        unregisterReceiver(packageChanges)
        inputEvents.close()
        super.onDestroy()
    }

}

@Composable
private fun ReeloraApp(inputEvents: Channel<Unit>, foreground: MutableStateFlow<Boolean>, appRevision: MutableStateFlow<Int>, updater: AppUpdater) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("launcher", Context.MODE_PRIVATE) }
    var romanian by remember { mutableStateOf(preferences.getBoolean("romanian", false)) }
    val isForeground by foreground.collectAsState()
    val online = rememberInternetAvailable(isForeground)
    val updateStatus by updater.status.collectAsState()
    val updateAvailable by updater.available.collectAsState()
    var deviceStatsEnabled by remember { mutableStateOf(preferences.getBoolean("deviceStatsEnabled", true)) }
    CompositionLocalProvider(LocalRomanian provides romanian, LocalForeground provides isForeground, LocalInternet provides online,
        LocalDeviceStatsEnabled provides deviceStatsEnabled) { MaterialTheme(
        typography = AppTypography,
        colorScheme = darkColorScheme(
            primary = Accent,
            secondary = WarmAccent,
            background = Background,
            surface = Surface,
            onBackground = Color.White,
            onSurface = Color.White,
        )
    ) {
        var result by remember { mutableStateOf(CatalogRepository.freshCatalog()) }
        var apps by remember { mutableStateOf(emptyList<LauncherApp>()) }
        var loadedRevision by remember { mutableStateOf(-1) }
        val appsReady = loadedRevision >= 0
        ReportDrawnWhen { appsReady }
        var selected by remember { mutableStateOf<MediaItem?>(null) }
        var searching by remember { mutableStateOf(false) }
        var searchFromSettings by remember { mutableStateOf(false) }
        var settingsSection by remember { mutableStateOf(0) }
        var settingsOpen by remember { mutableStateOf(false) }
        var weatherLocationOpen by remember { mutableStateOf(false) }
        var hiddenAppsOpen by remember { mutableStateOf(false) }
        var configuredApp by remember { mutableStateOf<LauncherApp?>(null) }
        var editingApp by remember { mutableStateOf<LauncherApp?>(null) }
        var movingAppKey by remember { mutableStateOf<String?>(null) }
        var dockFocusKey by remember { mutableStateOf<String?>(null) }
        var theater by remember { mutableStateOf<TheaterFeature?>(null) }
        var theaterReturn by remember { mutableStateOf<MediaItem?>(null) }
        var recentTheater by remember { mutableStateOf(emptyList<String>()) }
        var theaterOpen by remember { mutableStateOf(false) }
        var theaterEnabled by remember { mutableStateOf(preferences.getBoolean("theaterEnabled", false)) }
        var idleMinutes by remember {
            mutableStateOf(preferences.getInt("idleMinutes", 3).takeIf { it in THEATER_IDLE_OPTIONS } ?: 3)
        }
        var focusLift by remember { mutableStateOf(preferences.getBoolean("focusLift", true)) }
        var showAppLabels by remember { mutableStateOf(preferences.getBoolean("showAppLabels", true)) }
        var moviesEnabled by remember { mutableStateOf(preferences.getBoolean("moviesEnabled", true)) }
        var wallpaperSeed by remember { mutableStateOf(preferences.getInt("wallpaperSeed", 0)) }
        var footballWidgetEnabled by remember { mutableStateOf(preferences.getBoolean("footballWidgetEnabled", false)) }
        var weatherLocation by remember { mutableStateOf(preferences.getString("weatherLocation", "Chișinău").orEmpty()) }
        var weatherCelsius by remember { mutableStateOf(preferences.getBoolean("weatherCelsius", true)) }
        var weatherLatitude by remember { mutableStateOf(preferences.getString("weatherLatitude", null)?.toDoubleOrNull()) }
        var weatherLongitude by remember { mutableStateOf(preferences.getString("weatherLongitude", null)?.toDoubleOrNull()) }
        var use24HourClock by remember { mutableStateOf(preferences.getBoolean("use24HourClock", true)) }
        var weather by remember { mutableStateOf<WeatherNow?>(null) }
        var weatherState by remember { mutableStateOf(WeatherLoadState.Loading) }
        var appOrder by remember {
            mutableStateOf(preferences.getString("appOrder", "").orEmpty().split(',').filter(String::isNotBlank))
        }
        var hiddenApps by remember {
            mutableStateOf(preferences.getStringSet("hiddenApps", emptySet()).orEmpty().toSet())
        }
        var customAppNames by remember {
            mutableStateOf(savedCustomAppNames(preferences.all))
        }
        val orderedApps = remember(apps, appOrder, customAppNames) {
            orderLauncherApps(apps, appOrder).map { app -> customAppNames[launcherAppKey(app)]?.let { app.copy(name = it) } ?: app }
        }
        val visibleApps = remember(orderedApps, hiddenApps) {
            orderedApps.filterNot { launcherAppKey(it) in hiddenApps }
        }
        fun currentAppOrder() = orderedAppKeys(apps.map(::launcherAppKey), appOrder)
        fun moveVisibleApp(app: LauncherApp, offset: Int): Int {
            val key = launcherAppKey(app)
            val fullOrder = currentAppOrder().toMutableList()
            val visibleKeys = fullOrder.filterNot { it in hiddenApps }
            val from = visibleKeys.indexOf(key)
            if (from < 0) return 0
            val destination = (from + offset).coerceIn(visibleKeys.indices)
            if (destination == from) return from
            val targetKey = visibleKeys[destination]
            val target = fullOrder.indexOf(targetKey)
            val source = fullOrder.indexOf(key)
            fullOrder[source] = targetKey
            fullOrder[target] = key
            appOrder = fullOrder
            preferences.edit().putString("appOrder", appOrder.joinToString(",")).apply()
            return destination
        }
        fun launchApp(app: LauncherApp) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_MAIN).setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure {
                android.widget.Toast.makeText(context, if (romanian) "Nu se poate deschide ${app.name}" else "Unable to open ${app.name}", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        val theaterScope = rememberCoroutineScope()
        val theaterLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultCode ->
            theaterOpen = false
            val manualReturn = theaterReturn
            if (resultCode.resultCode == TrailerActivity.RESULT_UNAVAILABLE && manualReturn != null) {
                android.widget.Toast.makeText(context, if (romanian) "Trailer indisponibil sau blocat în regiunea ta" else "Trailer unavailable or blocked in your region", android.widget.Toast.LENGTH_LONG).show()
            }
            if (resultCode.resultCode in setOf(TrailerActivity.RESULT_FINISHED, TrailerActivity.RESULT_UNAVAILABLE) && manualReturn == null) {
                val catalog = result
                theaterScope.launch {
                    theater = catalog?.let {
                        findTheaterFeature(
                            launcherMovieSections(it).flatMap { section -> section.items },
                            recentTheater,
                        )
                    }
                    theater?.let { recentTheater = (recentTheater + mediaKey(it.item)).takeLast(10) }
                }
            } else {
                theater = null
                selected = manualReturn
                theaterReturn = null
            }
        }
        LaunchedEffect(isForeground, online, moviesEnabled, appsReady) {
            if (!isForeground || !online || !appsReady || !moviesEnabled) return@LaunchedEffect
            withFrameNanos { }
            var retryDelay = 10_000L
            while (true) {
                val loaded = CatalogRepository.load()
                result = loaded
                if (!CatalogRepository.configured) break
                val untilMidnight = java.time.Duration.between(java.time.LocalDateTime.now(), LocalDate.now().plusDays(1).atStartOfDay()).toMillis().coerceAtLeast(1_000L)
                delay(if (loaded.isDemo) retryDelay else minOf(6 * 60 * 60_000L, untilMidnight))
                retryDelay = nextCatalogRetryDelay(retryDelay)
            }
        }
        var weatherRefreshAt by remember(weatherLocation, weatherCelsius, weatherLatitude, weatherLongitude) { mutableStateOf(0L) }
        LaunchedEffect(weatherLocation, weatherCelsius, weatherLatitude, weatherLongitude) {
            weather = null
            weatherState = WeatherLoadState.Loading
        }
        LaunchedEffect(isForeground, online, weatherLocation, weatherCelsius, weatherLatitude, weatherLongitude, appsReady) {
            if (!isForeground || !online || !appsReady) return@LaunchedEffect
            weatherRefreshAt = SystemClock.elapsedRealtime() + widgetRefreshDelay(SystemClock.elapsedRealtime(), weatherRefreshAt, weatherState != WeatherLoadState.Ready)
            withFrameNanos { }
            delay(250)
            while (true) {
                delay((weatherRefreshAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
                val latest = WeatherRepository.current(weatherLocation, weatherCelsius, weatherLatitude, weatherLongitude)
                if (latest == null) weatherState = WeatherLoadState.Error else {
                    weather = latest
                    weatherState = WeatherLoadState.Ready
                }
                weatherRefreshAt = SystemClock.elapsedRealtime() + if (latest == null) 60_000L else 30 * 60_000L
            }
        }
        val revision by appRevision.collectAsState()
        LaunchedEffect(isForeground, revision) {
            if (isForeground && revision != loadedRevision) {
                apps = withContext(Dispatchers.IO) { installedTvApps(context) }
                loadedRevision = revision
            }
        }
        LaunchedEffect(theater?.trailer?.key) {
            val feature = theater ?: return@LaunchedEffect
            val intent = Intent(context, TrailerActivity::class.java)
                .putExtra("videoId", feature.trailer.key)
                .putExtra("manual", theaterReturn != null)
                .putExtra("romanian", romanian)
                .putExtra("release", releaseLabel(feature.item.releaseDate).takeIf { it.startsWith("◷ COMING ") })
            if (theaterOpen) context.startActivity(intent) else {
                theaterOpen = true
                theaterLauncher.launch(intent)
            }
        }

        val dialogOpen = searching || settingsOpen || selected != null || weatherLocationOpen || hiddenAppsOpen || configuredApp != null || editingApp != null
        Box(
            Modifier.fillMaxSize().background(Background).onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                // Preview sees D-pad keys before controls consume them, so browsing resets idle time.
                inputEvents.trySend(Unit)
                val wasPlaying = theater != null
                theater = null
                if (wasPlaying) {
                    selected = theaterReturn
                    theaterReturn = null
                }
                wasPlaying
            },
        ) {
            val catalog = result ?: remember { CatalogResult(emptyList(), isDemo = true) }
            run {
                if (moviesEnabled) {
                    Home(
                        catalog,
                        loading = result == null,
                        active = isForeground && !dialogOpen,
                        covered = dialogOpen,
                        apps = visibleApps,
                        appsReady = appsReady,
                        weather = weather,
                        weatherState = weatherState,
                        use24HourClock = use24HourClock,
                        focusLift = focusLift,
                        showAppLabels = showAppLabels,
                        updateAvailable = updateAvailable,
                        onLaunch = ::launchApp,
                        onSearch = { dockFocusKey = null; searchFromSettings = false; searching = true },
                        onSettings = { dockFocusKey = null; settingsOpen = true },
                        onConfigureApp = { dockFocusKey = launcherAppKey(it); configuredApp = it },
                        movingAppKey = movingAppKey,
                        dockFocusKey = if (dialogOpen) null else dockFocusKey,
                        onMoveApp = ::moveVisibleApp,
                        onMoveDone = { movingAppKey = null },
                        onSelect = { dockFocusKey = null; selected = it },
                    )
                } else {
                    AppsOnlyHome(
                        covered = dialogOpen,
                        apps = visibleApps,
                        appsReady = appsReady,
                        weather = weather,
                        weatherState = weatherState,
                        use24HourClock = use24HourClock,
                        focusLift = focusLift,
                        showAppLabels = showAppLabels,
                        wallpaperSeed = wallpaperSeed,
                        footballWidgetEnabled = footballWidgetEnabled,
                        updateAvailable = updateAvailable,
                        onLaunch = ::launchApp,
                        onSearch = { dockFocusKey = null; searchFromSettings = false; searching = true },
                        onSettings = { dockFocusKey = null; settingsOpen = true },
                        onConfigureApp = { dockFocusKey = launcherAppKey(it); configuredApp = it },
                        movingAppKey = movingAppKey,
                        dockFocusKey = if (dialogOpen) null else dockFocusKey,
                        onMoveApp = ::moveVisibleApp,
                        onMoveDone = { movingAppKey = null },
                    )
                }
                if (searching) {
                    SearchDialog(
                        visible = selected == null,
                        suggestions = catalog.sections.firstOrNull()?.items.orEmpty().take(10),
                        onDismiss = { searching = false; settingsOpen = searchFromSettings; searchFromSettings = false },
                        onSelect = { dockFocusKey = null; selected = it },
                    )
                }
                selected?.let { item ->
                    DetailsDialog(
                        item = item,
                        similar = catalog.sections.flatMap { it.items }.distinctBy(::mediaKey).filter { mediaKey(it) != mediaKey(item) }.take(5),
                        onDismiss = { selected = null },
                        onSelect = { dockFocusKey = null; selected = it },
                        onPlayTrailer = { trailer ->
                            theaterReturn = item
                            theater = TheaterFeature(item, trailer)
                            recentTheater = (recentTheater + mediaKey(item)).takeLast(10)
                            selected = null
                        },
                    )
                }
                if (settingsOpen) SettingsDialog(
                    section = settingsSection,
                    onSectionChange = { settingsSection = it },
                    updateStatus = updateStatus,
                    onUpdate = updater::check,
                    updateAvailable = updateAvailable,
                    deviceStatsEnabled = deviceStatsEnabled,
                    onDeviceStats = {
                        deviceStatsEnabled = it
                        preferences.edit().putBoolean("deviceStatsEnabled", it).apply()
                    },
                    theaterEnabled = theaterEnabled,
                    idleMinutes = idleMinutes,
                    focusLift = focusLift,
                    showAppLabels = showAppLabels,
                    moviesEnabled = moviesEnabled,
                    footballWidgetEnabled = footballWidgetEnabled,
                    romanian = romanian,
                    weatherLocation = weatherLocation,
                    weatherCelsius = weatherCelsius,
                    use24HourClock = use24HourClock,
                    hiddenAppCount = orderedApps.count { launcherAppKey(it) in hiddenApps },
                    onSearch = {
                        settingsOpen = false
                        searchFromSettings = true
                        searching = true
                    },
                    onTheaterEnabled = {
                        theaterEnabled = it
                        preferences.edit().putBoolean("theaterEnabled", it).apply()
                    },
                    onIdleMinutes = {
                        idleMinutes = it
                        preferences.edit().putInt("idleMinutes", it).apply()
                    },
                    onFocusLift = {
                        focusLift = it
                        preferences.edit().putBoolean("focusLift", it).apply()
                    },
                    onShowAppLabels = {
                        showAppLabels = it
                        preferences.edit().putBoolean("showAppLabels", it).apply()
                    },
                    onMoviesEnabled = {
                        moviesEnabled = it
                        theater = null
                        searching = false
                        selected = null
                        preferences.edit().putBoolean("moviesEnabled", it).apply()
                    },
                    onNextWallpaper = {
                        wallpaperSeed += 1
                        preferences.edit().putInt("wallpaperSeed", wallpaperSeed).apply()
                    },
                    onFootballWidget = {
                        footballWidgetEnabled = it
                        preferences.edit().putBoolean("footballWidgetEnabled", it).apply()
                    },
                    onWeatherLocation = {
                        settingsOpen = false
                        weatherLocationOpen = true
                    },
                    onWeatherCelsius = {
                        weatherCelsius = it
                        preferences.edit().putBoolean("weatherCelsius", it).apply()
                    },
                    onClockFormat = {
                        use24HourClock = it
                        preferences.edit().putBoolean("use24HourClock", it).apply()
                    },
                    onLanguage = {
                        romanian = it
                        preferences.edit().putBoolean("romanian", it).apply()
                    },
                    onHiddenApps = {
                        settingsOpen = false
                        hiddenAppsOpen = true
                    },
                    onSystemSettings = { context.openAndroidSettings() },
                    onHomeSettings = { context.openAndroidSettings(Settings.ACTION_HOME_SETTINGS) },
                    onDismiss = { settingsOpen = false },
                )
                if (weatherLocationOpen) WeatherLocationDialog(
                    location = weatherLocation,
                    onSave = { place ->
                        weatherLocation = place.label
                        weatherLatitude = place.latitude
                        weatherLongitude = place.longitude
                        preferences.edit()
                            .putString("weatherLocation", place.label)
                            .putString("weatherLatitude", place.latitude.toString())
                            .putString("weatherLongitude", place.longitude.toString())
                            .apply()
                        weatherLocationOpen = false
                        settingsOpen = true
                    },
                    onDismiss = {
                        weatherLocationOpen = false
                        settingsOpen = true
                    },
                )
                if (hiddenAppsOpen) HiddenAppsDialog(
                    apps = orderedApps.filter { launcherAppKey(it) in hiddenApps },
                    onLaunch = ::launchApp,
                    onRestore = { app ->
                        val key = launcherAppKey(app)
                        dockFocusKey = key
                        hiddenApps = hiddenApps - key
                        preferences.edit().putStringSet("hiddenApps", hiddenApps).apply()
                    },
                    onDismiss = { hiddenAppsOpen = false; settingsOpen = true },
                )
                configuredApp?.let { app ->
                    AppOptionsDialog(
                        app = app,
                        onMove = {
                            movingAppKey = launcherAppKey(app)
                            configuredApp = null
                        },
                        onRename = {
                            editingApp = app
                            configuredApp = null
                        },
                        onAppInfo = {
                            configuredApp = null
                            context.openAndroidSettings(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.component.packageName}"),
                            )
                        },
                        onHide = {
                            val key = launcherAppKey(app)
                            val index = visibleApps.indexOfFirst { launcherAppKey(it) == key }
                            dockFocusKey = visibleApps.getOrNull(index + 1)?.let(::launcherAppKey)
                                ?: visibleApps.getOrNull(index - 1)?.let(::launcherAppKey) ?: "settings"
                            hiddenApps = hiddenApps + key
                            preferences.edit().putStringSet("hiddenApps", hiddenApps).apply()
                            configuredApp = null
                        },
                        onDismiss = { configuredApp = null },
                    )
                }
                editingApp?.let { app ->
                    AppRenameDialog(
                        app = app,
                        onSave = { name ->
                            val key = launcherAppKey(app)
                            customAppNames = customAppNames + (key to name)
                            preferences.edit().putString("customName:$key", name).apply()
                            editingApp = null
                        },
                        onReset = {
                            val key = launcherAppKey(app)
                            customAppNames = customAppNames - key
                            preferences.edit().remove("customName:$key").apply()
                            editingApp = null
                        },
                        onDismiss = { editingApp = null; configuredApp = app },
                    )
                }
            }
        }

        val overlayOpen = dialogOpen || movingAppKey != null
        LaunchedEffect(result, theater, theaterEnabled, idleMinutes, isForeground, online, moviesEnabled, overlayOpen) {
            val catalog = result ?: return@LaunchedEffect
            if (theater != null || !theaterEnabled || !isForeground || !online || !moviesEnabled || overlayOpen) return@LaunchedEffect
            awaitIdleResult(inputEvents, idleMinutes * 60_000L) {
                findTheaterFeature(launcherMovieSections(catalog).flatMap { it.items }, recentTheater)
            }.let {
                theater = it
                theaterReturn = null
                recentTheater = (recentTheater + mediaKey(it.item)).takeLast(10)
            }
        }
    } }
}

internal fun mediaKey(item: MediaItem) = "${item.mediaType}-${item.id}"
internal val THEATER_IDLE_OPTIONS = listOf(1, 3, 5, 10, 15, 30)
internal fun nextTheaterIdleMinutes(current: Int) =
    THEATER_IDLE_OPTIONS[(THEATER_IDLE_OPTIONS.indexOf(current) + 1).coerceAtLeast(0) % THEATER_IDLE_OPTIONS.size]

internal fun launcherMovieSections(catalog: CatalogResult): List<CatalogSection> {
    val preferred = listOf(
        "Popular movies",
        "Now in cinemas",
        "Trending this week",
        "Top rated movies",
        "Popular series",
        "Popular animation",
        "Coming soon",
    )
        .mapNotNull { title -> catalog.sections.firstOrNull { it.title == title && it.items.isNotEmpty() } }
        .ifEmpty { catalog.sections.filter { it.items.isNotEmpty() }.take(6) }
    val discovery = discoveryMovies(catalog)
    val seen = mutableSetOf<String>()
    return (listOfNotNull(discovery.takeIf { it.isNotEmpty() }?.let { CatalogSection(0, "Discover movies", it) }) + preferred)
        .mapNotNull { section ->
            // A title already offered above adds no discovery value in another shelf.
            val unique = section.items.filter { seen.add(mediaKey(it)) }
            section.copy(items = unique).takeIf { unique.isNotEmpty() }
        }
}

@Suppress("DEPRECATION")
// The dock's own Settings tile covers these; a second gear only adds noise.
private val SystemSettingsPackages = setOf("com.android.tv.settings", "com.android.settings")

private fun installedTvApps(context: Context): List<LauncherApp> {
    val manager = context.packageManager
    val intents = listOf(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
    )
    return intents.flatMap { manager.queryIntentActivities(it, 0) }
        .filter { it.activityInfo.packageName != context.packageName && it.activityInfo.packageName !in SystemSettingsPackages }
        .distinctBy { it.activityInfo.packageName }
        .mapNotNull {
            runCatching { LauncherApp(
                it.loadLabel(manager).toString(),
                ComponentName(it.activityInfo.packageName, it.activityInfo.name),
                it.loadIcon(manager),
                it.activityInfo.loadBanner(manager) ?: it.activityInfo.applicationInfo.loadBanner(manager),
            ) }.getOrNull()
        }
        .sortedBy { it.name.lowercase() }
}

internal fun dockEntryIndex(appKeys: List<String>, key: String?): Int = when (key) {
    "search" -> appKeys.size
    "settings" -> appKeys.size + 1
    else -> appKeys.indexOf(key).coerceAtLeast(0)
}

private fun launcherAppKey(app: LauncherApp) = app.component.flattenToShortString()

private fun orderLauncherApps(apps: List<LauncherApp>, savedOrder: List<String>): List<LauncherApp> {
    val byKey = apps.associateBy(::launcherAppKey)
    return orderedAppKeys(byKey.keys.toList(), savedOrder).mapNotNull(byKey::get)
}

internal fun orderedAppKeys(installed: List<String>, saved: List<String>) =
    saved.filter { it in installed }.distinct() + installed.filterNot { it in saved }

internal fun savedCustomAppNames(values: Map<String, *>) = values.mapNotNull { (key, value) ->
    if (key.startsWith("customName:") && value is String) key.removePrefix("customName:") to value else null
}.toMap()

internal fun nextDiscoveryItem(items: List<MediaItem>, recent: List<String>): MediaItem? {
    val unseen = items.filterNot { mediaKey(it) in recent }
    return (unseen.ifEmpty { items.filterNot { mediaKey(it) == recent.lastOrNull() } }).randomOrNull()
        ?: items.firstOrNull()
}

/** The title shown before the current one; [recent] ends with the current title. */
internal fun previousDiscoveryItem(items: List<MediaItem>, recent: List<String>): MediaItem? =
    recent.dropLast(1).asReversed().firstNotNullOfOrNull { key -> items.firstOrNull { mediaKey(it) == key } }

internal fun nextCatalogRetryDelay(current: Long) = (current * 2).coerceAtMost(5 * 60_000L)

private suspend fun findTheaterFeature(items: List<MediaItem>, recent: List<String>): TheaterFeature? {
    val candidates = items.distinctBy(::mediaKey)
    var attempted = recent
    repeat(minOf(8, candidates.size)) {
        val item = nextDiscoveryItem(candidates, attempted) ?: return null
        attempted = (attempted + mediaKey(item)).takeLast(candidates.size)
        CatalogRepository.details(item).trailer?.let { return TheaterFeature(item, it) }
    }
    return null
}

@SuppressLint("SetJavaScriptEnabled")
class TrailerActivity : Activity() {
    companion object {
        const val RESULT_FINISHED = RESULT_FIRST_USER
        const val RESULT_UNAVAILABLE = RESULT_FIRST_USER + 1
    }

    private lateinit var player: WebView
    private lateinit var releaseBadge: TextView
    private var manual = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    view.evaluateJavascript(
                        """(()=>{if(window.reeloraWatching)return;window.reeloraWatching=true;let started=false;document.addEventListener('playing',()=>started=true,true);let timer=setInterval(()=>{let video=document.querySelector('video');if(video){clearInterval(timer);video.addEventListener('ended',()=>{if(!document.querySelector('.ad-showing'))Reelora.onEnded()})}},500);setTimeout(()=>{let video=document.querySelector('video');if(!started&&!(video&&video.currentTime>0))Reelora.onUnavailable()},15000)})()""",
                        null,
                    )
                }
            }
            addJavascriptInterface(PlayerBridge(), "Reelora")
            setBackgroundColor(android.graphics.Color.BLACK)
            isFocusable = false
            isFocusableInTouchMode = false
        }
        val density = resources.displayMetrics.density
        releaseBadge = TextView(this).apply {
            setTextColor(0xFFFF9A82.toInt())
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = .06f
            setPadding((16 * density).toInt(), (10 * density).toInt(), (16 * density).toInt(), (10 * density).toInt())
            background = GradientDrawable().apply {
                setColor(0xE612121A.toInt())
                cornerRadius = 16 * density
                setStroke((density).toInt().coerceAtLeast(1), 0x88FF8064.toInt())
            }
            elevation = 8 * density
        }
        val content = FrameLayout(this).apply {
            addView(player, FrameLayout.LayoutParams(-1, -1))
            addView(releaseBadge, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply {
                topMargin = (96 * density).toInt()
                marginEnd = (32 * density).toInt()
            })
        }
        setContentView(content)
        content.translationX = 28 * density
        content.alpha = .92f
        content.animate().translationX(0f).alpha(1f).setDuration(220)
            .setInterpolator(android.view.animation.PathInterpolator(.2f, .8f, .2f, 1f)).start()
        play(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        play(intent)
    }

    private fun play(intent: Intent) {
        manual = intent.getBooleanExtra("manual", false)
        val romanian = intent.getBooleanExtra("romanian", false)
        releaseBadge.text = intent.getStringExtra("release")
            ?.removePrefix("◷ COMING ")
            ?.let { "${if (romanian) "ÎN CURÂND" else "COMING"}  ·  $it" }
            .orEmpty()
        releaseBadge.animate().cancel()
        if (releaseBadge.text.isEmpty()) {
            releaseBadge.visibility = android.view.View.GONE
        } else {
            releaseBadge.visibility = android.view.View.VISIBLE
            releaseBadge.alpha = 0f
            releaseBadge.translationX = 24 * resources.displayMetrics.density
            releaseBadge.animate().translationX(0f).alpha(1f).setStartDelay(320).setDuration(240)
                .setInterpolator(android.view.animation.PathInterpolator(.2f, .8f, .2f, 1f)).start()
        }
        if (manual) android.widget.Toast.makeText(
            this,
            if (romanian) "← →  Derulează 10s   •   OK  Redă/Pauză   •   Înapoi  Închide" else "← →  Seek 10s   •   OK  Play/Pause   •   Back  Close",
            android.widget.Toast.LENGTH_LONG,
        ).show()
        val videoId = intent.getStringExtra("videoId").orEmpty()
            .filter { it.isLetterOrDigit() || it == '-' || it == '_' }
        player.loadUrl(
            "https://www.youtube.com/embed/$videoId?autoplay=1&controls=1&rel=0&playsinline=1&origin=https%3A%2F%2Freelora.app",
            mapOf("Referer" to "https://reelora.app/"),
        )
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return super.dispatchKeyEvent(event)
        if (!manual || event.keyCode == KeyEvent.KEYCODE_BACK) {
            setResult(RESULT_OK)
            finish()
            return true
        }
        val script = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND ->
                "document.querySelector('video').currentTime=Math.max(0,document.querySelector('video').currentTime-10)"
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD ->
                "document.querySelector('video').currentTime+=10"
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ->
                "(()=>{let v=document.querySelector('video');v.paused?v.play():v.pause()})()"
            KeyEvent.KEYCODE_MEDIA_PLAY -> "document.querySelector('video').play()"
            KeyEvent.KEYCODE_MEDIA_PAUSE -> "document.querySelector('video').pause()"
            else -> return super.dispatchKeyEvent(event)
        }
        player.evaluateJavascript(script, null)
        return true
    }

    private inner class PlayerBridge {
        @android.webkit.JavascriptInterface
        fun onEnded() = runOnUiThread {
            setResult(RESULT_FINISHED)
            finish()
        }

        @android.webkit.JavascriptInterface
        fun onUnavailable() = runOnUiThread {
            setResult(RESULT_UNAVAILABLE)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        player.onResume()
        player.resumeTimers()
    }

    override fun onPause() {
        player.evaluateJavascript("document.querySelectorAll('video').forEach(v=>v.pause())", null)
        player.onPause()
        player.pauseTimers()
        super.onPause()
    }

    override fun onDestroy() {
        player.stopLoading()
        (player.parent as? android.view.ViewGroup)?.removeView(player)
        player.removeJavascriptInterface("Reelora")
        player.destroy()
        super.onDestroy()
    }
}

@Composable
private fun LoadingBlock(width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp, radius: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.width(width).height(height).clip(RoundedCornerShape(radius))
            .background(Brush.linearGradient(listOf(Color.White.copy(alpha = .12f), Accent.copy(alpha = .06f)))),
    )
}

@Composable
private fun LoadingPosterRow() {
    Row(
        Modifier.height(132.dp).padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        repeat(5) {
            Box(
                Modifier.width(196.dp).height(116.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Color.White.copy(alpha = .11f), Accent.copy(alpha = .055f)))),
            )
        }
    }
}

@Composable
private fun LoadingCastRow() {
    Row(Modifier.height(98.dp).padding(horizontal = 6.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(8) {
            Column(Modifier.width(96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(58.dp).background(Color.White.copy(alpha = .11f), CircleShape))
                Spacer(Modifier.height(7.dp))
                Box(Modifier.width(68.dp).height(8.dp).background(Color.White.copy(alpha = .11f), CircleShape))
            }
        }
    }
}

@Composable
private fun artworkModel(url: String): ImageRequest {
    val context = LocalContext.current
    return remember(context, url) { ImageRequest.Builder(context).data(url).build() }
}

@Composable
private fun rememberHomeChrome(covered: Boolean) = animateFloatAsState(
    targetValue = if (covered) 0f else 1f,
    animationSpec = tween(TvMotion.EnterMillis, easing = LinearOutSlowInEasing),
    label = "Home controls",
)

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun Home(
    catalog: CatalogResult,
    loading: Boolean,
    active: Boolean,
    covered: Boolean,
    apps: List<LauncherApp>,
    appsReady: Boolean,
    weather: WeatherNow?,
    weatherState: WeatherLoadState,
    use24HourClock: Boolean,
    focusLift: Boolean,
    showAppLabels: Boolean,
    updateAvailable: Boolean,
    onLaunch: (LauncherApp) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onConfigureApp: (LauncherApp) -> Unit,
    movingAppKey: String?,
    dockFocusKey: String?,
    onMoveApp: (LauncherApp, Int) -> Int,
    onMoveDone: () -> Unit,
    onSelect: (MediaItem) -> Unit,
) {
    val chromeReveal = rememberHomeChrome(covered)
    val appListState = rememberLazyListState()
    val shelfHeight = with(LocalDensity.current) { 212.dp + 28.sp.toDp() }
    // Title, gap, and card strip; the remaining height is the next shelf's peek.
    val shelfStep = with(LocalDensity.current) { 172.dp + 28.sp.toDp() }
    var catalogOpen by remember { mutableStateOf(false) }
    var displayedRow by remember { mutableStateOf(0) }
    val browseReveal = remember { Animatable(0f) }
    val showCatalog by remember { derivedStateOf { catalogOpen || browseReveal.value > 0f } }
    LaunchedEffect(catalogOpen) {
        browseReveal.animateTo(if (catalogOpen) 1f else 0f,
            tween(TvMotion.BrowseMillis, easing = TvMotion.Emphasized))
    }
    val rowPosition = remember { Animatable(0f) }
    var settledRow by remember { mutableStateOf(0) }
    LaunchedEffect(displayedRow) {
        rowPosition.animateTo(displayedRow.toFloat(), tween(TvMotion.BrowseMillis, easing = TvMotion.Emphasized))
        settledRow = displayedRow
    }
    val scope = rememberCoroutineScope()
    val heroFocus = remember { FocusRequester() }
    val appFocus = remember { FocusRequester() }
    val sections = remember(catalog) { launcherMovieSections(catalog) }
    val movieRowFocus = remember(sections) { sections.map { section -> List(section.items.size) { FocusRequester() } } }
    val movieRowState = remember(sections) { sections.map { LazyListState() } }
    val appKeys = remember(apps) { apps.map(::launcherAppKey) }
    var lastAppKey by remember { mutableStateOf<String?>(null) }
    // Keep a focus target mounted while lazy rows dispose and compose their children.
    val navigationFocus = remember { FocusRequester() }
    var focusedRow by remember { mutableStateOf(-1) } // Hero -2, dock -1, then movie rows.
    var movieIndex by remember { mutableStateOf(0) }
    var movieAnchor by remember { mutableStateOf(0) }
    var navigationJob by remember { mutableStateOf<Job?>(null) }
    var navigating by remember { mutableStateOf(false) }
    fun navigateTo(row: Int) {
        if (!appsReady || row < -2 || row >= sections.size) return
        if (!navigating && focusedRow in movieRowState.indices) {
            movieRowState[focusedRow].layoutInfo.visibleItemsInfo.firstOrNull { it.index == movieIndex }?.let {
                movieAnchor = it.offset + it.size / 2
            }
        }
        navigationJob?.cancel()
        navigating = true
        focusedRow = row
        catalogOpen = row >= 0
        if (row >= 0) displayedRow = row
        navigationFocus.requestFocus()
        navigationJob = scope.launch {
            if (row == -1) {
                val target = dockEntryIndex(appKeys, lastAppKey)
                if (appListState.layoutInfo.visibleItemsInfo.none { it.index == target }) {
                    appListState.scrollToItem(target)
                }
            }
            // Mount and measure the incoming row, then focus it while its slide is still running.
            withFrameNanos { }
            withFrameNanos { }
            when {
                row == -2 -> heroFocus.requestFocus()
                row == -1 -> appFocus.requestFocus()
                else -> {
                    val layout = movieRowState[row].layoutInfo
                    val target = nearestVisibleMovie(
                        movieAnchor,
                        layout.viewportStartOffset + 24,
                        layout.viewportEndOffset - 24,
                        layout.visibleItemsInfo.map { VisibleMovie(it.index, it.offset, it.size) },
                    ) ?: run { navigating = false; return@launch }
                    movieIndex = target
                    movieRowFocus[row][target].requestFocus()
                }
            }
            navigating = false
        }
    }
    BackHandler(enabled = active && movingAppKey == null) { navigateTo(-1) }
    LaunchedEffect(sections) {
        if (focusedRow >= 0) navigateTo(focusedRow.coerceAtMost(sections.lastIndex))
    }
    val stableBringIntoView = remember {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                // Vertical movement belongs to the shelf transition, never to the whole Home page.
                return 0f
            }
        }
    }
    val context = LocalContext.current
    val heroPreferences = remember(context) { context.getSharedPreferences("launcher", Context.MODE_PRIVATE) }
    val featured = remember(sections) {
        val pool = sections.firstOrNull { it.title == "Discover movies" }?.items
            ?: sections.take(2).flatMap { it.items }.distinctBy(::mediaKey)
        pool.filter { !it.backdropUrl.isNullOrBlank() }
    }
    var hero by remember { mutableStateOf<MediaItem?>(null) }
    var recent by remember { mutableStateOf(listOfNotNull(heroPreferences.getString("lastFeatured", null))) }
    LaunchedEffect(featured) {
        if (featured.none { mediaKey(it) == hero?.let(::mediaKey) }) {
            hero = nextDiscoveryItem(featured, recent)
        }
    }
    LaunchedEffect(hero) {
        hero?.let {
            recent = (recent + mediaKey(it)).takeLast(10)
            heroPreferences.edit().putString("lastFeatured", mediaKey(it)).apply()
        }
    }
    // The backdrop follows the card that keeps focus, debounced so fast scrolling decodes nothing.
    // Leaving the shelves keeps that title as the hero, so Explore opens what was being looked at.
    var browsed by remember { mutableStateOf<MediaItem?>(null) }
    LaunchedEffect(catalogOpen, focusedRow, movieIndex, sections) {
        if (!catalogOpen) {
            browsed?.let { hero = it }
            browsed = null
            return@LaunchedEffect
        }
        delay(450)
        sections.getOrNull(focusedRow)?.items?.getOrNull(movieIndex)
            ?.takeIf { !it.backdropUrl.isNullOrBlank() }?.let { browsed = it }
    }
    var initiallyFocused by remember { mutableStateOf(false) }
    LaunchedEffect(appsReady) {
        if (!appsReady || initiallyFocused) return@LaunchedEffect
        appListState.scrollToItem(0)
        withFrameNanos { }
        appFocus.requestFocus()
        initiallyFocused = true
    }
    fun stepHero(forward: Boolean) {
        if (forward) nextDiscoveryItem(featured, recent)?.let { hero = it }
        else previousDiscoveryItem(featured, recent)?.let {
            recent = recent.take(recent.lastIndexOf(mediaKey(it)))
            hero = it
        }
    }
    val stageVisible = !catalogOpen
    LaunchedEffect(hero, featured, active, stageVisible) {
        if (!active || !stageVisible) return@LaunchedEffect
        delay(20_000)
        nextDiscoveryItem(featured, recent)?.let {
            hero = it
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides stableBringIntoView) {
        Box(
            modifier = Modifier.fillMaxSize().clipToBounds().onPreviewKeyEvent { event ->
                if (covered) return@onPreviewKeyEvent true
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionUp, Key.DirectionDown -> {
                        if (movingAppKey != null) false
                        else {
                            val firstRow = if (hero == null) -1 else -2
                            val next = (focusedRow + if (event.key == Key.DirectionDown) 1 else -1)
                                .coerceIn(firstRow, sections.lastIndex.coerceAtLeast(-1))
                            if (next != focusedRow) navigateTo(next)
                            true
                        }
                    }
                    Key.DirectionLeft, Key.DirectionRight -> {
                        // On the hero, left and right flip through titles; a held key must not race the artwork.
                        val onHero = focusedRow == -2
                        if (onHero && !navigating && event.nativeKeyEvent.repeatCount == 0) stepHero(event.key == Key.DirectionRight)
                        navigating || onHero
                    }
                    Key.DirectionCenter, Key.Enter -> navigating
                    Key.Menu -> { onSettings(); true }
                    Key.Search -> { onSearch(); true }
                    else -> false
                }
            }.focusRequester(navigationFocus).focusProperties { canFocus = navigating }.focusable(),
        ) {
            LauncherStage(
                browsed ?: hero,
                weather,
                weatherState,
                use24HourClock,
                modifier = Modifier.fillMaxSize(),
                heroBottom = 34.dp + appDockHeight(showAppLabels),
                heroContentVisible = !catalogOpen,
                heroContentAlpha = { (1f - browseReveal.value * 3f).coerceIn(0f, 1f) * chromeReveal.value },
                statusAlpha = { chromeReveal.value },
                statusPaused = covered,
                heroAction = {
                    if (hero == null) Text(tr(if (loading) "Loading discovery…" else "Discovery unavailable · your apps are ready"), color = SecondaryText, style = TvType.Footnote)
                    hero?.let { shown -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Glass until focused, so only one thing on Home is ever solid white.
                        ActionButton(
                            "Explore",
                            Modifier.focusRequester(heroFocus).focusProperties { canFocus = !catalogOpen }.onFocusChanged {
                                if (it.isFocused && !navigating) focusedRow = -2
                            },
                        ) { onSelect(shown) }
                        val hint = animateFloatAsState(if (focusedRow == -2) 1f else 0f, tween(TvMotion.LabelMillis), label = "Hero hint")
                        Row(Modifier.graphicsLayer { alpha = hint.value }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(ChevronLeftIcon, contentDescription = null, tint = Color.White.copy(alpha = .8f), modifier = Modifier.size(16.dp))
                            Icon(ChevronRightIcon, contentDescription = null, tint = Color.White.copy(alpha = .8f), modifier = Modifier.size(16.dp))
                            Text(tr("More titles"), color = Color.White.copy(alpha = .8f), style = TvType.Footnote.overArtwork())
                        }
                    } }
                },
            ) {
                Column(Modifier.align(Alignment.BottomStart).padding(bottom = 24.dp).graphicsLayer {
                    translationY = -browseReveal.value * (shelfHeight + 20.dp).toPx()
                    alpha = chromeReveal.value
                }) {
                    AppDock(
                        apps, appsReady, appListState, if (hero == null) FocusRequester.Default else heroFocus, appFocus,
                        FocusRequester.Default,
                        focusLift, showAppLabels, updateAvailable, onLaunch, onConfigureApp, movingAppKey, dockFocusKey, onMoveApp, onMoveDone, onSettings,
                        onRowFocused = {
                            if (!navigating) {
                                lastAppKey = it
                                focusedRow = -1
                            }
                        },
                        entryKey = lastAppKey,
                        onSearch = onSearch,
                    )
                }
            }
            if (showCatalog && sections.isNotEmpty()) {
                // Runs to the screen edge so the next shelf can peek in below the focused one.
                Column(Modifier.align(Alignment.BottomStart)
                    .fillMaxWidth().height(shelfHeight + 24.dp).graphicsLayer {
                        translationY = (1f - browseReveal.value) * (shelfHeight + 24.dp).toPx()
                        alpha = chromeReveal.value
                    }.clipToBounds().padding(top = 8.dp)) {
                    // Neighbouring shelves stay composed and measured off-screen, so a remote press only
                    // moves layers that already exist; the next neighbour composes after the slide settles.
                    // A refreshed catalog must dispose rows that refer to its old indices.
                    key(sections) { Box(Modifier.fillMaxWidth().weight(1f).clipToBounds()) {
                        val shown = displayedRow.coerceIn(sections.indices)
                        val first = minOf(settledRow - 1, shown).coerceAtLeast(0)
                        val last = maxOf(settledRow + 1, shown).coerceAtMost(sections.lastIndex)
                        for (index in first..last) key(index) {
                            Box(Modifier.fillMaxWidth().height(shelfStep).graphicsLayer {
                                val distance = index - rowPosition.value
                                translationY = distance * size.height
                                // Rows outside the peek skip drawing but keep their images warm.
                                alpha = when {
                                    distance <= -1f || distance > 1f -> 0f
                                    distance > 0f -> 1f - .45f * distance
                                    else -> 1f
                                }
                            }) {
                                MediaRow(
                                    sections[index], onSelect, movieRowState[index], movieRowFocus[index], focusLift,
                                    canFocus = catalogOpen && focusedRow == index,
                                    onItemFocused = { itemIndex ->
                                        if (!navigating) {
                                            focusedRow = index
                                            movieIndex = itemIndex
                                        }
                                    },
                                )
                            }
                        }
                    } }
                }
            }
        }
    }
}

@Composable
private fun AppsOnlyHome(
    covered: Boolean,
    apps: List<LauncherApp>,
    appsReady: Boolean,
    weather: WeatherNow?,
    weatherState: WeatherLoadState,
    use24HourClock: Boolean,
    focusLift: Boolean,
    showAppLabels: Boolean,
    wallpaperSeed: Int,
    footballWidgetEnabled: Boolean,
    updateAvailable: Boolean,
    onLaunch: (LauncherApp) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onConfigureApp: (LauncherApp) -> Unit,
    movingAppKey: String?,
    dockFocusKey: String?,
    onMoveApp: (LauncherApp, Int) -> Int,
    onMoveDone: () -> Unit,
) {
    val chromeReveal = rememberHomeChrome(covered)
    val appListState = rememberLazyListState()
    val appFocus = remember { FocusRequester() }
    var football by remember { mutableStateOf<FootballSnapshot?>(null) }
    var footballState by remember { mutableStateOf(WeatherLoadState.Loading) }
    val isForeground = LocalForeground.current
    var wallpaperDay by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(isForeground) {
        if (!isForeground) return@LaunchedEffect
        while (true) {
            wallpaperDay = LocalDate.now()
            delay(java.time.Duration.between(java.time.LocalDateTime.now(), wallpaperDay.plusDays(1).atStartOfDay()).toMillis().coerceAtLeast(1_000L))
        }
    }
    val wallpaper = remember(wallpaperSeed, wallpaperDay) {
        "https://picsum.photos/seed/reelora-${wallpaperDay.toEpochDay() + wallpaperSeed}/1920/1080"
    }
    var initiallyFocused by remember { mutableStateOf(false) }
    BackHandler(enabled = movingAppKey == null) { }
    LaunchedEffect(appsReady) {
        if (!appsReady || initiallyFocused) return@LaunchedEffect
        appListState.scrollToItem(0)
        withFrameNanos { }
        appFocus.requestFocus()
        initiallyFocused = true
    }
    val online = LocalInternet.current
    var footballRefreshAt by remember { mutableStateOf(0L) }
    LaunchedEffect(footballWidgetEnabled, isForeground, online, appsReady) {
        if (!footballWidgetEnabled || !isForeground || !online || !appsReady) return@LaunchedEffect
        footballRefreshAt = SystemClock.elapsedRealtime() + widgetRefreshDelay(SystemClock.elapsedRealtime(), footballRefreshAt, footballState != WeatherLoadState.Ready)
        withFrameNanos { }
        delay(250)
        while (true) {
            delay((footballRefreshAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
            val latest = FootballRepository.load()
            if (latest != null) football = latest
            footballState = if (latest == null) WeatherLoadState.Error else WeatherLoadState.Ready
            footballRefreshAt = SystemClock.elapsedRealtime() + if (latest == null) 60_000L else footballRefreshInterval(latest)
        }
    }
    Box(
        Modifier.fillMaxSize().clipToBounds().background(Background).onPreviewKeyEvent { event ->
            if (covered) true else if (event.type != KeyEventType.KeyDown) false else when (event.key) {
                Key.Menu -> { onSettings(); true }
                Key.Search -> { onSearch(); true }
                else -> false
            }
        },
    ) {
        ArtworkBackdrop {
            AsyncImage(
                model = artworkModel(wallpaper),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Background.copy(alpha = .70f), .40f to Background.copy(alpha = .42f), .70f to Color.Transparent, 1f to Background.copy(alpha = .68f))))
        }
        HomeStatus(weather, weatherState, use24HourClock, Modifier.align(Alignment.TopEnd).padding(top = 28.dp, end = ScreenMargin).graphicsLayer { alpha = chromeReveal.value }, paused = covered)
        if (footballWidgetEnabled) FootballWidget(
            football,
            footballState,
            Modifier.align(Alignment.TopStart).padding(top = 28.dp, start = ScreenMargin).graphicsLayer { alpha = chromeReveal.value },
        )
        AppDock(
            apps = apps,
            listState = appListState,
            upFocus = FocusRequester.Default,
            firstFocus = appFocus,
            downFocus = FocusRequester.Default,
            focusLift = focusLift,
            showLabels = showAppLabels,
            updateAvailable = updateAvailable,
            onLaunch = onLaunch,
            onConfigureApp = onConfigureApp,
            movingAppKey = movingAppKey,
            dockFocusKey = dockFocusKey,
            onMoveApp = onMoveApp,
            onMoveDone = onMoveDone,
            onSettings = onSettings,
            onSearch = onSearch,
            appsReady = appsReady,
            onRowFocused = {},
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp).graphicsLayer { alpha = chromeReveal.value },
        )
    }
}

@Composable
private fun appDockHeight(labels: Boolean): Dp =
    AppTileHeight + 32.dp + if (labels) with(LocalDensity.current) { 8.dp + 16.sp.toDp() } else 0.dp

private val FootballText = Color(0xFFE9E8E3)
private val FootballSecondary = Color(0xFFD1D5D6)

@Composable
internal fun FootballWidget(snapshot: FootballSnapshot?, state: WeatherLoadState, modifier: Modifier = Modifier) {
    val zone = rememberSystemTime().zone
    val online = LocalInternet.current
    Column(modifier.widthIn(max = 470.dp).fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(painterResource(R.drawable.football_ball), contentDescription = null,
                tint = FootballText.copy(alpha = .8f), modifier = Modifier.size(16.dp))
            Text(tr("Football"), color = FootballText, style = TvType.Footnote.overArtwork(), fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(10.dp))
        AnimatedContent(
            targetState = snapshot,
            // Only loading to loaded cross-fades; a new score must roll in place.
            contentKey = { it != null },
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(100)) },
            label = "football update",
        ) { shown ->
            if (shown == null) {
                Text(tr(if (!LocalInternet.current) "Waiting for internet" else if (state == WeatherLoadState.Error) "Fixtures unavailable · retrying" else "Loading fixtures…"),
                    color = FootballText.copy(alpha = .85f), style = TvType.Footnote.overArtwork())
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (shown.live != null) {
                        val current = online && state == WeatherLoadState.Ready
                        FootballMatchSummary(if (current) "Live" else "Last known", shown.live, live = current, zone = zone)
                        if (shown.next != null) FootballMatchSummary("Upcoming", shown.next, zone = zone)
                    } else {
                        if (shown.next != null) FootballMatchSummary("Upcoming", shown.next, zone = zone)
                        if (shown.previous != null) FootballMatchSummary("Previous", shown.previous, zone = zone)
                    }
                    if (!online || state == WeatherLoadState.Error || shown.hint != null) {
                        Text(
                            if (!online) tr("Waiting for internet") else if (state == WeatherLoadState.Error) tr("Fixtures unavailable · retrying") else footballHintText(shown.hint, LocalRomanian.current),
                            color = FootballText.copy(alpha = .72f), style = TvType.Caption.overArtwork(), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// One caption line (state, competition, time) above one line of teams.
@Composable
private fun FootballMatchSummary(label: String, match: FootballMatch, live: Boolean = false, zone: java.time.ZoneId) {
    val accent = if (live) Color(0xFFA8E4C3) else FootballText
    val statusColor = if (live) accent else if (label == "Upcoming") Color(0xFFB6D6F4) else Color(0xFFD0C6E4)
    val locale = if (LocalRomanian.current) java.util.Locale.forLanguageTag("ro") else java.util.Locale.ENGLISH
    val competition = match.competition.lowercase().split(' ').joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
    val context = listOf(competition, footballSchedule(match, locale, zone)).filter(String::isNotBlank).joinToString(" · ")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                live -> Box(Modifier.size(6.dp).background(statusColor, CircleShape))
                label == "Previous" -> Icon(CheckIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(13.dp))
                else -> Icon(painterResource(R.drawable.fixture_calendar), contentDescription = null, tint = statusColor, modifier = Modifier.size(13.dp))
            }
            Text(tr(label), color = statusColor, style = TvType.Caption.overArtwork(), fontWeight = FontWeight.Medium, maxLines = 1)
            if (context.isNotBlank()) Text(context, color = FootballSecondary, style = TvType.Caption.overArtwork(), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FootballTeam(match.home, match.homeId, match.homeCountry, Modifier.weight(1f, fill = false))
            val score = footballScore(match)
            RollingText(score, (if (score == "vs") TvType.Caption else TvType.Subhead).copy(fontWeight = FontWeight.SemiBold).overArtwork(),
                Modifier.widthIn(min = 36.dp).clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = if (live) .18f else if (score != "vs") .12f else 0f)).padding(horizontal = 8.dp, vertical = 1.dp),
                color = accent, arrangement = Arrangement.Center)
            FootballTeam(match.away, match.awayId, match.awayCountry, Modifier.weight(1f, fill = false))
        }
    }
}

@Composable
private fun FootballTeam(name: String, id: String, knownCountry: String, modifier: Modifier) {
    val online = LocalInternet.current
    val country by androidx.compose.runtime.produceState(knownCountry, id, knownCountry, online) {
        value = knownCountry
        if (knownCountry.isBlank() && online) value = FootballRepository.teamCountry(id)
    }
    val flag = remember(country) { footballCountryFlag(country) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        // Reserve the tiny flag slot so a network result never shifts the team name.
        Box(Modifier.width(with(LocalDensity.current) { 18.sp.toDp() }), contentAlignment = Alignment.Center) {
            // Fire TV's emoji font does not reliably render England's subdivision flag.
            if (country.equals("England", ignoreCase = true)) Image(
                painterResource(R.drawable.flag_england), contentDescription = country,
                modifier = Modifier.fillMaxWidth().height(11.dp),
            )
            else if (flag != null) Text(flag, style = TvType.Footnote, maxLines = 1,
                modifier = Modifier.semantics { contentDescription = country })
        }
        Text(name, color = Color.White, style = TvType.Subhead.overArtwork(), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

internal fun footballScore(match: FootballMatch) =
    if (match.homeScore != null && match.awayScore != null &&
        match.status.trim().lowercase(java.util.Locale.ROOT) !in setOf("ns", "not started", "tbd", "time to be defined")) "${match.homeScore}–${match.awayScore}" else "vs"

internal fun footballSchedule(match: FootballMatch, locale: java.util.Locale = java.util.Locale.ENGLISH,
    zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String {
    val kickoff = match.kickoff?.atZone(zone)
    val date = footballMatchDay(match, zone)?.format(DateTimeFormatter.ofPattern("EEE, d MMM", locale)).orEmpty()
    val time = kickoff?.toLocalTime() ?: runCatching { LocalTime.parse(match.time) }.getOrNull()
    return listOf(date, time?.format(DateTimeFormatter.ofPattern("HH:mm")).orEmpty())
        .filter(String::isNotBlank).joinToString(" · ")
}

internal fun footballHintText(hint: FootballHint?, romanian: Boolean): String {
    if (hint == null) return if (romanian) "Urmărim World Cup, Champions League și Premier League" else "Following World Cup, Champions League and Premier League"
    val competition = hint.competition.lowercase().split(' ').joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
    return when (hint.days) {
        0 -> if (romanian) "$competition · azi" else "$competition · today"
        1 -> if (romanian) "$competition · mâine" else "$competition · tomorrow"
        else -> if (romanian) "$competition · în ${hint.days} zile" else "$competition · in ${hint.days} days"
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun AppDock(
    apps: List<LauncherApp>,
    appsReady: Boolean,
    listState: LazyListState,
    upFocus: FocusRequester,
    firstFocus: FocusRequester,
    downFocus: FocusRequester,
    focusLift: Boolean,
    showLabels: Boolean,
    updateAvailable: Boolean,
    onLaunch: (LauncherApp) -> Unit,
    onConfigureApp: (LauncherApp) -> Unit,
    movingAppKey: String?,
    dockFocusKey: String?,
    onMoveApp: (LauncherApp, Int) -> Int,
    onMoveDone: () -> Unit,
    onSettings: () -> Unit,
    onRowFocused: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    onDown: (() -> Unit)? = null,
    entryKey: String? = null,
) {
    val appKeys = remember(apps) { apps.map(::launcherAppKey) }
    val entry = dockEntryIndex(appKeys, entryKey)
    val reveal = remember { Animatable(if (appsReady) 1f else 0f) }
    LaunchedEffect(appsReady) {
        if (appsReady && reveal.value < 1f) reveal.animateTo(1f, tween(TvMotion.EnterMillis, easing = LinearOutSlowInEasing))
    }
    val scope = rememberCoroutineScope()
    var moveJob by remember { mutableStateOf<Job?>(null) }
    val returnFocus = remember { FocusRequester() }
    LaunchedEffect(dockFocusKey, appsReady) {
        if (!appsReady || dockFocusKey == null) return@LaunchedEffect
        val index = apps.indexOfFirst { launcherAppKey(it) == dockFocusKey }
            .takeIf { it >= 0 } ?: if (dockFocusKey == "settings") apps.size + 1 else return@LaunchedEffect
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == index }) listState.scrollToItem(index)
        withFrameNanos { }
        returnFocus.requestFocus()
    }
    Box(
        modifier.fillMaxWidth().height(appDockHeight(showLabels || movingAppKey != null))
    ) {
        // Like tvOS Home, tiles float directly over the artwork; no glass slab to composite each frame.
        if (!appsReady) {
            Row(Modifier.padding(horizontal = ScreenMargin, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                repeat(5) {
                    Box(Modifier.size(AppTileWidth, AppTileHeight).background(Color.White.copy(alpha = .05f), AppTileShape))
                }
            }
            return@Box
        }
        CompositionLocalProvider(LocalBringIntoViewSpec provides rememberRowBringIntoView()) {
        LazyRow(
            state = listState,
            // Edge-to-edge like the movie rows, starting on the shared screen margin.
            contentPadding = PaddingValues(horizontal = ScreenMargin, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize().graphicsLayer {
                // One layer for the shelf: drawing-only motion, no per-frame layout or per-app stagger.
                alpha = reveal.value
                translationY = (1f - reveal.value) * TvMotion.EnterDistance.toPx()
            }.focusGroup().onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown && onDown != null && movingAppKey == null) {
                    onDown()
                    true
                } else false
            },
        ) {
            itemsIndexed(
                apps,
                key = { _, app -> app.component.flattenToShortString() },
                contentType = { _, _ -> "app" },
            ) { index, app ->
                AppCard(
                    app,
                    focusLift,
                    showLabels,
                    onLaunch,
                    onConfigureApp,
                    moving = launcherAppKey(app) == movingAppKey,
                    movePosition = "${index + 1}/${apps.size}",
                    onMove = { offset ->
                        val destination = onMoveApp(app, offset)
                        moveJob?.cancel()
                        moveJob = scope.launch {
                            withFrameNanos { }
                            if (listState.layoutInfo.visibleItemsInfo.none { it.index == destination }) listState.scrollToItem(destination)
                        }
                    },
                    onMoveDone = onMoveDone,
                    onFocused = { onRowFocused(launcherAppKey(app)) },
                    modifier = Modifier.animateItem(fadeInSpec = tween(TvMotion.InsertMillis), placementSpec = tween(TvMotion.EnterMillis, easing = LinearOutSlowInEasing), fadeOutSpec = tween(TvMotion.RemoveMillis))
                        .then(if (index == entry) Modifier.focusRequester(firstFocus) else Modifier)
                        .then(if (launcherAppKey(app) == dockFocusKey) Modifier.focusRequester(returnFocus) else Modifier)
                        .onPreviewKeyEvent { event ->
                            movingAppKey == null && index == 0 && event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft
                        }
                        .focusProperties { up = upFocus; down = downFocus },
                )
            }
            item(key = "search", contentType = "action") {
                ShelfActionCard(
                    "Search", SearchIcon, focusLift, showLabels, onSearch,
                    Modifier.then(if (entry == apps.size) Modifier.focusRequester(firstFocus) else Modifier)
                        .onPreviewKeyEvent { apps.isEmpty() && it.type == KeyEventType.KeyDown && it.key == Key.DirectionLeft }
                        .focusProperties { up = upFocus; down = downFocus },
                    onFocused = { onRowFocused("search") },
                )
            }
            item(key = "settings") {
                ShelfActionCard(
                    "Settings", SettingsIcon, focusLift, showLabels, onSettings,
                    Modifier.then(if (entry == apps.size + 1) Modifier.focusRequester(firstFocus) else Modifier)
                        .then(if (dockFocusKey == "settings") Modifier.focusRequester(returnFocus) else Modifier)
                        .onPreviewKeyEvent { it.type == KeyEventType.KeyDown && it.key == Key.DirectionRight }
                        .focusProperties { up = upFocus; down = downFocus },
                    onFocused = { onRowFocused("settings") },
                    badge = updateAvailable,
                )
            }
        }
        }
    }
}

// Shown only for the focused tile, in space the dock always reserves, so focus never shifts the row.
@Composable
private fun TileLabel(text: String, visible: Boolean, color: Color = Color.White, bold: Boolean = false) {
    val alpha = animateFloatAsState(if (visible) 1f else 0f, tween(TvMotion.LabelMillis), label = "Tile label")
    Spacer(Modifier.height(8.dp))
    Text(text, Modifier.graphicsLayer { this.alpha = alpha.value }, color = color, style = TvType.Caption,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun ShelfActionCard(
    label: String,
    icon: ImageVector,
    focusLift: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    badge: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val surface by animateColorAsState(if (focused) FocusSurface else Color.White.copy(alpha = .09f), tween(180), label = "Dock action surface")
    val ink by animateColorAsState(if (focused) FocusContent else Color.White.copy(alpha = .9f), tween(180), label = "Dock action icon")
    Card(
        onClick = onClick,
        modifier = modifier.onFocusChanged { if (it.isFocused) onFocused() }.width(ActionTileWidth)
            .tvFocusMotion(focused, pressed, focusLift, surfaceHeight = AppTileHeight).zIndex(if (focused) 1f else 0f),
        colors = CardDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color.Transparent),
        scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        border = CardDefaults.border(border = Border.None, focusedBorder = Border.None, pressedBorder = Border.None),
        interactionSource = interaction,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.width(ActionTileWidth).height(AppTileHeight).clip(AppTileShape)
                    .background(surface)
                    .border(1.dp, if (focused) FocusSurface else SubtleBorder, AppTileShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = tr(label), tint = ink, modifier = Modifier.size(28.dp))
                if (badge) Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(8.dp).background(if (focused) FocusContent else Accent, CircleShape))
            }
            if (showLabel) TileLabel(tr(label), focused)
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun AppCard(
    app: LauncherApp,
    focusLift: Boolean,
    showLabel: Boolean,
    onLaunch: (LauncherApp) -> Unit,
    onConfigure: (LauncherApp) -> Unit,
    moving: Boolean,
    movePosition: String,
    onMove: (Int) -> Unit,
    onMoveDone: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val movePress = remember(moving) { RemotePressGate() }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val tileWidth = AppTileWidth
    val tileHeight = AppTileHeight
    val focusEdge = animateColorAsState(
        if (moving) WarmAccent else if (focused) Color.White else Color.Transparent,
        tween(180), label = "App focus edge",
    )
    val tileBackground = remember { Brush.linearGradient(listOf(Color(0xFF242936), Color(0xFF171A22))) }
    Card(
        onClick = { if (moving) onMoveDone() else onLaunch(app) },
        onLongClick = { if (!moving) onConfigure(app) },
        modifier = modifier.onFocusChanged { if (it.isFocused) onFocused() }.width(tileWidth)
            .tvFocusMotion(focused || moving, pressed && !moving, focusLift || moving, surfaceHeight = tileHeight)
            .zIndex(if (focused || moving) 1f else 0f)
            .onPreviewKeyEvent { event ->
                val keyCode = event.nativeKeyEvent.keyCode
                if (moving) {
                    when {
                        event.type == KeyEventType.KeyDown && keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT -> onMove(-1)
                        event.type == KeyEventType.KeyDown && keyCode == android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> onMove(1)
                        event.type == KeyEventType.KeyDown && keyCode == android.view.KeyEvent.KEYCODE_BACK -> onMoveDone()
                        keyCode == android.view.KeyEvent.KEYCODE_DPAD_UP || keyCode == android.view.KeyEvent.KEYCODE_DPAD_DOWN -> Unit
                        keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER || keyCode == android.view.KeyEvent.KEYCODE_ENTER ||
                            keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER || keyCode == android.view.KeyEvent.KEYCODE_BUTTON_A -> {
                            val consumed = movePress.consume(keyCode, event.type == KeyEventType.KeyDown, event.nativeKeyEvent.repeatCount, event.nativeKeyEvent.downTime)
                            if (!consumed && event.type == KeyEventType.KeyUp) onMoveDone()
                        }
                        else -> return@onPreviewKeyEvent false
                    }
                    return@onPreviewKeyEvent true
                }
                false
            },
        colors = CardDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color.Transparent),
        scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        border = CardDefaults.border(border = Border.None, focusedBorder = Border.None, pressedBorder = Border.None),
        interactionSource = interaction,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.width(tileWidth).height(tileHeight)
                    .clip(AppTileShape).tvFocusRim({ focusEdge.value }, AppTileShape, if (moving) 4.dp else 2.dp)
                    .background(if (app.banner == null) tileBackground else SolidColor(Color(0xFF171720))),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = app.banner ?: app.icon,
                    contentDescription = app.name,
                    contentScale = if (app.banner == null) ContentScale.Fit else ContentScale.Crop,
                    modifier = if (app.banner == null) Modifier.fillMaxWidth(.82f).fillMaxHeight(.78f) else Modifier.fillMaxSize(),
                )
            }
            if (showLabel || moving) TileLabel(
                if (moving) (if (LocalRomanian.current) "←  MUTĂ $movePosition  →" else "←  MOVE $movePosition  →") else app.name,
                focused || moving, if (moving) WarmAccent else Color.White, bold = moving,
            )
        }
    }
}

@Composable
private fun TvDialog(
    onDismiss: () -> Unit,
    modifier: Modifier,
    alignment: Alignment = Alignment.Center,
    surface: Brush? = DialogSurface,
    deferFocus: Boolean = false,
    fullBleed: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.BoxScope.(() -> Unit) -> Unit,
) {
    val confirmPress = remember { RemotePressGate() }
    val reveal = remember { Animatable(0f) }
    var ready by remember { mutableStateOf(!deferFocus) }
    var closing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val close = {
        if (!closing) {
            closing = true
            scope.launch {
                reveal.animateTo(0f, tween(100))
                onDismiss()
            }
        }
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(window) {
            window?.setWindowAnimations(0)
            window?.setDimAmount(0f)
            onDispose { }
        }
        Box(
            Modifier.fillMaxSize().drawBehind {
                drawRect(Background.copy(alpha = .34f * reveal.value))
            }.onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                if (closing) true
                else when (native.keyCode) {
                    android.view.KeyEvent.KEYCODE_DPAD_CENTER, android.view.KeyEvent.KEYCODE_ENTER,
                    android.view.KeyEvent.KEYCODE_NUMPAD_ENTER, android.view.KeyEvent.KEYCODE_BUTTON_A ->
                        confirmPress.consume(native.keyCode, event.type == KeyEventType.KeyDown, native.repeatCount, native.downTime, ready)
                    else -> false
                }
            }.padding(horizontal = if (alignment == Alignment.CenterEnd) ScreenMargin else 0.dp,
                vertical = if (alignment == Alignment.CenterEnd) 24.dp else 0.dp),
            contentAlignment = alignment,
        ) {
            Box(
                modifier.graphicsLayer {
                    alpha = reveal.value
                    scaleX = .975f + .025f * reveal.value
                    scaleY = scaleX
                    translationX = if (alignment == Alignment.CenterEnd) (1f - reveal.value) * 12.dp.toPx() else 0f
                    translationY = if (alignment == Alignment.CenterEnd) 0f else (1f - reveal.value) * TvMotion.EnterDistance.toPx()
                }.then(if (fullBleed) Modifier else Modifier.clip(DialogShape))
                    .then(if (surface != null) Modifier.background(surface) else Modifier)
                    .then(if (fullBleed) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = .18f), DialogShape)),
            ) {
                CompositionLocalProvider(LocalDialogReady provides ready) { content(close) }
            }
        }
        LaunchedEffect(Unit) {
            withFrameNanos { }
            if (closing) return@LaunchedEffect
            reveal.animateTo(1f, tween(TvMotion.EnterMillis, easing = LinearOutSlowInEasing))
            ready = true
        }
    }
}

@Composable
private fun TvTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Done,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TvType.Headline.copy(color = Color.White, fontWeight = FontWeight.Normal),
        cursorBrush = SolidColor(Accent),
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        modifier = modifier.onFocusChanged { focused = it.isFocused }.onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                keyboard?.hide()
                focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)
            } else false
        },
        decorationBox = { field ->
            Box(
                Modifier.fillMaxWidth().height(60.dp).clip(ActionShape)
                    .background(ActionSurface)
                    .border(if (focused) 2.dp else 1.dp, if (focused) FocusSurface else SubtleBorder, ActionShape)
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(tr(placeholder), color = SecondaryText, style = TvType.Headline)
                field()
            }
        },
    )
}

@Composable
private fun AppOptionsDialog(
    app: LauncherApp,
    onMove: () -> Unit,
    onRename: () -> Unit,
    onAppInfo: () -> Unit,
    onHide: () -> Unit,
    onDismiss: () -> Unit,
) {
    val first = remember { FocusRequester() }
    var action by remember { mutableStateOf<(() -> Unit)?>(null) }
    TvDialog({ action?.invoke() ?: onDismiss() }, Modifier.width(480.dp), alignment = Alignment.CenterEnd) { close ->
        val ready = LocalDialogReady.current
        LaunchedEffect(ready) { if (ready) first.requestFocus() }
        fun choose(next: () -> Unit) { action = next; close() }
        Column(Modifier.padding(DialogPadding).focusRestorer(first).focusGroup()) {
            DialogHeader(app.name, "App options",
                leading = { AsyncImage(app.icon, null, Modifier.size(48.dp), contentScale = ContentScale.Fit) },
                action = { ActionButton("Close", icon = CloseIcon, iconOnly = true, onClick = close) },
            )
            Spacer(Modifier.height(24.dp))
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppOptionTile("Move", "Reorder on Home", MoveIcon, Modifier.focusRequester(first), navigation = false) { choose(onMove) }
                AppOptionTile("Rename", "Change the name shown on Home", EditIcon) { choose(onRename) }
                AppOptionTile("App info", "Manage or uninstall", InfoIcon) { choose(onAppInfo) }
                AppOptionTile("Hide", "Restore anytime from Hidden apps", HideAppIcon, navigation = false) { choose(onHide) }
            }
        }
    }
}

@Composable
private fun AppRenameDialog(
    app: LauncherApp,
    onSave: (String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(app) { mutableStateOf(app.name) }
    val fieldFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var action by remember { mutableStateOf<(() -> Unit)?>(null) }
    TvDialog({ action?.invoke() ?: onDismiss() }, Modifier.fillMaxWidth(.72f), deferFocus = true) { close ->
        val ready = LocalDialogReady.current
        LaunchedEffect(ready) { if (ready) { fieldFocus.requestFocus(); keyboard?.show() } }
        Column(Modifier.padding(DialogPadding)) {
            DialogHeader(
                "Rename app",
                "Change the name shown on Home",
                leading = { AsyncImage(app.icon, null, Modifier.size(56.dp), contentScale = ContentScale.Fit) },
            )
                Spacer(Modifier.height(GapLarge))
                TvTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    placeholder = "App name",
                    modifier = Modifier.fillMaxWidth().focusRequester(fieldFocus),
                )
                Spacer(Modifier.height(GapLarge))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    ActionButton("Reset", icon = RefreshIcon, onClick = { keyboard?.hide(); action = onReset; close() })
                    Spacer(Modifier.width(Gap))
                    ActionButton("Cancel", icon = CloseIcon, onClick = close)
                    Spacer(Modifier.width(Gap))
                    ActionButton("Save", icon = CheckIcon, enabled = name.isNotBlank(), role = ActionRole.Primary) {
                        keyboard?.hide()
                        action = { onSave(name.trim()) }
                        close()
                    }
                }
        }
    }
}

@Composable
private fun HiddenAppsDialog(
    apps: List<LauncherApp>,
    onLaunch: (LauncherApp) -> Unit,
    onRestore: (LauncherApp) -> Unit,
    onDismiss: () -> Unit,
) {
    val done = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val restoreFocus = remember(apps) { List(apps.size) { FocusRequester() } }
    var restoredIndex by remember { mutableStateOf<Int?>(null) }
    TvDialog(onDismiss, Modifier.fillMaxWidth(.86f).fillMaxHeight(.82f)) { close ->
        val ready = LocalDialogReady.current
        LaunchedEffect(ready, apps) {
            if (!ready) return@LaunchedEffect
            val index = restoredIndex
            if (apps.isEmpty() || index == null) done.requestFocus() else {
                val target = index.coerceAtMost(apps.lastIndex)
                listState.scrollToItem(target)
                withFrameNanos { }
                restoreFocus[target].requestFocus()
            }
            restoredIndex = null
        }
        Column(Modifier.padding(DialogPadding)) {
            DialogHeader("Hidden apps", "Open an app or return it to Home", action = {
                ActionButton("Done", Modifier.focusRequester(done), icon = CheckIcon, iconOnly = true, onClick = close)
            })
            Spacer(Modifier.height(GapLarge))
            if (apps.isEmpty()) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(HomeIcon, null, tint = Accent, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(tr("No hidden apps"), style = TvType.Headline, color = Color.White)
                    Text(tr("All your apps are on Home"), style = TvType.Footnote, color = SecondaryText)
                }
            } else LazyColumn(state = listState, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(apps, key = { _, app -> launcherAppKey(app) }, contentType = { _, _ -> "hidden-app" }) { index, app ->
                    Row(Modifier.animateItem(fadeInSpec = tween(TvMotion.InsertMillis), placementSpec = tween(TvMotion.EnterMillis, easing = LinearOutSlowInEasing), fadeOutSpec = tween(TvMotion.RemoveMillis)).fillMaxWidth().clip(ControlShape).background(GroupSurface).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        AsyncImage(app.icon, null, Modifier.size(42.dp), contentScale = ContentScale.Fit)
                        Text(app.name, modifier = Modifier.weight(1f), style = TvType.Body, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        ActionButton("Open", icon = PlayIcon) { onLaunch(app) }
                        ActionButton("Show on Home", Modifier.focusRequester(restoreFocus[index]), icon = HomeIcon) {
                            restoredIndex = index
                            onRestore(app)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherLocationDialog(location: String, onSave: (WeatherPlace) -> Unit, onDismiss: () -> Unit) {
    var value by remember(location) { mutableStateOf(location) }
    var selected by remember { mutableStateOf<WeatherPlace?>(null) }
    var suggestions by remember { mutableStateOf(emptyList<WeatherPlace>()) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val online = LocalInternet.current
    val isForeground = LocalForeground.current
    val field = remember { FocusRequester() }
    val confirm = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(selected) {
        if (selected != null) {
            keyboard?.hide()
            delay(80)
            confirm.requestFocus()
        }
    }
    LaunchedEffect(value, online, isForeground) {
        suggestions = emptyList()
        loading = false
        failed = false
        if (!online || !isForeground) return@LaunchedEffect
        if (value == selected?.label || value.trim().length < 2) return@LaunchedEffect
        loading = true
        delay(300)
        WeatherRepository.locations(value).fold(
            onSuccess = { suggestions = it },
            onFailure = { failed = true },
        )
        loading = false
    }
    TvDialog(onDismiss, Modifier.fillMaxWidth(.86f).fillMaxHeight(.88f), deferFocus = true) { close ->
        val ready = LocalDialogReady.current
        LaunchedEffect(ready) { if (ready) { field.requestFocus(); keyboard?.show() } }
        Column(Modifier.padding(DialogPadding)) {
            DialogHeader("Weather location", "Search, choose, then confirm")
            Spacer(Modifier.height(GapLarge))
            TvTextField(value, { selected = null; suggestions = emptyList(); value = it.take(60) }, "City", Modifier.fillMaxWidth().focusRequester(field))
            Spacer(Modifier.height(Gap))
            Text(
                tr(when {
                    selected != null -> "Selected · ${selected?.label}"
                    !online -> "Waiting for internet"
                    loading -> "Searching…"
                    failed -> "Search unavailable · try again"
                    value.trim().length < 2 -> "Type at least two letters"
                    suggestions.isEmpty() -> "No locations found"
                    else -> "Choose the correct location"
                }),
                color = SecondaryText,
                style = TvType.Caption,
            )
            Spacer(Modifier.height(Gap))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                suggestions.take(5).forEach { place ->
                    ActionButton(place.label, Modifier.fillMaxWidth()) {
                        selected = place
                        value = place.label
                        focusManager.clearFocus()
                        keyboard?.hide()
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ActionButton("Cancel", icon = CloseIcon, onClick = close)
                selected?.let { place ->
                    Spacer(Modifier.width(Gap))
                    ActionButton("Use location", Modifier.focusRequester(confirm), icon = CheckIcon, role = ActionRole.Primary) { onSave(place) }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun SettingsDialog(
    section: Int,
    onSectionChange: (Int) -> Unit,
    updateStatus: UpdateStatus,
    onUpdate: () -> Unit,
    updateAvailable: Boolean,
    deviceStatsEnabled: Boolean,
    onDeviceStats: (Boolean) -> Unit,
    theaterEnabled: Boolean,
    idleMinutes: Int,
    focusLift: Boolean,
    showAppLabels: Boolean,
    moviesEnabled: Boolean,
    footballWidgetEnabled: Boolean,
    romanian: Boolean,
    weatherLocation: String,
    weatherCelsius: Boolean,
    use24HourClock: Boolean,
    hiddenAppCount: Int,
    onSearch: () -> Unit,
    onTheaterEnabled: (Boolean) -> Unit,
    onIdleMinutes: (Int) -> Unit,
    onFocusLift: (Boolean) -> Unit,
    onShowAppLabels: (Boolean) -> Unit,
    onMoviesEnabled: (Boolean) -> Unit,
    onNextWallpaper: () -> Unit,
    onFootballWidget: (Boolean) -> Unit,
    onWeatherLocation: () -> Unit,
    onWeatherCelsius: (Boolean) -> Unit,
    onClockFormat: (Boolean) -> Unit,
    onLanguage: (Boolean) -> Unit,
    onHiddenApps: () -> Unit,
    onSystemSettings: () -> Unit,
    onHomeSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val categoryFocus = remember { List(5) { FocusRequester() } }
    val contentFocus = remember { FocusRequester() }
    val titles = listOf("Home", "Apps", "Weather", "System", "Device")
    val context = LocalContext.current
    val homeSettingsWork = remember(context) { !context.homeSettingsAreStubbed() }
    val contentScroll = rememberScrollState()
    LaunchedEffect(section) { contentScroll.scrollTo(0) }
    CompositionLocalProvider(LocalBringIntoViewSpec provides RowBringIntoViewSpec) {
    TvDialog(onDismiss, Modifier.width(580.dp).fillMaxHeight(), alignment = Alignment.CenterEnd) { close ->
        val ready = LocalDialogReady.current
        LaunchedEffect(ready) { if (ready) categoryFocus[section].requestFocus() }
        Column(Modifier.padding(24.dp).focusRestorer(categoryFocus[section]).focusGroup()) {
            DialogHeader("Settings", when (section) {
                1 -> "Hold an app to move, rename or hide it"
                2 -> "Weather & time"
                0 -> if (moviesEnabled) titles[section] else "Daily wallpaper · Picsum"
                else -> titles[section]
            }, action = {
                ActionButton("Done", icon = CheckIcon, iconOnly = true, onClick = close)
            })
            Spacer(Modifier.height(20.dp))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.width(168.dp).verticalScroll(rememberScrollState()).padding(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    titles.forEachIndexed { index, title ->
                        ActionButton(title, Modifier.fillMaxWidth().focusRequester(categoryFocus[index])
                            .onFocusChanged { if (it.isFocused) onSectionChange(index) }
                            .focusProperties { right = contentFocus },
                            isSelected = section == index, role = ActionRole.Navigation,
                            icon = when (index) {
                                0 -> HomeIcon
                                1 -> AppsIcon
                                2 -> ImageVector.vectorResource(R.drawable.weather_sun)
                                3 -> SettingsIcon
                                else -> DisplayIcon
                            }) { onSectionChange(index) }
                    }
                }
                Column(Modifier.weight(1f).verticalScroll(contentScroll).padding(horizontal = 4.dp, vertical = 4.dp)
                    .focusProperties { left = categoryFocus[section] }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (section) {
                        0 -> {
                            SettingsRow("Home screen", Modifier.focusRequester(contentFocus), value = if (moviesEnabled) "Movies on" else "Apps only", navigation = false) { onMoviesEnabled(!moviesEnabled) }
                            SettingsRow("Search movies & TV", onClick = onSearch)
                            if (moviesEnabled) {
                                SettingsRow("Ambient trailers", checked = theaterEnabled) { onTheaterEnabled(!theaterEnabled) }
                                if (theaterEnabled) SettingsRow("Start after", value = "$idleMinutes min", navigation = false) { onIdleMinutes(nextTheaterIdleMinutes(idleMinutes)) }
                            } else {
                                SettingsRow("New wallpaper", navigation = false, onClick = onNextWallpaper)
                                SettingsRow("Football", checked = footballWidgetEnabled) { onFootballWidget(!footballWidgetEnabled) }
                            }
                        }
                        1 -> {
                            SettingsRow("Hidden apps", Modifier.focusRequester(contentFocus), value = hiddenAppCount.toString(), onClick = onHiddenApps)
                            SettingsRow("App labels", checked = showAppLabels) { onShowAppLabels(!showAppLabels) }
                            SettingsRow("Lifted focus", checked = focusLift) { onFocusLift(!focusLift) }
                        }
                        2 -> {
                            SettingsRow("Weather location", Modifier.focusRequester(contentFocus), value = weatherLocation, onClick = onWeatherLocation)
                            SettingsRow("Temperature", value = if (weatherCelsius) "°C" else "°F", navigation = false) { onWeatherCelsius(!weatherCelsius) }
                            SettingsRow("Clock", value = if (use24HourClock) "24 h" else "12 h", navigation = false) { onClockFormat(!use24HourClock) }
                        }
                        3 -> {
                            SettingsRow("Device settings", Modifier.focusRequester(contentFocus), subtitle = "Network, display, sound and Android system", onClick = onSystemSettings)
                            if (homeSettingsWork) SettingsRow("Default home", onClick = onHomeSettings)
                            SettingsRow("Language", value = if (romanian) "Română" else "English", navigation = false) { onLanguage(!romanian) }
                            val installReady = updateStatus.label == "Install update"
                            SettingsRow(
                                if (installReady) "Install update" else "Check for updates",
                                value = "v${BuildConfig.VERSION_NAME}",
                                subtitle = when {
                                    updateStatus.busy -> updateStatus.label
                                    updateStatus.message.isNotBlank() -> updateStatus.message
                                    updateAvailable -> "Update available"
                                    else -> null
                                },
                                navigation = false,
                            ) { if (!updateStatus.busy) onUpdate() }
                            Text(tr("Movies by TMDB · Availability by JustWatch · Weather by Open-Meteo · Inter typeface, SIL OFL"),
                                color = SecondaryText, style = TvType.Caption,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp))
                        }
                        4 -> DevicePanel {
                            SettingsRow("Show on Home", Modifier.focusRequester(contentFocus), subtitle = "CPU and free memory", checked = deviceStatsEnabled) { onDeviceStats(!deviceStatsEnabled) }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SearchDialog(
    visible: Boolean,
    suggestions: List<MediaItem>,
    onDismiss: () -> Unit,
    onSelect: (MediaItem) -> Unit,
) {
    val isForeground = LocalForeground.current
    val online = LocalInternet.current
    var completedQuery by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<MediaItem>()) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableStateOf(0) }
    val resultState = rememberLazyListState()
    var openedOnce by remember { mutableStateOf(false) }
    val inputRequester = remember { FocusRequester() }
    val resultRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    val voiceIntent = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Search movies and TV shows")
    }
    val voiceAvailable = remember { voiceIntent.resolveActivity(context.packageManager) != null }
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { query = it.take(80) }
        }
    }

    LaunchedEffect(query.trim(), retry, isForeground, online) {
        if (!isForeground) return@LaunchedEffect
        if (completedQuery == query.trim() && !failed) { loading = false; return@LaunchedEffect }
        resultState.scrollToItem(0)
        val term = query.trim()
        failed = false
        if (term.length < 2) {
            results = emptyList()
            completedQuery = null
            loading = false
            return@LaunchedEffect
        }
        if (!online) { loading = false; return@LaunchedEffect }
        loading = true
        delay(350)
        CatalogRepository.searchResult(term).fold(
            onSuccess = { results = it; completedQuery = term },
            onFailure = { results = emptyList(); failed = true },
        )
        loading = false
    }

    if (!visible) return
    val shown = if (query.trim().length < 2) suggestions else if (completedQuery == query.trim()) results else emptyList()
    TvDialog(onDismiss, Modifier.fillMaxWidth(.9f).fillMaxHeight(.78f), deferFocus = true) { close ->
        val ready = LocalDialogReady.current
        LaunchedEffect(ready) {
            if (ready) {
                if (openedOnce && shown.isNotEmpty() && !failed) {
                    resultRequester.requestFocus()
                } else {
                    inputRequester.requestFocus()
                    if (!openedOnce) keyboard?.show()
                }
                openedOnce = true
            }
        }
        Column(Modifier.padding(DialogPadding)) {
            DialogHeader(
                "Search",
                "Movies, series and animation",
                action = { ActionButton("Close", icon = CloseIcon, iconOnly = true, onClick = close) },
            )
            Spacer(Modifier.height(GapLarge))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Gap)) {
                TvTextField(
                    value = query,
                    onValueChange = { query = it.take(80) },
                    placeholder = "Type a title…",
                    imeAction = ImeAction.Search,
                    modifier = Modifier.weight(1f).focusRequester(inputRequester),
                )
                ActionButton("Clear", icon = CloseIcon, iconOnly = true, enabled = query.isNotEmpty()) {
                    query = ""
                    inputRequester.requestFocus()
                    keyboard?.show()
                }
                if (voiceAvailable) ActionButton("Voice") { voice.launch(voiceIntent) }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                tr(when {
                    query.trim().length == 1 -> "Type at least two letters"
                    query.isBlank() && suggestions.isEmpty() -> "Find your next movie"
                    query.isBlank() -> "Popular now"
                    !online && shown.isEmpty() -> "Waiting for internet"
                    failed -> "Search unavailable · try again"
                    loading -> "Finding suggestions…"
                    shown.isEmpty() -> "No matches"
                    else -> "Suggestions"
                }),
                color = Color.White,
                style = TvType.Headline,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(140.dp)) {
                if (shown.isNotEmpty() && !failed) PosterStrip(
                    shown, state = resultState, alwaysLabeled = true, modifier = Modifier.graphicsLayer { alpha = if (loading) .35f else 1f },
                    itemModifier = { if (it == resultState.firstVisibleItemIndex) Modifier.focusRequester(resultRequester) else Modifier },
                    onSelect = { if (!loading) { keyboard?.hide(); onSelect(it) } },
                )
                else if (loading) LoadingPosterRow()
                else Column(Modifier.align(Alignment.CenterStart), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr(if (!online) "Waiting for internet" else if (failed) "Check your connection and search again" else if (query.trim().length >= 2) "Try a different title" else "Search movies, series and animation"),
                    color = SecondaryText, style = TvType.Footnote)
                    if (failed) ActionButton("Retry", icon = RefreshIcon) { retry += 1 }
                }
            }
        }
    }
}

@Composable
private fun LauncherStage(
    item: MediaItem?,
    weather: WeatherNow?,
    weatherState: WeatherLoadState,
    use24HourClock: Boolean,
    modifier: Modifier = Modifier,
    heroBottom: Dp,
    heroContentVisible: Boolean = true,
    heroContentAlpha: () -> Float = { 1f },
    statusAlpha: () -> Float = { 1f },
    statusPaused: Boolean = false,
    heroAction: @Composable () -> Unit,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val ambient = rememberAmbientLight(item?.backdropUrl)
    var displayed by remember { mutableStateOf(item) }
    val reveal = remember { Animatable(1f) }
    LaunchedEffect(item) {
        if (displayed == item) return@LaunchedEffect
        reveal.snapTo(0f)
        displayed = item
        reveal.animateTo(1f, tween(TvMotion.HeroTextMillis, easing = TvMotion.Emphasized))
    }
    Box(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Background)
    ) {
        ArtworkBackdrop {
            CinematicArtwork(item?.backdropUrl)
            // The artwork dissolves into its own colour: dense behind the reading column and the apps,
            // clear across the upper right. The tint is read while drawing, so it never recomposes Home.
            Box(Modifier.fillMaxSize().drawBehind {
                val shade = ambient.value
                drawRect(Brush.verticalGradient(
                    0f to shade.copy(alpha = .34f),
                    .20f to shade.copy(alpha = 0f),
                    .45f to shade.copy(alpha = .04f),
                    .65f to shade.copy(alpha = .34f),
                    .85f to shade.copy(alpha = .74f),
                    1f to shade.copy(alpha = .92f),
                ))
                drawRect(Brush.horizontalGradient(
                    0f to shade.copy(alpha = .70f),
                    .20f to shade.copy(alpha = .56f),
                    .42f to shade.copy(alpha = .26f),
                    .64f to shade.copy(alpha = 0f),
                ))
            })
        }
        Column(
            Modifier.align(Alignment.BottomStart).width(490.dp).padding(start = ScreenMargin, bottom = heroBottom)
                .semantics { if (!heroContentVisible) hideFromAccessibility() }
                .graphicsLayer {
                    translationY = (1f - reveal.value) * 8.dp.toPx()
                    alpha = reveal.value * heroContentAlpha()
                },
        ) {
            val shownHero = displayed
            if (shownHero != null) key(mediaKey(shownHero)) {
                TitleArtwork(shownHero, TvType.Hero, logoWidth = 340.dp, logoHeight = 100.dp)
            } else Text(tr("Your apps, ready"), color = Color.White, style = TvType.Hero, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp))
            val comingSoon = displayed?.let { releaseLabel(it.releaseDate).takeIf { label -> label.startsWith("◷ COMING ") } }
            MetaLine(
                when {
                    shownHero == null -> emptyList()
                    comingSoon != null -> listOf(tr(comingSoon).removePrefix("◷ "))
                    else -> listOf(tr(mediaRating(shownHero)), shownHero.year, tr(primaryGenre(shownHero).orEmpty()))
                },
                Color.White.copy(alpha = .86f), TvType.Footnote.overArtwork().copy(fontWeight = FontWeight.Medium),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                displayed?.overview.orEmpty(),
                color = Color.White.copy(alpha = .88f),
                style = TvType.Footnote.overArtwork(),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(16.dp))
            heroAction()
        }
        HomeStatus(weather, weatherState, use24HourClock, Modifier.align(Alignment.TopEnd).padding(top = 28.dp, end = ScreenMargin).graphicsLayer { alpha = statusAlpha() }, paused = statusPaused)
        content()
    }
}

@Composable
internal fun rememberSystemTime(): java.time.ZonedDateTime {
    var time by remember { mutableStateOf(java.time.ZonedDateTime.now()) }
    val context = LocalContext.current
    val isForeground = LocalForeground.current
    DisposableEffect(context, isForeground) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                time = java.time.ZonedDateTime.now()
            }
        }
        if (isForeground) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            else context.registerReceiver(receiver, filter)
            time = java.time.ZonedDateTime.now()
        }
        onDispose {
            if (isForeground) context.unregisterReceiver(receiver)
        }
    }
    return time
}

internal fun formatHomeTime(time: LocalTime, use24HourClock: Boolean) =
    time.format(DateTimeFormatter.ofPattern(if (use24HourClock) "HH:mm" else "h:mm a"))

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun MediaRow(
    section: CatalogSection,
    onSelect: (MediaItem) -> Unit,
    listState: LazyListState,
    itemFocus: List<FocusRequester>,
    focusLift: Boolean,
    canFocus: Boolean = true,
    positionLabel: String? = null,
    onItemFocused: (Int) -> Unit,
) {
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin), verticalAlignment = Alignment.CenterVertically) {
            Text(tr(section.title), color = Color.White, style = TvType.Headline,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            positionLabel?.let { InfoBadge(it, SecondaryText) }
        }
        Spacer(Modifier.height(12.dp))
        CompositionLocalProvider(LocalBringIntoViewSpec provides rememberRowBringIntoView()) {
            PosterStrip(
                section.items,
                onSelect,
                state = listState,
                liftOnFocus = focusLift,
                modifier = Modifier.height(148.dp),
                itemWidth = 216.dp,
                itemHeight = 132.dp,
                contentPadding = PaddingValues(start = ScreenMargin, end = 72.dp, top = 8.dp, bottom = 8.dp),
                itemModifier = { index ->
                    Modifier.focusRequester(itemFocus[index]).focusProperties { this.canFocus = canFocus }.onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionLeft -> index == 0
                            Key.DirectionRight -> index == section.items.lastIndex
                            else -> false
                        }
                    }.onFocusChanged {
                        if (it.isFocused) onItemFocused(index)
                    }
                },
            )
        }
    }
}

@Composable
private fun PosterStrip(
    items: List<MediaItem>,
    onSelect: (MediaItem) -> Unit,
    state: LazyListState? = null,
    liftOnFocus: Boolean = true,
    alwaysLabeled: Boolean = false,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 8.dp, end = 28.dp, top = 8.dp, bottom = 8.dp),
    firstModifier: Modifier = Modifier,
    itemModifier: (Int) -> Modifier = { Modifier },
    itemWidth: androidx.compose.ui.unit.Dp = 196.dp,
    itemHeight: androidx.compose.ui.unit.Dp = 116.dp,
) {
    val rowState = state ?: rememberLazyListState()
    LazyRow(
        state = rowState,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.focusGroup(),
    ) {
        itemsIndexed(items, key = { _, item -> mediaKey(item) }, contentType = { _, _ -> "poster" }) { index, item ->
            PosterCard(
                item,
                onSelect,
                liftOnFocus,
                (if (index == 0) firstModifier else Modifier).then(itemModifier(index)),
                itemWidth,
                itemHeight,
                alwaysLabeled,
            )
        }
    }
}

@Composable
private fun PosterCard(
    item: MediaItem,
    onSelect: (MediaItem) -> Unit,
    liftOnFocus: Boolean,
    modifier: Modifier = Modifier,
    width: androidx.compose.ui.unit.Dp = 196.dp,
    height: androidx.compose.ui.unit.Dp = 116.dp,
    alwaysLabeled: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val retainArtwork = with(LocalDensity.current) { retainBackdrop(width.roundToPx(), height.roundToPx()) }
    val rim = animateColorAsState(if (focused) Color.White else Color.Transparent, tween(180), label = "Poster focus edge")
    // Resting artwork stays clean; title and scrim fade in with focus, composed only while needed.
    val label = animateFloatAsState(if (focused || alwaysLabeled) 1f else 0f, tween(TvMotion.LabelMillis), label = "Poster label")
    val labelComposed by remember { derivedStateOf { label.value > 0f } }
    Card(
        onClick = { onSelect(item) },
        modifier = modifier.width(width).height(height).tvFocusMotion(focused, pressed, liftOnFocus, corner = PosterCorner).zIndex(if (focused) 1f else 0f),
        shape = CardDefaults.shape(shape = PosterShape),
        colors = CardDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color.Transparent),
        scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        border = CardDefaults.border(border = Border.None, focusedBorder = Border.None, pressedBorder = Border.None),
        interactionSource = interaction,
    ) {
        Box(Modifier.fillMaxSize().tvFocusRim({ rim.value }, PosterShape).graphicsLayer {
            // Artwork, labels, and scrims stay still while the outer TV surface scales.
            compositingStrategy = if (retainArtwork) CompositingStrategy.Offscreen else CompositingStrategy.Auto
        }.background(Brush.linearGradient(listOf(ControlSurface, Background)))) {
            val artwork = item.backdropUrl?.replace("/w1280/", "/w780/") ?: item.posterUrl
            if (artwork != null) AsyncImage(
                artworkModel(artwork), item.title, Modifier.fillMaxSize(),
                error = painterResource(R.drawable.reelora_mark), contentScale = ContentScale.Crop,
            )
            else Image(painterResource(R.drawable.reelora_mark), null, Modifier.size(52.dp).align(Alignment.Center))
            cardReleaseLabel(item.releaseDate)?.let { InfoBadge(it, WarmAccent, Modifier.align(Alignment.TopStart).padding(7.dp)) }
            if (labelComposed) Box(Modifier.fillMaxSize().graphicsLayer { alpha = label.value }) {
                Box(Modifier.fillMaxWidth().height(82.dp).align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Background.copy(alpha = .94f)))))
                Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(item.title, color = Color.White, style = TvType.Footnote, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    MetaLine(listOfNotNull(item.year, primaryGenre(item)?.let { tr(it) }, tr(mediaRating(item))), SecondaryText, TvType.Caption)
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun DetailsDialog(
    item: MediaItem,
    similar: List<MediaItem>,
    onDismiss: () -> Unit,
    onSelect: (MediaItem) -> Unit,
    onPlayTrailer: (Trailer) -> Unit,
) {
    val isForeground = LocalForeground.current
    val requester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val actorRowRequester = remember { FocusRequester() }
    val similarRowRequester = remember { FocusRequester() }
    var details by remember(mediaKey(item)) { mutableStateOf<MediaDetails?>(null) }
    var detailsLoaded by remember(mediaKey(item)) { mutableStateOf(false) }
    val online = LocalInternet.current
    var selectedActor by remember(mediaKey(item)) { mutableStateOf<CastMember?>(null) }
    var actorTitles by remember(mediaKey(item), selectedActor?.id) { mutableStateOf<List<MediaItem>?>(null) }
    var actorLoading by remember(mediaKey(item)) { mutableStateOf(false) }
    val context = LocalContext.current
    val artwork = remember(context, item.backdropUrl) { item.backdropUrl?.let { ImageRequest.Builder(context).data(it).crossfade(120).build() } }
    val moreLike = details?.similar?.ifEmpty { similar } ?: similar
    val restoreTop: () -> Unit = {
        if (listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0) scope.launch { listState.animateScrollToItem(0) }
    }
    var backFocused by remember(mediaKey(item)) { mutableStateOf(false) }
    TvDialog(onDismiss, Modifier.fillMaxSize(), surface = null, fullBleed = true) { close ->
        val ready = LocalDialogReady.current
        val trailer = details?.trailer
        LaunchedEffect(ready, mediaKey(item)) {
            if (ready) {
                listState.scrollToItem(0)
                withFrameNanos { }
                requester.requestFocus()
            }
        }
        // A trailer that arrives after opening becomes the primary action, unless focus moved on.
        LaunchedEffect(trailer) {
            if (ready && trailer != null && backFocused) {
                withFrameNanos { }
                requester.requestFocus()
            }
        }
        Box(Modifier.fillMaxSize()) {
          ArtworkBackdrop {
           Box(Modifier.fillMaxSize().background(Background))
           artwork?.let {
              AsyncImage(
                  model = it,
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
              )
           }
           // Darken only where text sits; the rest of the artwork stays vivid.
           Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
               0f to Background.copy(alpha = .88f), .55f to Background.copy(alpha = .38f), 1f to Color.Transparent,
           )))
           Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
               0f to Color.Transparent, .42f to Color.Transparent, 1f to Background.copy(alpha = .95f),
           )))
          }
          // Dims the artwork as the rows below scroll in; read during draw so scrolling never recomposes.
          Box(Modifier.fillMaxSize().graphicsLayer {
              alpha = if (listState.firstVisibleItemIndex > 0) 1f
                  else (listState.firstVisibleItemScrollOffset / 360f).coerceIn(0f, 1f)
          }.background(Background.copy(alpha = .8f)))
          // TV's default spec pivots focus to a third of the screen, which pushed the title off-screen.
          CompositionLocalProvider(LocalBringIntoViewSpec provides MinimalBringIntoView) {
          LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            item(key = "hero") {
                Column(
                    Modifier.fillParentMaxHeight(.96f).fillMaxWidth().padding(horizontal = ScreenMargin),
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    TitleArtwork(item, TvType.Display, logoWidth = 420.dp, logoHeight = 116.dp)
                    Spacer(Modifier.height(12.dp))
                    MetaLine(
                        listOf(item.year, details?.genres.orEmpty(), details?.runtime.orEmpty(), tr(mediaRating(item))),
                        Color.White.copy(alpha = .78f), TvType.Body.copy(fontWeight = FontWeight.Medium),
                        Modifier.heightIn(min = 24.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(item.overview, Modifier.widthIn(max = 660.dp), color = Color.White.copy(alpha = .86f),
                        style = TvType.Body, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.heightIn(min = 30.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        // "Released" is implied by a rating; only upcoming or fresh dates earn a badge.
                        val release = releaseLabel(item.releaseDate)
                        if (!release.startsWith("✓")) InfoBadge(release, if (release.startsWith("●")) Color(0xFF66D69A) else WarmAccent)
                        details?.availability?.let {
                            AvailabilityBadge(it)
                            Text(tr("via JustWatch"), color = SecondaryText, style = TvType.Caption)
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Row(Modifier.heightIn(min = 52.dp).focusGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        if (trailer != null) {
                            ActionButton("Play trailer", Modifier.focusRequester(requester), onFocused = restoreTop,
                                icon = PlayIcon, role = ActionRole.Primary) { onPlayTrailer(trailer) }
                        } else if (details == null) LoadingBlock(150.dp, 48.dp, 24.dp)
                        ActionButton(
                            "Back",
                            modifier = (if (trailer == null) Modifier.focusRequester(requester) else Modifier)
                                .onFocusChanged { backFocused = it.isFocused },
                            onFocused = restoreTop,
                            icon = BackIcon,
                            iconOnly = true,
                            onClick = close,
                        )
                    }
                }
            }
            item { Column {
                Text(tr("Cast"), Modifier.padding(start = ScreenMargin), color = Color.White, style = TvType.Headline, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.heightIn(min = with(LocalDensity.current) { 90.dp + 44.sp.toDp() })) { CastRow(
                    details?.cast,
                    selectedActor,
                    onDown = {
                        val hasActorTitles = selectedActor != null && actorTitles?.isNotEmpty() == true
                        val target = if (hasActorTitles) actorRowRequester else similarRowRequester
                        if (hasActorTitles || moreLike.isNotEmpty()) scope.launch {
                            listState.scrollToItem(if (selectedActor != null && !hasActorTitles) 3 else 2)
                            withFrameNanos { }
                            target.requestFocus()
                        }
                    },
                    onSelect = { selectedActor = if (selectedActor?.id == it.id) null else it },
                ) }
            } }
            selectedActor?.let { actor ->
                val titles = actorTitles
                item(key = "actor-credits") { Column {
                    Text(tr("${actor.name} · Movies & TV${if (actorLoading && titles != null) " · Updating…" else ""}"), Modifier.padding(start = ScreenMargin), color = Color.White, style = TvType.Headline, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    when {
                        titles == null -> LoadingPosterRow()
                        titles.isEmpty() -> Text(tr("No other titles found"), Modifier.padding(start = ScreenMargin), color = SecondaryText, style = TvType.Footnote)
                        else -> PosterStrip(titles, onSelect, contentPadding = DetailsRowPadding, firstModifier = Modifier.focusRequester(actorRowRequester))
                    }
                } }
            }
            item { Column {
                Text(tr("More like this"), Modifier.padding(start = ScreenMargin), color = Color.White, style = TvType.Headline, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                PosterStrip(moreLike, onSelect, contentPadding = DetailsRowPadding, firstModifier = Modifier.focusRequester(similarRowRequester))
            } }
          }
          }
         }
    }
    LaunchedEffect(mediaKey(item), isForeground, online) {
        if (!isForeground || detailsLoaded) return@LaunchedEffect
        if (!online) {
            if (details == null) details = MediaDetails("", "", emptyList(), emptyList(), null, null, emptyList())
            return@LaunchedEffect
        }
        // A brief network blip must not leave the page without cast, trailer, or availability.
        var wait = 3_000L
        while (true) {
            val loaded = CatalogRepository.detailsOrNull(item)
            if (loaded != null) {
                details = loaded
                detailsLoaded = true
                break
            }
            if (details == null) details = MediaDetails("", "", emptyList(), emptyList(), null, null, emptyList())
            delay(wait)
            wait = (wait * 2).coerceAtMost(60_000L)
        }
    }
    LaunchedEffect(selectedActor?.id, isForeground) {
        if (!isForeground || actorTitles != null) return@LaunchedEffect
        selectedActor?.let { actor ->
            actorLoading = true
            actorTitles = null
            actorTitles = CatalogRepository.credits(actor.id).filterNot { it.id == item.id && it.mediaType == item.mediaType }
            actorLoading = false
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private val MinimalBringIntoView = object : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val margin = 48f
        return when {
            offset >= 0f && offset + size <= containerSize -> 0f
            offset < 0f || size > containerSize -> offset - margin
            else -> offset + size - containerSize + margin
        }.let { if (offset < 0f) minOf(it, 0f) else it }
    }
}

private val DetailsRowPadding = PaddingValues(start = ScreenMargin, end = ScreenMargin, top = 8.dp, bottom = 8.dp)
// Cast cards are wider than their portraits; this lands the first portrait on the margin.
private val CastRowPadding = PaddingValues(start = ScreenMargin - 19.dp, end = ScreenMargin, top = 8.dp, bottom = 8.dp)

@Composable
private fun AvailabilityBadge(availability: WatchAvailability) {
    val providers = availability.streaming.ifEmpty { availability.rentOrBuy }
    val streaming = availability.streaming.isNotEmpty()
    val color = when {
        streaming -> Color(0xFF66D69A)
        providers.isNotEmpty() -> Accent
        else -> Color.White.copy(alpha = .5f)
    }
    Row(
        Modifier
            .clip(ActionShape)
            .background(Background.copy(alpha = .88f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (streaming) Icon(PlayIcon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
        else if (providers.isNotEmpty()) Icon(PriceIcon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        providers.take(3).forEach { provider ->
            provider.logoUrl?.let { AsyncImage(artworkModel(it), provider.name, Modifier.size(20.dp).clip(RoundedCornerShape(5.dp))) }
        }
        Text(
            tr(when {
                streaming -> "Streaming"
                providers.isNotEmpty() -> "Rent or buy"
                else -> "No streaming listed"
            }),
            color = color,
            style = TvType.Caption,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun CastRow(
    cast: List<CastMember>?,
    selected: CastMember?,
    onDown: () -> Unit,
    onSelect: (CastMember) -> Unit,
) {
    if (cast == null) {
        LoadingCastRow()
        return
    }
    if (cast.isEmpty()) {
        Text(tr("Cast information unavailable"), color = SecondaryText, style = TvType.Footnote, modifier = Modifier.padding(start = ScreenMargin).height(98.dp))
        return
    }
    LazyRow(
        contentPadding = CastRowPadding,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.focusGroup(),
    ) {
        items(cast, key = { "${it.id}-${it.name}" }, contentType = { "cast" }) { person ->
            CastCard(person, person.id == selected?.id, onDown, onSelect)
        }
    }
}

@Composable
private fun CastCard(person: CastMember, selected: Boolean, onDown: () -> Unit, onSelect: (CastMember) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    Card(
        onClick = { onSelect(person) },
        modifier = Modifier.width(96.dp).tvFocusMotion(focused, pressed, lifted = true, shadow = false).zIndex(if (focused) 1f else 0f)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                    onDown()
                    true
                } else false
            },
        colors = CardDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color.Transparent),
        scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        border = CardDefaults.border(border = Border.None, focusedBorder = Border.None, pressedBorder = Border.None),
        interactionSource = interaction,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(58.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(ControlSurface, Surface)))
                    .border(if (focused) 3.dp else if (selected) 2.dp else 0.dp, if (focused) FocusSurface else WarmAccent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (person.profileUrl != null) AsyncImage(artworkModel(person.profileUrl), person.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Text(person.name.take(1), color = Color.White, style = TvType.Headline, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(5.dp))
            Text(person.name, color = if (selected) WarmAccent else Color.White, style = TvType.Caption, fontWeight = FontWeight.SemiBold, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(person.character, color = SecondaryText, style = TvType.Caption, minLines = 1, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}
