package com.duraojnr.auren.ui.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.staticCompositionLocalOf

/** Every screen the app can show. Each tab keeps its own stack of these. */
sealed interface Route {
    data object LibraryHome : Route
    data object Playlists : Route
    data object Artists : Route
    data object Albums : Route
    data object Songs : Route
    data class Artist(val name: String) : Route
    data class Album(val name: String) : Route
    data class Playlist(val id: Long) : Route
    data object DiscoverHome : Route
    data object SearchHome : Route
    data object Settings : Route

    /** Stable string form, used to save the stacks across process death and as state keys. */
    fun encode(): String = when (this) {
        LibraryHome -> "library"
        Playlists -> "playlists"
        Artists -> "artists"
        Albums -> "albums"
        Songs -> "songs"
        is Artist -> "artist:$name"
        is Album -> "album:$name"
        is Playlist -> "playlist:$id"
        DiscoverHome -> "discover"
        SearchHome -> "search"
        Settings -> "settings"
    }

    companion object {
        fun decode(value: String): Route {
            val kind = value.substringBefore(':')
            val arg = value.substringAfter(':', "")
            return when (kind) {
                "playlists" -> Playlists
                "artists" -> Artists
                "albums" -> Albums
                "songs" -> Songs
                "artist" -> Artist(arg)
                "album" -> Album(arg)
                "playlist" -> Playlist(arg.toLong())
                "discover" -> DiscoverHome
                "search" -> SearchHome
                "settings" -> Settings
                else -> LibraryHome
            }
        }
    }
}

/** The app's top-level sections (Apple Music organisation: Library, Browse, Search). */
enum class AppTab(val root: Route) {
    LIBRARY(Route.LibraryHome),
    DISCOVER(Route.DiscoverHome),
    SEARCH(Route.SearchHome),
}

/**
 * Navigation state for the whole app: the selected tab and one back stack
 * per tab, so switching tabs never loses your place inside another one
 * (iOS NavigationStack-per-tab behaviour).
 */
@Stable
class Navigator internal constructor(
    initialTab: AppTab,
    initialStacks: Map<AppTab, List<Route>>,
) {
    var tab by mutableStateOf(initialTab)
        private set

    private val stacks: Map<AppTab, SnapshotStateList<Route>> =
        AppTab.entries.associateWith { tab ->
            mutableStateListOf<Route>().apply { addAll(initialStacks[tab]?.takeIf { it.isNotEmpty() } ?: listOf(tab.root)) }
        }

    /** The current tab's stack; its last element is on screen. */
    val stack: List<Route> get() = stacks.getValue(tab)
    val current: Route get() = stack.last()
    val canPop: Boolean get() = stack.size > 1

    fun push(route: Route) {
        if (stacks.getValue(tab).lastOrNull() != route) stacks.getValue(tab).add(route)
    }

    fun pop(): Boolean {
        val s = stacks.getValue(tab)
        if (s.size <= 1) return false
        s.removeAt(s.lastIndex)
        return true
    }

    /** Tapping the tab you're already on pops back to its root, like iOS. */
    fun selectTab(target: AppTab) {
        if (target == tab) {
            val s = stacks.getValue(target)
            while (s.size > 1) s.removeAt(s.lastIndex)
        } else {
            tab = target
        }
    }

    internal fun snapshot(): List<String> =
        listOf(tab.name) + AppTab.entries.map { t -> stacks.getValue(t).joinToString("\u001F") { it.encode() } }

    companion object {
        val Saver: Saver<Navigator, List<String>> = Saver(
            save = { it.snapshot() },
            restore = { saved ->
                val tab = AppTab.valueOf(saved.first())
                val stacks = AppTab.entries.mapIndexed { i, t ->
                    t to saved[i + 1].split("\u001F").filter { it.isNotEmpty() }.map(Route::decode)
                }.toMap()
                Navigator(tab, stacks)
            },
        )

        fun initial() = Navigator(AppTab.LIBRARY, emptyMap())
    }
}

/** Screens push/pop without threading callbacks through every layer. */
val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No Navigator provided") }
