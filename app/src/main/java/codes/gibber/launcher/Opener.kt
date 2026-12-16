package codes.gibber.launcher

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The one place an app on the launcher is opened from: each kind its own way, and every launch counted
 * for Search's Used most. LauncherApp makes it and hands it down as [LocalOpener].
 */
class Opener(
    private val hub: () -> Unit,
    private val settings: () -> Unit,
    private val ideas: () -> Unit,
    private val gameMenu: (String) -> Unit,
    private val gameLive: (String) -> Unit,
    private val shortcut: (AppEntry) -> Unit,
    private val android: (AppEntry) -> Unit,
    private val counted: (AppEntry) -> Unit,
) {
    fun open(app: AppEntry) {
        counted(app)
        when (val kind = app.kind) {
            AppKind.Hub -> hub()
            AppKind.Settings -> settings()
            AppKind.Ideas -> ideas()
            is AppKind.GameMenu -> gameMenu(kind.id)
            is AppKind.GameLive -> gameLive(kind.id)
            AppKind.Shortcut -> shortcut(app)
            AppKind.Android -> android(app)
        }
    }
}

val LocalOpener = staticCompositionLocalOf<Opener> { error("LauncherApp provides the opener") }
