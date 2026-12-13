package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.NotificationDeepLink
import com.example.data.local.TaskEntity
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.NanaDayTheme
import com.example.ui.theme.ThemeDesignStyle
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import com.example.util.NanaStrings

object NanaRoutes {
    const val HOME = "home"
    const val PLANNER = "planner?mode={mode}"
    const val HABITS = "habits"
    const val PROFILE = "profile"

    const val JOURNAL = "journal"
    const val NOTES = "notes"
    const val GOALS = "goals"
    const val STATS = "stats"
    const val THEME_GALLERY = "theme_gallery"
    const val REMINDERS = "reminders"

    const val TASK_DETAIL = "task_detail/{taskId}"
    const val TASK_EDITOR = "task_editor?taskId={taskId}&dueEpoch={dueEpoch}"
    const val JOURNAL_EDITOR = "journal_editor?journalId={journalId}"
    const val NOTE_TEMPLATES = "note_templates"
    const val NOTE_EDITOR = "note_editor?noteId={noteId}&templateId={templateId}"
    const val HABIT_EDITOR = "habit_editor?habitId={habitId}"
    const val HABIT_DETAIL = "habit_detail/{habitId}"
    const val GOAL_EDITOR = "goal_editor?goalId={goalId}"

    fun planner(mode: Int = 0) = "planner?mode=$mode"
    fun taskDetail(taskId: Long) = "task_detail/$taskId"
    fun taskEditor(taskId: Long = -1L, dueEpoch: Long = -1L) =
        "task_editor?taskId=$taskId&dueEpoch=$dueEpoch"

