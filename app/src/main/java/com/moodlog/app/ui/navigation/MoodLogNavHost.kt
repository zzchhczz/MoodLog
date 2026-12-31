package com.moodlog.app.ui.navigation

import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.moodlog.app.R
import com.moodlog.app.ui.activities.ActivityScreen
import com.moodlog.app.ui.components.MoodBottomBar
import com.moodlog.app.ui.calendar.CalendarScreen
import com.moodlog.app.ui.calendar.PickItemScreen
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.ui.manage.*
import com.moodlog.app.ui.more.AboutScreen
import com.moodlog.app.ui.more.MoreScreen
import com.moodlog.app.ui.settings.*
import com.moodlog.app.ui.entries.EntriesScreen
import com.moodlog.app.ui.stats.StatsScreen
import com.moodlog.app.ui.mood.MoodPickScreen
import com.moodlog.app.ui.onboarding.OnboardingScreen
import java.time.LocalDate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moodlog.app.ui.sync.SyncIndicatorViewModel
import com.moodlog.app.ui.sync.SyncScreen
import com.moodlog.app.ui.extras.*
import com.moodlog.app.ui.components.*
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.CompositionLocalProvider

private fun NavController.navigateTab(route: String) = navigate(route) {
    popUpTo(Routes.ENTRIES) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MoodLogNavHost(startDestination: String) {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val syncing by hiltViewModel<SyncIndicatorViewModel>().running.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent, // фон темы рисуется в MainActivity (themedBackground)
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (route in Routes.TABS) MoodLogBar(route, nav)
        },
    ) { inner ->
        Box(Modifier.padding(inner)) {
        SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedScope provides this) {
        NavHost(nav, startDestination) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(onFinished = { nav.navigate(Routes.ENTRIES) { popUpTo(Routes.ONBOARDING) { inclusive = true } } })
            }
            composable(Routes.ENTRIES) { EntriesScreen(onEdit = { nav.navigate(Routes.mood(it)) }, onDayExtras = { nav.navigate(Routes.DAY_EXTRAS) }) }
            composable(Routes.STATS) { StatsScreen() }
            composable(Routes.CALENDAR) {
                CalendarScreen(onPickItem = { nav.navigate(Routes.PICK_ITEM) }, onDay = { nav.navigate(Routes.mood(it)) })
            }
            composable(Routes.PICK_ITEM) { PickItemScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.MORE) { MoreScreen(onNavigate = { nav.navigate(it) }) }
            composable(Routes.EDIT_MOODS) { MoodsEditScreen(onBack = { nav.popBackStack() }, onColors = { nav.navigate(Routes.EDIT_COLORS) }) }
            composable(Routes.EDIT_COLORS) { ColorsScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.EDIT_ACTIVITIES) { ActivitiesEditScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.TEMPLATES) { TemplatesScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.REMINDERS) { RemindersScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.FONT) { FontScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.THEMES) {
                ThemesScreen(
                    onBack = { nav.popBackStack() },
                    onOpenBackground = { nav.navigate(Routes.BACKGROUND) },
                    onOpenFont = { nav.navigate(Routes.FONT) },
                    onOpenDock = { nav.navigate(Routes.DOCK) },
                    onOpenColorMode = { nav.navigate(Routes.COLOR_MODE) },
                )
            }
            composable(Routes.DOCK) { DockScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.BACKGROUND) { BackgroundScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.COLOR_MODE) { ColorModeScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.PIN) { PinSettingsScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.SETTINGS) { SettingsScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.BACKUP) { BackupScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.EXPORT) { ExportScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.SYNC) { SyncScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.GOALS) { GoalsScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.REPORTS) { ReportsScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.IMPORTANT_DAYS) { ImportantDaysScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.GALLERY) { GalleryScreen(onBack = { nav.popBackStack() }, onOpenDay = { nav.navigate(Routes.mood(it)) }) }
            composable(Routes.ACHIEVEMENTS) { AchievementsScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.DAY_EXTRAS) { DayExtrasScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.BREATHING) { BreathingScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.ANALYTICS) { AnalyticsScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.QUICK_NOTES) { QuickNotesScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.ABOUT) { AboutScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.NOTE_EDITOR, enterTransition = { slideInVertically { it } }, popExitTransition = { slideOutVertically { it } }) {
                val initial = nav.previousBackStackEntry?.savedStateHandle?.get<String>("note_initial") ?: ""
                NoteEditorScreen(
                    initial = initial, onClose = { nav.popBackStack() },
                    onDone = { text -> nav.previousBackStackEntry?.savedStateHandle?.set("note_result", text); nav.popBackStack() },
                )
            }
            composable(
                Routes.MOOD,
                arguments = listOf(navArgument("epochDay") { type = NavType.LongType }),
                enterTransition = { slideInVertically { it } },
                popExitTransition = { slideOutVertically { it } },
            ) {
                CompositionLocalProvider(LocalAnimScope provides this) { MoodPickScreen(
                    onClose = { nav.popBackStack() },
                    onContinue = { day, moodId, minute -> nav.navigate(Routes.activities(day, moodId, minute)) },
                    onEditMoods = { nav.navigate(Routes.EDIT_MOODS) },
                ) }
            }
            composable(
                Routes.ACTIVITIES,
                arguments = listOf(
                    navArgument("epochDay") { type = NavType.LongType },
                    navArgument("moodId") { type = NavType.LongType },
                    navArgument("minute") { type = NavType.IntType },
                ),
            ) { entry ->
                val noteResult by entry.savedStateHandle.getStateFlow<String?>("note_result", null).collectAsStateWithLifecycle()
                CompositionLocalProvider(LocalAnimScope provides this) { ActivityScreen(
                    onBack = { nav.popBackStack() },
                    onSaved = { nav.popBackStack(Routes.MOOD, inclusive = true) },
                    onOpenNote = { t -> entry.savedStateHandle["note_initial"] = t; nav.navigate(Routes.NOTE_EDITOR) },
                    noteResult = noteResult,
                    onNoteConsumed = { entry.savedStateHandle["note_result"] = null },
                ) }
            }
        }
        }
        }
        CelebrationHost()
        if (syncing) LinearProgressIndicator(Modifier.fillMaxWidth().statusBarsPadding().height(3.dp).align(Alignment.TopCenter), color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun MoodLogBar(route: String?, nav: NavController) {
    val dock = hiltViewModel<com.moodlog.app.ui.AppViewModel>().settings.collectAsStateWithLifecycle().value?.dock ?: com.moodlog.app.domain.DockSettings()
    MoodBottomBar(route, dock = dock, onTab = { nav.navigateTab(it) }, onAdd = { nav.navigate(Routes.mood(LocalDate.now().toEpochDay())) }, onAddLong = { nav.navigate(Routes.QUICK_NOTES) })
}