    fun journalEditor(journalId: Long = -1L) = "journal_editor?journalId=$journalId"
    fun noteEditor(noteId: Long = -1L, templateId: String = "none") =
        "note_editor?noteId=$noteId&templateId=$templateId"
    fun habitEditor(habitId: Long = -1L) = "habit_editor?habitId=$habitId"
    fun habitDetail(habitId: Long) = "habit_detail/$habitId"
    fun goalEditor(goalId: Long = -1L) = "goal_editor?goalId=$goalId"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NanaDayApp(
    deepLink: NotificationDeepLink? = null,
    onConsumeDeepLink: () -> Unit = {},
    viewModel: NanaViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val confettiCount by viewModel.confettiTrigger.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val strings = remember(prefs.languageCode) { NanaStrings(prefs.languageCode == "ID") }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: NanaRoutes.HOME

    var selectedCalendarEpoch by remember { mutableStateOf(DateUtils.todayEpochDay()) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showExploreSheet by remember { mutableStateOf(false) }
    var showScheduleSheet by remember { mutableStateOf(false) }
    var scheduleSheetEpoch by remember { mutableStateOf(DateUtils.todayEpochDay()) }
    var showFocusSheet by remember { mutableStateOf(false) }
    var focusTargetTask by remember { mutableStateOf<TaskEntity?>(null) }

    val showBottomBar = currentRoute in setOf(
        NanaRoutes.HOME,
        NanaRoutes.PLANNER,
        NanaRoutes.HABITS,
        NanaRoutes.PROFILE,
        NanaRoutes.JOURNAL,
        NanaRoutes.NOTES,
        NanaRoutes.GOALS,
        NanaRoutes.STATS,
        NanaRoutes.THEME_GALLERY,
        NanaRoutes.REMINDERS
    )

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Handle deep links tapped from local alarm notifications
    LaunchedEffect(deepLink?.nonce) {
        val link = deepLink ?: return@LaunchedEffect
        when (link.sourceType) {
            "TASK" -> if (link.sourceId > 0L) {
                navController.navigate(NanaRoutes.taskDetail(link.sourceId))
            } else {
                navController.navigate(NanaRoutes.planner(1))
            }
            "SCHEDULE" -> navController.navigate(NanaRoutes.planner(0))
            "HABIT" -> if (link.sourceId > 0L) {
                navController.navigate(NanaRoutes.habitDetail(link.sourceId))
            } else {
                navController.navigate(NanaRoutes.HABITS)
            }
            else -> navController.navigate(NanaRoutes.REMINDERS)
        }
        onConsumeDeepLink()
    }

    // Ukuran teks pilihan pengguna (Pengaturan > Ukuran Teks), dikalikan dengan ukuran font sistem.
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, prefs.textScale) {
        val factor = when (prefs.textScale) {
            "LARGE" -> 1.15f
            "XLARGE" -> 1.3f
            else -> 1f
        }
        Density(baseDensity.density, (baseDensity.fontScale * factor).coerceAtMost(2f))
    }

    NanaDayTheme(
        themeId = prefs.selectedThemeId,
        customAccentHex = prefs.customAccentHex,
        darkModeSetting = prefs.darkModeSetting
    ) {
        CompositionLocalProvider(LocalNanaStrings provides strings, LocalDensity provides scaledDensity) {
            val palette = LocalNanaPalette.current

            fun navigateMainTab(route: String) {
                navController.navigate(route) {
                    popUpTo(NanaRoutes.HOME) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background)
            ) {
                val isWideScreen = maxWidth >= 600.dp

                ThemeMotifBackdrop(enabled = prefs.showDecorations)

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideScreen && showBottomBar) {
                        NavigationRail(
                            containerColor = palette.surface.copy(alpha = 0.94f),
                            modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            FloatingActionButton(
                                onClick = { showCreateSheet = true },
                                containerColor = palette.primary,
                                contentColor = Color.White,
                                modifier = Modifier.testTag("create_fab_rail")
                            ) {
                                NanaSvgIcon(kind = NanaIconKind.ADD, size = 24.dp, tint = Color.White)
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            listOf(
                                Triple(NanaRoutes.HOME, strings.t("Home", "Beranda"), NanaIconKind.HOME),
                                Triple(NanaRoutes.planner(0), "Planner", NanaIconKind.PLANNER),
                                Triple(NanaRoutes.HABITS, "Habits", NanaIconKind.HABITS),
                                Triple(NanaRoutes.PROFILE, strings.t("Profile", "Profil"), NanaIconKind.PROFILE)
                            ).forEach { (route, label, iconKind) ->
                                val isSelected = currentRoute == route ||
                                    (route.startsWith("planner") && currentRoute == NanaRoutes.PLANNER)
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = { navigateMainTab(route) },
                                    icon = {
                                        NanaSvgIcon(
                                            kind = iconKind,
                                            size = 24.dp,
                                            tint = if (isSelected) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            filled = isSelected
                                        )
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            if (!isWideScreen && showBottomBar) {
                                NanaBottomBar(
                                    currentRoute = currentRoute,
                                    onNavigateHome = { navigateMainTab(NanaRoutes.HOME) },
                                    onNavigatePlanner = { navigateMainTab(NanaRoutes.planner(0)) },
                                    onCreateClick = { showCreateSheet = true },
                                    onNavigateHabits = { navigateMainTab(NanaRoutes.HABITS) },
                                    onNavigateProfile = { navigateMainTab(NanaRoutes.PROFILE) }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = NanaRoutes.HOME,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 840.dp)
                                    .align(Alignment.TopCenter)
                            ) {
                                composable(NanaRoutes.HOME) {
                                    DashboardScreen(
                                        state = state,
                                        onNavigatePlanner = { mode -> navController.navigate(NanaRoutes.planner(mode)) },
                                        onNavigateHabits = { navigateMainTab(NanaRoutes.HABITS) },
                                        onNavigateJournal = { navController.navigate(NanaRoutes.JOURNAL) },
                                        onNavigateNotes = { navController.navigate(NanaRoutes.NOTES) },
                                        onNavigateGoals = { navController.navigate(NanaRoutes.GOALS) },
                                        onNavigateStats = { navController.navigate(NanaRoutes.STATS) },
                                        onNavigateThemes = { navController.navigate(NanaRoutes.THEME_GALLERY) },
                                        onOpenExplore = { showExploreSheet = true },
                                        onOpenReminders = { navController.navigate(NanaRoutes.REMINDERS) },
                                        onOpenCreateMenu = { showCreateSheet = true },
                                        onOpenTaskDetail = { task -> navController.navigate(NanaRoutes.taskDetail(task.id)) },
                                        onToggleTask = viewModel::toggleTaskComplete,
                                        onToggleSchedule = viewModel::toggleScheduleComplete,
                                        onToggleHabitToday = viewModel::toggleHabitToday,
                                        onQuickAddSchedule = {
                                            scheduleSheetEpoch = DateUtils.todayEpochDay()
                                            showScheduleSheet = true
                                        },
                                        onQuickAddTask = {
                                            navController.navigate(NanaRoutes.taskEditor(dueEpoch = DateUtils.todayEpochDay()))
                                        },
                                        onQuickAddNote = { navController.navigate(NanaRoutes.NOTE_TEMPLATES) },
                                        onOpenFocusTimer = { task ->
                                            focusTargetTask = task
                                            showFocusSheet = true
                                        },
                                        onRescheduleOverdueToToday = {
                                            viewModel.rescheduleOverdueTasksToToday(
                                                strings.t("Moved overdue tasks to today!", "Semua tugas tertunda dipindah ke hari ini ✨")
                                            )
                                        },
                                        onApplyRoutinePack = { packKey ->
                                            viewModel.applyStarterRoutinePack(packKey)
                                        }
                                    )
                                }

                                composable(
                                    route = NanaRoutes.PLANNER,
                                    arguments = listOf(
                                        navArgument("mode") { type = NavType.IntType; defaultValue = 0 }
                                    )
                                ) { backStack ->
                                    val initialMode = backStack.arguments?.getInt("mode") ?: 0
                                    PlannerHubScreen(
                                        tasks = state.tasks,
                                        schedules = state.schedules,
                                        habits = state.habits,
                                        habitLogs = state.habitLogs,
                                        lang = prefs.languageCode,
                                        selectedDateEpoch = selectedCalendarEpoch,
                                        initialMode = initialMode,
                                        onSelectDate = { selectedCalendarEpoch = it },
                                        onCreateTask = { d ->
                                            navController.navigate(NanaRoutes.taskEditor(dueEpoch = d))
                                        },
                                        onOpenTaskDetail = { t ->
                                            navController.navigate(NanaRoutes.taskDetail(t.id))
                                        },
                                        onToggleTask = viewModel::toggleTaskComplete,
                                        onUpdateTaskStatus = viewModel::updateTaskStatus,
                                        onToggleSubtask = viewModel::toggleSubtask,
                                        onRescheduleTomorrow = { t ->
                                            viewModel.rescheduleTaskTo(
                                                t,
                                                DateUtils.todayEpochDay() + 1L,
                                                strings.t("Moved to tomorrow!", "Tugas digeser ke besok ✨")
                                            )
                                        },
                                        onStartFocusTask = { t ->
                                            focusTargetTask = t
                                            showFocusSheet = true
                                        },
                                        onDeleteTask = viewModel::deleteTask,
                                        onSaveSchedule = { s ->
                                            viewModel.saveSchedule(s, strings.t("Schedule saved!", "Jadwal tersimpan!"))
                                        },
                                        onToggleScheduleComplete = viewModel::toggleScheduleComplete,
                                        onDeleteSchedule = viewModel::deleteSchedule,
                                        onToggleHabitDay = viewModel::toggleHabitToday,
                                        onFeedback = viewModel::showToast
                                    )
                                }

                                composable(NanaRoutes.HABITS) {
                                    HabitTrackerScreen(
                                        habits = state.habits,
                                        logs = state.habitLogs,
                                        lang = prefs.languageCode,
                                        onCreateHabit = { navController.navigate(NanaRoutes.habitEditor()) },
                                        onOpenHabitDetail = { h -> navController.navigate(NanaRoutes.habitDetail(h.id)) },
                                        onToggleHabitDay = viewModel::toggleHabitToday,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(NanaRoutes.PROFILE) {
                                    ProfileScreen(
                                        state = state,
                                        onUpdateName = viewModel::updateUserName,
                                        onUpdatePhoto = viewModel::updateProfilePhoto,
                                        onUpdateDarkMode = viewModel::updateDarkMode,
                                        onUpdateNotifications = viewModel::updateNotifications,
                                        onUpdateLanguage = viewModel::updateLanguage,
                                        onUpdateTextScale = viewModel::updateTextScale,
                                        onOpenThemeGallery = { navController.navigate(NanaRoutes.THEME_GALLERY) },
                                        onOpenJournal = { navController.navigate(NanaRoutes.JOURNAL) },
                                        onOpenHabits = { navigateMainTab(NanaRoutes.HABITS) },
                                        onOpenNotes = { navController.navigate(NanaRoutes.NOTES) },
                                        onOpenWeeklyMonthly = { navController.navigate(NanaRoutes.GOALS) },
                                        onOpenStats = { navController.navigate(NanaRoutes.STATS) },
                                        onOpenDailyPlanner = { navController.navigate(NanaRoutes.planner(0)) },
                                        onOpenReminders = { navController.navigate(NanaRoutes.REMINDERS) },
                                        onExportBackupJson = viewModel::exportBackupJson,
                                        onImportBackupJson = { json ->
                                            viewModel.importBackupJson(
                                                json,
                                                strings.t("Backup restored!", "Cadangan dipulihkan!"),
                                                strings.t("Restore failed", "Gagal memulihkan")
                                            )
                                        },
                                        onResetAllData = {
                                            viewModel.resetAllData(strings.t("All data reset.", "Semua data direset."))
                                        },
                                        onFeedback = viewModel::showToast
                                    )
                                }

                                composable(NanaRoutes.JOURNAL) {
                                    JournalScreen(
                                        journals = state.journals,
                                        lang = prefs.languageCode,
                                        onCreateJournal = { navController.navigate(NanaRoutes.journalEditor()) },
                                        onOpenJournal = { j -> navController.navigate(NanaRoutes.journalEditor(j.id)) },
                                        onDeleteJournal = viewModel::deleteJournal,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(NanaRoutes.NOTES) {
                                    NotesScreen(
                                        notes = state.notes,
                                        lang = prefs.languageCode,
                                        onCreateNote = { navController.navigate(NanaRoutes.NOTE_TEMPLATES) },
                                        onOpenNote = { n -> navController.navigate(NanaRoutes.noteEditor(n.id)) },
                                        onTogglePin = { n -> viewModel.saveNote(n.copy(isPinned = !n.isPinned)) },
                                        onToggleFavorite = viewModel::toggleNoteFavorite,
                                        onToggleArchive = viewModel::toggleNoteArchive,
                                        onDuplicateNote = viewModel::duplicateNote,
                                        onDeleteNote = viewModel::deleteNote,
                                        onBack = { navController.popBackStack() },
                                        onFeedback = viewModel::showToast
                                    )
                                }

                                composable(NanaRoutes.GOALS) {
                                    GoalsScreen(
                                        planGoals = state.planGoals,
                                        tasks = state.tasks,
                                        habits = state.habits,
                                        habitLogs = state.habitLogs,
                                        lang = prefs.languageCode,
                                        onCreateGoal = { navController.navigate(NanaRoutes.goalEditor()) },
                                        onEditGoal = { g -> navController.navigate(NanaRoutes.goalEditor(g.id)) },
                                        onSaveGoal = { g ->
                                            viewModel.savePlanGoal(g)
                                        },
                                        onDeleteGoal = viewModel::deletePlanGoal,
                                        onOpenTaskDetail = { t -> navController.navigate(NanaRoutes.taskDetail(t.id)) },
                                        onBack = { navController.popBackStack() },
                                        onFeedback = viewModel::showToast
                                    )
                                }

                                composable(NanaRoutes.STATS) {
                                    StatisticsScreen(
                                        state = state,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(NanaRoutes.THEME_GALLERY) {
                                    ThemeGalleryScreen(
                                        preferences = prefs,
                                        onSelectTheme = viewModel::updateTheme,
                                        onSelectCustomAccent = viewModel::updateCustomAccent,
                                        onUpdateDarkMode = viewModel::updateDarkMode,
                                        onUpdateShowDecorations = viewModel::updateShowDecorations,
                                        onExportTemplateJson = viewModel::exportThemeTemplateJson,
                                        onImportTemplateJson = { json ->
                                            viewModel.importThemeTemplateJson(
                                                json,
                                                strings.t("Theme template imported!", "Template tema berhasil diimpor!"),
                                                strings.t("Invalid theme template", "Template tema tidak valid")
                                            )
                                        },
                                        onBack = { navController.popBackStack() },
                                        onFeedback = viewModel::showToast
                                    )
                                }

                                composable(NanaRoutes.REMINDERS) {
                                    ReminderSettingsScreen(
                                        preferences = prefs,
                                        reminders = state.reminders,
                                        logs = state.reminderLogs,
                                        onToggleNotifications = viewModel::updateNotifications,
                                        onUpdateSound = viewModel::updateReminderSound,
                                        onSendTestNotification = viewModel::sendTestNotification,
                                        onToggleReminderActive = viewModel::toggleReminderActive,
                                        onSnoozeReminder = { r -> viewModel.snoozeReminder(r, 10) },
                                        onDeleteReminder = viewModel::deleteReminder,
                                        onClearLogs = viewModel::clearReminderLogs,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(
                                    route = NanaRoutes.TASK_DETAIL,
                                    arguments = listOf(navArgument("taskId") { type = NavType.LongType })
                                ) { backStack ->
                                    val taskId = backStack.arguments?.getLong("taskId") ?: -1L
                                    val task = state.tasks.find { it.id == taskId }
                                    val reminder = state.reminders.find { it.sourceType == "TASK" && it.sourceId == taskId }
                                    if (task != null) {
                                        TaskDetailScreen(
                                            task = task,
                                            reminder = reminder,
                                            lang = prefs.languageCode,
                                            onToggleComplete = viewModel::toggleTaskComplete,
                                            onUpdateStatus = viewModel::updateTaskStatus,
                                            onToggleSubtask = viewModel::toggleSubtask,
                                            onStartFocus = { t ->
                                                focusTargetTask = t
                                                showFocusSheet = true
                                            },
                                            onEdit = { navController.navigate(NanaRoutes.taskEditor(taskId = task.id)) },
                                            onDelete = viewModel::deleteTask,
                                            onOpenReminderSettings = { navController.navigate(NanaRoutes.REMINDERS) },
                                            onBack = { navController.popBackStack() }
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { navController.popBackStack() }
                                    }
                                }

                                composable(
                                    route = NanaRoutes.TASK_EDITOR,
                                    arguments = listOf(
                                        navArgument("taskId") { type = NavType.LongType; defaultValue = -1L },
                                        navArgument("dueEpoch") { type = NavType.LongType; defaultValue = -1L }
                                    )
                                ) { backStack ->
                                    val taskId = backStack.arguments?.getLong("taskId") ?: -1L
                                    val dueArg = backStack.arguments?.getLong("dueEpoch") ?: -1L
                                    val existing = state.tasks.find { it.id == taskId }
                                    TaskEditorScreen(
                                        existingTask = existing,
                                        defaultDueEpoch = if (dueArg > 0L) dueArg else null,
                                        lang = prefs.languageCode,
                                        onPickAndCopyPhoto = { uri, cb -> viewModel.savePickedPhotoToInternal(uri, "task", cb) },
                                        onSave = { task ->
                                            viewModel.saveTask(task, strings.t("Task saved!", "Tugas tersimpan!"))
                                        },
                                        onDelete = viewModel::deleteTask,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(
                                    route = NanaRoutes.JOURNAL_EDITOR,
                                    arguments = listOf(
                                        navArgument("journalId") { type = NavType.LongType; defaultValue = -1L }
                                    )
                                ) { backStack ->
                                    val journalId = backStack.arguments?.getLong("journalId") ?: -1L
                                    val existing = state.journals.find { it.id == journalId }
                                    JournalEditorScreen(
                                        existingJournal = existing,
                                        lang = prefs.languageCode,
                                        onPickAndCopyPhoto = { uri, cb -> viewModel.savePickedPhotoToInternal(uri, "journal", cb) },
                                        onSave = { entry, isDraft ->
                                            viewModel.saveJournal(
                                                entry,
                                                if (isDraft) strings.t("Saved to drafts", "Tersimpan ke draf")
                                                else strings.t("Journal entry published!", "Jurnal diterbitkan!")
                                            )
                                        },
                                        onDelete = viewModel::deleteJournal,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(NanaRoutes.NOTE_TEMPLATES) {
                                    NoteTemplateGalleryScreen(
                                        onPickTemplate = { id ->
                                            navController.navigate(NanaRoutes.noteEditor(templateId = id)) {
                                                popUpTo(NanaRoutes.NOTE_TEMPLATES) { inclusive = true }
                                            }
                                        },
                                        onBlank = {
                                            navController.navigate(NanaRoutes.noteEditor()) {
                                                popUpTo(NanaRoutes.NOTE_TEMPLATES) { inclusive = true }
                                            }
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(
                                    route = NanaRoutes.NOTE_EDITOR,
                                    arguments = listOf(
                                        navArgument("noteId") { type = NavType.LongType; defaultValue = -1L },
                                        navArgument("templateId") { type = NavType.StringType; defaultValue = "none" }
                                    )
                                ) { backStack ->
                                    val noteId = backStack.arguments?.getLong("noteId") ?: -1L
                                    val templateId = backStack.arguments?.getString("templateId") ?: "none"
                                    val existing = state.notes.find { it.id == noteId }
                                    NoteEditorScreen(
                                        existingNote = existing,
                                        template = if (noteId == -1L) NoteTemplates.find(templateId) else null,
                                        lang = prefs.languageCode,
                                        onAutosaveNote = viewModel::saveNoteAndReturnId,
                                        onDeleteNote = viewModel::deleteNote,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(
                                    route = NanaRoutes.HABIT_EDITOR,
                                    arguments = listOf(
                                        navArgument("habitId") { type = NavType.LongType; defaultValue = -1L }
                                    )
                                ) { backStack ->
                                    val habitId = backStack.arguments?.getLong("habitId") ?: -1L
                                    val existing = state.habits.find { it.id == habitId }
                                    HabitEditorScreen(
                                        existingHabit = existing,
                                        lang = prefs.languageCode,
                                        onSave = { habit ->
                                            viewModel.saveHabit(habit, strings.t("Habit saved!", "Kebiasaan tersimpan!"))
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(
                                    route = NanaRoutes.HABIT_DETAIL,
                                    arguments = listOf(navArgument("habitId") { type = NavType.LongType })
                                ) { backStack ->
                                    val habitId = backStack.arguments?.getLong("habitId") ?: -1L
                                    val habit = state.habits.find { it.id == habitId }
                                    if (habit != null) {
                                        HabitDetailScreen(
                                            habit = habit,
                                            logs = state.habitLogs,
                                            lang = prefs.languageCode,
                                            onToggleDay = viewModel::toggleHabitToday,
                                            onEdit = { navController.navigate(NanaRoutes.habitEditor(habit.id)) },
                                            onToggleArchive = { h ->
                                                viewModel.saveHabit(
                                                    h.copy(isArchived = !h.isArchived),
                                                    if (h.isArchived) strings.t("Habit restored", "Kebiasaan dipulihkan")
                                                    else strings.t("Habit archived", "Kebiasaan diarsipkan")
                                                )
                                            },
                                            onDelete = viewModel::deleteHabit,
                                            onBack = { navController.popBackStack() }
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { navController.popBackStack() }
                                    }
                                }

                                composable(
                                    route = NanaRoutes.GOAL_EDITOR,
                                    arguments = listOf(
                                        navArgument("goalId") { type = NavType.LongType; defaultValue = -1L }
                                    )
                                ) { backStack ->
                                    val goalId = backStack.arguments?.getLong("goalId") ?: -1L
                                    val existing = state.planGoals.find { it.id == goalId }
                                    GoalEditorScreen(
                                        existingGoal = existing,
                                        availableTasks = state.tasks,
                                        lang = prefs.languageCode,
                                        onPickAndCopyPhoto = { uri, cb -> viewModel.savePickedPhotoToInternal(uri, "goal", cb) },
                                        onSave = { goal ->
                                            viewModel.savePlanGoal(goal, "Goal tersimpan! 🎯")
                                        },
                                        onDelete = viewModel::deletePlanGoal,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }

                ConfettiOverlay(triggerCount = confettiCount)
            }

            if (showCreateSheet) {
                CreateActivitySheet(
                    onDismiss = { showCreateSheet = false },
                    onCreateTask = {
                        showCreateSheet = false
                        navController.navigate(NanaRoutes.taskEditor(dueEpoch = selectedCalendarEpoch))
                    },
                    onCreateSchedule = {
                        showCreateSheet = false
                        scheduleSheetEpoch = selectedCalendarEpoch
                        showScheduleSheet = true
                    },
                    onCreateHabit = {
                        showCreateSheet = false
                        navController.navigate(NanaRoutes.habitEditor())
                    },
                    onCreateJournal = {
                        showCreateSheet = false
                        navController.navigate(NanaRoutes.journalEditor())
                    },
                    onCreateNote = {
                        showCreateSheet = false
                        navController.navigate(NanaRoutes.NOTE_TEMPLATES)
                    },
                    onCreateGoal = {
                        showCreateSheet = false
                        navController.navigate(NanaRoutes.goalEditor())
                    }
                )
            }

            if (showExploreSheet) {
                ExploreSheet(
                    activeAlarmsCount = state.reminders.count { it.isActive },
                    onDismiss = { showExploreSheet = false },
                    onOpenJournal = { showExploreSheet = false; navController.navigate(NanaRoutes.JOURNAL) },
                    onOpenNotes = { showExploreSheet = false; navController.navigate(NanaRoutes.NOTES) },
                    onOpenGoals = { showExploreSheet = false; navController.navigate(NanaRoutes.GOALS) },
                    onOpenStats = { showExploreSheet = false; navController.navigate(NanaRoutes.STATS) },
                    onOpenThemes = { showExploreSheet = false; navController.navigate(NanaRoutes.THEME_GALLERY) },
                    onOpenReminders = { showExploreSheet = false; navController.navigate(NanaRoutes.REMINDERS) }
                )
            }

            if (showScheduleSheet) {
                ScheduleEditorSheet(
                    initial = null,
                    defaultEpochDay = scheduleSheetEpoch,
                    defaultStartHour = DateUtils.currentHour(),
                    existingSchedules = state.schedules,
                    lang = prefs.languageCode,
                    onDismiss = { showScheduleSheet = false },
                    onSave = { s ->
                        viewModel.saveSchedule(s, strings.t("Schedule saved!", "Jadwal tersimpan!"))
                    }
                )
            }

            if (showFocusSheet) {
                val today = DateUtils.todayEpochDay()
                val focusedToday = if (prefs.focusedEpochDay == today) prefs.focusedMinutesToday else 0
                FocusTimerSheet(
                    targetTask = focusTargetTask,
                    focusedMinutesToday = focusedToday,
                    onDismiss = {
                        showFocusSheet = false
                        focusTargetTask = null
                    },
                    onFinishSession = { mins, completeTask ->
                        viewModel.recordFocusSession(mins, completeTask)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExploreSheet(
    activeAlarmsCount: Int,
    onDismiss: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenReminders: () -> Unit
) {
    val palette = LocalNanaPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NunuMascot(mood = NunuMood.HAPPY, size = 48.dp)
                Column {
                    Text("Jelajahi NanaDay", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Buka ruang jurnal, catatan, impian & tema estetikmu", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ExploreShortcutTile(NanaIconKind.JOURNAL, "Journal", palette.tagPink, Modifier.weight(1f), onOpenJournal)
                ExploreShortcutTile(NanaIconKind.NOTES, "Notes", palette.tagCream, Modifier.weight(1f), onOpenNotes)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ExploreShortcutTile(NanaIconKind.GOALS, "Goals & Vision", palette.tagSage, Modifier.weight(1f), onOpenGoals)
                ExploreShortcutTile(NanaIconKind.INSIGHTS, "Insights", palette.tagBlue, Modifier.weight(1f), onOpenStats)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ExploreShortcutTile(NanaIconKind.THEME, "5 Tema Estetik", palette.tagLavender, Modifier.weight(1f), onOpenThemes)
                ExploreShortcutTile(NanaIconKind.BELL, "Alarm ($activeAlarmsCount)", palette.tagPeach, Modifier.weight(1f), onOpenReminders)
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun ExploreShortcutTile(
    iconKind: NanaIconKind,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalNanaPalette.current
    Surface(
        shape = palette.cardShape(),
        color = tint.copy(alpha = 0.34f),
        border = BorderStroke(1.dp, palette.outline),
        modifier = modifier
            .clip(palette.cardShape())
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NanaSvgIcon(kind = iconKind, size = 22.dp, tint = palette.onBackground)
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NanaBottomBar(
    currentRoute: String,
    onNavigateHome: () -> Unit,
    onNavigatePlanner: () -> Unit,
    onCreateClick: () -> Unit,
    onNavigateHabits: () -> Unit,
    onNavigateProfile: () -> Unit
) {
    val palette = LocalNanaPalette.current
    val strings = LocalNanaStrings.current
    val style = palette.designStyle

    val barShape = when (style) {
        ThemeDesignStyle.SOFT_MINIMALIST -> RoundedCornerShape(0.dp)
        ThemeDesignStyle.PASTEL_GLASS -> RoundedCornerShape(28.dp)
        ThemeDesignStyle.COZY_JOURNAL -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ThemeDesignStyle.MIDNIGHT_FOCUS -> RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        ThemeDesignStyle.KAWAII_DREAM -> RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    }
    val outerPadding = if (style == ThemeDesignStyle.PASTEL_GLASS) {
        PaddingValues(horizontal = 14.dp, vertical = 6.dp)
    } else {
        PaddingValues(0.dp)
    }
    val barBg = when (style) {
        ThemeDesignStyle.PASTEL_GLASS -> palette.surface.copy(alpha = 0.86f)
        ThemeDesignStyle.MIDNIGHT_FOCUS -> palette.surface
        else -> palette.surface.copy(alpha = 0.96f)
    }

    Surface(
        color = barBg,
        tonalElevation = if (style == ThemeDesignStyle.SOFT_MINIMALIST) 0.dp else 6.dp,
        shadowElevation = if (style == ThemeDesignStyle.SOFT_MINIMALIST) 0.dp else 10.dp,
        shape = barShape,
        border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(outerPadding)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavTab(
                selected = currentRoute == NanaRoutes.HOME,
                iconKind = NanaIconKind.HOME,
                label = strings.t("Home", "Beranda"),
                tag = "nav_home",
                onClick = onNavigateHome
            )
            BottomNavTab(
                selected = currentRoute == NanaRoutes.PLANNER,
                iconKind = NanaIconKind.PLANNER,
                label = strings.t("Planner", "Planner"),
                tag = "nav_planner",
                onClick = onNavigatePlanner
            )
            // Center Create Button styled per ThemeDesignStyle
            val centerShape = when (style) {
                ThemeDesignStyle.SOFT_MINIMALIST -> RoundedCornerShape(14.dp)
                ThemeDesignStyle.COZY_JOURNAL -> RoundedCornerShape(18.dp)
                ThemeDesignStyle.MIDNIGHT_FOCUS -> RoundedCornerShape(18.dp)
                else -> CircleShape
            }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .shadow(if (style == ThemeDesignStyle.MIDNIGHT_FOCUS) 8.dp else 4.dp, centerShape)
                    .clip(centerShape)
                    .background(
                        Brush.linearGradient(
                            listOf(palette.primary, palette.secondary.copy(alpha = 0.85f))
                        )
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.65f), centerShape)
                    .clickable(onClick = onCreateClick)
                    .testTag("nav_create"),
                contentAlignment = Alignment.Center
            ) {
                NanaSvgIcon(
                    kind = NanaIconKind.ADD,
                    size = 28.dp,
                    tint = Color.White
                )
            }
            BottomNavTab(
                selected = currentRoute == NanaRoutes.HABITS,
                iconKind = NanaIconKind.HABITS,
                label = strings.t("Habits", "Habit"),
                tag = "nav_habits",
                onClick = onNavigateHabits
            )
            BottomNavTab(
                selected = currentRoute == NanaRoutes.PROFILE,
                iconKind = NanaIconKind.PROFILE,
                label = strings.t("Profile", "Profil"),
                tag = "nav_profile",
                onClick = onNavigateProfile
            )
        }
    }
}

@Composable
private fun BottomNavTab(
    selected: Boolean,
    iconKind: NanaIconKind,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    val palette = LocalNanaPalette.current
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NanaSvgIcon(
            kind = iconKind,
            size = 24.dp,
            tint = if (selected) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            filled = selected
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
