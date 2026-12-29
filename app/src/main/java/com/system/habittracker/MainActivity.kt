
package com.system.habittracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ----------------------------------------------------
// SYSTEM 4.4
// ----------------------------------------------------

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SystemApp()
        }
    }
}

// ----------------------------------------------------
// DATA MODELS
// ----------------------------------------------------

data class SystemTask(
    val id: Long,
    val title: String,
    val detail: String,
    val done: Boolean = false
)

data class SystemHabit(
    val id: Long,
    val title: String,
    val color: Long,
    val checks: Set<String> = emptySet()
)

data class SystemNote(
    val id: Long,
    val title: String,
    val content: String,
    val pinned: Boolean = false
)

// ----------------------------------------------------
// COLOUR PALETTES
// ----------------------------------------------------

data class SystemPalette(
    val name: String,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val accent: Color,
    val secondary: Color,
    val text: Color,
    val muted: Color
)

val palettes = listOf(
    SystemPalette(
        "Sage & Cream",
        Color(0xFFEDE8DC),
        Color(0xFFF8F5ED),
        Color(0xFFDEDCCF),
        Color(0xFFA5B99A),
        Color(0xFF829AAB),
        Color(0xFF26352F),
        Color(0xFF777D72)
    ),
    SystemPalette(
        "Lavender Mist",
        Color(0xFFF0EDF5),
        Color(0xFFFAF8FC),
        Color(0xFFE2DCEB),
        Color(0xFFB9A9D5),
        Color(0xFFD6BFD0),
        Color(0xFF292638),
        Color(0xFF817A8C)
    ),
    SystemPalette(
        "Mocha & Sand",
        Color(0xFFF1E7D8),
        Color(0xFFFAF5ED),
        Color(0xFFE3D6C6),
        Color(0xFFB79B7D),
        Color(0xFF8E9A83),
        Color(0xFF332820),
        Color(0xFF82776C)
    ),
    SystemPalette(
        "Ocean Blue",
        Color(0xFFE8EFF2),
        Color(0xFFF7FAFB),
        Color(0xFFD6E2E8),
        Color(0xFF8EAFBF),
        Color(0xFFB5C9D4),
        Color(0xFF1E2C38),
        Color(0xFF71818B)
    ),
    SystemPalette(
        "Rose & Dust",
        Color(0xFFF3E9E8),
        Color(0xFFFCF7F7),
        Color(0xFFE8D9DA),
        Color(0xFFC99DA5),
        Color(0xFFD9B9AD),
        Color(0xFF382A30),
        Color(0xFF89777D)
    ),
    SystemPalette(
        "Forest & Moss",
        Color(0xFFE8EBDD),
        Color(0xFFF6F8F0),
        Color(0xFFD9DFCD),
        Color(0xFF8FA58A),
        Color(0xFFB5B18B),
        Color(0xFF202E27),
        Color(0xFF737D70)
    ),
    SystemPalette(
        "Monochrome",
        Color(0xFFF0F0EE),
        Color(0xFFFAFAF9),
        Color(0xFFDDDDDA),
        Color(0xFF777777),
        Color(0xFFBDBDBD),
        Color(0xFF202020),
        Color(0xFF777777)
    ),
    SystemPalette(
        "Midnight Neon",
        Color(0xFFE9EAF2),
        Color(0xFFF7F7FC),
        Color(0xFFDADCE8),
        Color(0xFFA99AFF),
        Color(0xFF7DCFC5),
        Color(0xFF20202D),
        Color(0xFF77788C)
    ),
    SystemPalette(
        "Terracotta",
        Color(0xFFF1E5D9),
        Color(0xFFFAF5EF),
        Color(0xFFE7D5C6),
        Color(0xFFC47F62),
        Color(0xFFD7A58B),
        Color(0xFF382820),
        Color(0xFF88776B)
    ),
    SystemPalette(
        "Olive Luxury",
        Color(0xFFEEEBDD),
        Color(0xFFF9F7EF),
        Color(0xFFDFDCCB),
        Color(0xFFA3A078),
        Color(0xFFC5B88D),
        Color(0xFF292B20),
        Color(0xFF777765)
    ),
    SystemPalette(
        "Powder Blue",
        Color(0xFFEDF2F7),
        Color(0xFFF9FBFD),
        Color(0xFFDCE6EF),
        Color(0xFFA8C3DD),
        Color(0xFFC8D9E9),
        Color(0xFF25313D),
        Color(0xFF758493)
    ),
    SystemPalette(
        "Emerald",
        Color(0xFFE7EEE9),
        Color(0xFFF7FAF8),
        Color(0xFFD5E3DA),
        Color(0xFF6EAA91),
        Color(0xFFA5C6B4),
        Color(0xFF192C27),
        Color(0xFF70867C)
    )
)

data class AppColors(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val accent: Color,
    val secondary: Color,
    val text: Color,
    val muted: Color
)

fun paletteColors(p: SystemPalette, dark: Boolean): AppColors {
    return if (dark) {
        AppColors(
            Color(0xFF171916),
            Color(0xFF242721),
            Color(0xFF30352D),
            p.accent,
            p.secondary,
            Color(0xFFF1F0E9),
            Color(0xFFA5A69C)
        )
    } else {
        AppColors(
            p.background,
            p.surface,
            p.surfaceAlt,
            p.accent,
            p.secondary,
            p.text,
            p.muted
        )
    }
}

// ----------------------------------------------------
// LOCAL STORAGE
// ----------------------------------------------------

private const val PREFS = "system_44_storage"

fun saveData(
    context: android.content.Context,
    tasks: List<SystemTask>,
    habits: List<SystemHabit>,
    notes: List<SystemNote>,
    palette: Int,
    dark: Boolean
) {
    val taskArray = JSONArray()
    tasks.forEach {
        taskArray.put(
            JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("detail", it.detail)
                put("done", it.done)
            }
        )
    }

    val habitArray = JSONArray()
    habits.forEach {
        val checks = JSONArray()
        it.checks.forEach { date -> checks.put(date) }

        habitArray.put(
            JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("color", it.color)
                put("checks", checks)
            }
        )
    }

    val noteArray = JSONArray()
    notes.forEach {
        noteArray.put(
            JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("content", it.content)
                put("pinned", it.pinned)
            }
        )
    }

    context.getSharedPreferences(PREFS, 0)
        .edit()
        .putString("tasks", taskArray.toString())
        .putString("habits", habitArray.toString())
        .putString("notes", noteArray.toString())
        .putInt("palette", palette)
        .putBoolean("dark", dark)
        .apply()
}

fun loadTasks(context: android.content.Context): List<SystemTask> {
    return try {
        val raw = context.getSharedPreferences(PREFS, 0)
            .getString("tasks", "[]") ?: "[]"
        val array = JSONArray(raw)
        List(array.length()) { i ->
            val o = array.getJSONObject(i)
            SystemTask(
                o.getLong("id"),
                o.getString("title"),
                o.optString("detail"),
                o.optBoolean("done")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun loadHabits(context: android.content.Context): List<SystemHabit> {
    return try {
        val raw = context.getSharedPreferences(PREFS, 0)
            .getString("habits", "[]") ?: "[]"
        val array = JSONArray(raw)
        List(array.length()) { i ->
            val o = array.getJSONObject(i)
            val checksArray = o.optJSONArray("checks") ?: JSONArray()
            val checks = mutableSetOf<String>()
            for (j in 0 until checksArray.length()) {
                checks.add(checksArray.getString(j))
            }
            SystemHabit(
                o.getLong("id"),
                o.getString("title"),
                o.getLong("color"),
                checks
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun loadNotes(context: android.content.Context): List<SystemNote> {
    return try {
        val raw = context.getSharedPreferences(PREFS, 0)
            .getString("notes", "[]") ?: "[]"
        val array = JSONArray(raw)
        List(array.length()) { i ->
            val o = array.getJSONObject(i)
            SystemNote(
                o.getLong("id"),
                o.getString("title"),
                o.optString("content"),
                o.optBoolean("pinned")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

// ----------------------------------------------------
// MAIN APP
// ----------------------------------------------------

@Composable
fun SystemApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember {
        context.getSharedPreferences(PREFS, 0)
    }

    val tasks = remember {
        mutableStateListOf<SystemTask>().apply {
            addAll(loadTasks(context))
        }
    }

    val habits = remember {
        mutableStateListOf<SystemHabit>().apply {
            addAll(loadHabits(context))
        }
    }

    val notes = remember {
        mutableStateListOf<SystemNote>().apply {
            addAll(loadNotes(context))
        }
    }

    var paletteIndex by remember {
        mutableIntStateOf(
            prefs.getInt("palette", 0).coerceIn(0, palettes.lastIndex)
        )
    }

    var dark by remember {
        mutableStateOf(prefs.getBoolean("dark", false))
    }

    var page by remember { mutableStateOf("Today") }
    var showAddMenu by remember { mutableStateOf(false) }
    var showTaskEditor by remember { mutableStateOf(false) }
    var showHabitEditor by remember { mutableStateOf(false) }
    var showNoteEditor by remember { mutableStateOf(false) }

    var editingTask by remember { mutableStateOf<SystemTask?>(null) }
    var editingHabit by remember { mutableStateOf<SystemHabit?>(null) }
    var editingNote by remember { mutableStateOf<SystemNote?>(null) }

    val colors = paletteColors(palettes[paletteIndex], dark)

    fun save() {
        saveData(
            context,
            tasks.toList(),
            habits.toList(),
            notes.toList(),
            paletteIndex,
            dark
        )
    }

    BackHandler(enabled = page != "Today") {
        page = when (page) {
            "Habits", "Notes", "Settings" -> "More"
            else -> "Today"
        }
    }

    MaterialTheme(
        colorScheme = if (dark) darkColorScheme(
            background = colors.background,
            surface = colors.surface,
            primary = colors.accent,
            onBackground = colors.text,
            onSurface = colors.text
        ) else lightColorScheme(
            background = colors.background,
            surface = colors.surface,
            primary = colors.accent,
            onBackground = colors.text,
            onSurface = colors.text
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            AnimatedContent(
                targetState = page,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                },
                label = "system_page_transition"
            ) { target ->
                Box(Modifier.fillMaxSize()) {
                    when (target) {
                        "Today" -> TodayScreen(
                            tasks, habits, colors,
                            onAdd = {
                                editingTask = null
                                showTaskEditor = true
                            },
                            onToggle = { task ->
                                val index = tasks.indexOfFirst { it.id == task.id }
                                if (index >= 0) {
                                    tasks[index] = task.copy(done = !task.done)
                                    save()
                                }
                            },
                            onEdit = {
                                editingTask = it
                                showTaskEditor = true
                            },
                            onDelete = {
                                tasks.remove(it)
                                save()
                            }
                        )

                        "Calendar" -> CalendarScreen(
                            tasks, habits, colors
                        )

                        "Stats" -> StatsScreen(
                            tasks, habits, colors
                        )

                        "More" -> MoreScreen(
                            colors,
                            onHabits = { page = "Habits" },
                            onNotes = { page = "Notes" },
                            onSettings = { page = "Settings" }
                        )

                        "Habits" -> HabitsScreen(
                            habits, colors,
                            onAdd = {
                                editingHabit = null
                                showHabitEditor = true
                            },
                            onToggle = { habit ->
                                val today = todayDate()
                                val updated = habit.checks.toMutableSet()
                                if (today in updated) updated.remove(today)
                                else updated.add(today)

                                val index = habits.indexOfFirst {
                                    it.id == habit.id
                                }
                                if (index >= 0) {
                                    habits[index] = habit.copy(checks = updated)
                                    save()
                                }
                            },
                            onEdit = {
                                editingHabit = it
                                showHabitEditor = true
                            },
                            onDelete = {
                                habits.remove(it)
                                save()
                            }
                        )

                        "Notes" -> NotesScreen(
                            notes, colors,
                            onAdd = {
                                editingNote = null
                                showNoteEditor = true
                            },
                            onEdit = {
                                editingNote = it
                                showNoteEditor = true
                            },
                            onDelete = {
                                notes.remove(it)
                                save()
                            },
                            onPin = { note ->
                                val index = notes.indexOfFirst {
                                    it.id == note.id
                                }
                                if (index >= 0) {
                                    notes[index] = note.copy(
                                        pinned = !note.pinned
                                    )
                                    save()
                                }
                            }
                        )

                        "Settings" -> SettingsScreen(
                            paletteIndex,
                            dark,
                            colors,
                            onPalette = {
                                paletteIndex = it
                                save()
                            },
                            onDark = {
                                dark = it
                                save()
                            }
                        )
                    }
                }
            }

            if (page in listOf("Today", "Calendar", "Stats", "More")) {
                BottomDock(
                    page = page,
                    colors = colors,
                    onNavigate = { page = it },
                    onAdd = { showAddMenu = true }
                )
            }
        }

        if (showAddMenu) {
            AlertDialog(
                onDismissRequest = { showAddMenu = false },
                containerColor = colors.surface,
                title = {
                    Text("Create something", color = colors.text)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DialogChoice("Add task", Icons.Default.CheckCircle) {
                            showAddMenu = false
                            editingTask = null
                            showTaskEditor = true
                        }
                        DialogChoice("Add habit", Icons.Default.Loop) {
                            showAddMenu = false
                            editingHabit = null
                            showHabitEditor = true
                        }
                        DialogChoice("New note", Icons.Default.EditNote) {
                            showAddMenu = false
                            editingNote = null
                            showNoteEditor = true
                        }
                    }
                },
                confirmButton = {}
            )
        }

        if (showTaskEditor) {
            TaskEditor(
                colors = colors,
                existing = editingTask,
                onDismiss = { showTaskEditor = false },
                onSave = { title, detail ->
                    val old = editingTask
                    if (old == null) {
                        tasks.add(
                            SystemTask(
                                System.currentTimeMillis(),
                                title,
                                detail
                            )
                        )
                    } else {
                        val index = tasks.indexOfFirst { it.id == old.id }
                        if (index >= 0) {
                            tasks[index] = old.copy(
                                title = title,
                                detail = detail
                            )
                        }
                    }
                    save()
                    showTaskEditor = false
                }
            )
        }

        if (showHabitEditor) {
            HabitEditor(
                colors = colors,
                existing = editingHabit,
                onDismiss = { showHabitEditor = false },
                onSave = { title, color ->
                    val old = editingHabit
                    if (old == null) {
                        habits.add(
                            SystemHabit(
                                System.currentTimeMillis(),
                                title,
                                color
                            )
                        )
                    } else {
                        val index = habits.indexOfFirst { it.id == old.id }
                        if (index >= 0) {
                            habits[index] = old.copy(
                                title = title,
                                color = color
                            )
                        }
                    }
                    save()
                    showHabitEditor = false
                }
            )
        }

        if (showNoteEditor) {
            NoteEditor(
                colors = colors,
                existing = editingNote,
                onDismiss = { showNoteEditor = false },
                onSave = { title, content ->
                    val old = editingNote
                    if (old == null) {
                        notes.add(
                            SystemNote(
                                System.currentTimeMillis(),
                                title,
                                content
                            )
                        )
                    } else {
                        val index = notes.indexOfFirst { it.id == old.id }
                        if (index >= 0) {
                            notes[index] = old.copy(
                                title = title,
                                content = content
                            )
                        }
                    }
                    save()
                    showNoteEditor = false
                }
            )
        }
    }
}

// ----------------------------------------------------
// COMMON COMPONENTS
// ----------------------------------------------------

@Composable
fun PageTitle(
    title: String,
    subtitle: String,
    colors: AppColors
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            title,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = colors.text
        )
        Text(
            subtitle,
            fontSize = 13.sp,
            color = colors.muted
        )
    }
}

@Composable
fun SystemCard(
    colors: AppColors,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun DialogChoice(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null)
        Text(title, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun BottomDock(
    page: String,
    colors: AppColors,
    onNavigate: (String) -> Unit,
    onAdd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DockItem("Today", Icons.Default.Home, page == "Today", colors) {
            onNavigate("Today")
        }
        DockItem("Calendar", Icons.Default.CalendarMonth, page == "Calendar", colors) {
            onNavigate("Calendar")
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.accent)
                .clickable { onAdd() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = "Add",
                tint = colors.text,
                modifier = Modifier.size(25.dp)
            )
        }

        DockItem("Stats", Icons.Default.BarChart, page == "Stats", colors) {
            onNavigate("Stats")
        }
        DockItem("More", Icons.Default.Menu, page == "More", colors) {
            onNavigate("More")
        }
    }
}

@Composable
fun DockItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    colors: AppColors,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (selected) colors.accent else colors.muted,
            modifier = Modifier.size(21.dp)
        )
        Text(
            label,
            fontSize = 10.sp,
            color = if (selected) colors.text else colors.muted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

// ----------------------------------------------------
// TODAY
// ----------------------------------------------------

@Composable
fun TodayScreen(
    tasks: SnapshotStateList<SystemTask>,
    habits: SnapshotStateList<SystemHabit>,
    colors: AppColors,
    onAdd: () -> Unit,
    onToggle: (SystemTask) -> Unit,
    onEdit: (SystemTask) -> Unit,
    onDelete: (SystemTask) -> Unit
) {
    val completed = tasks.count { it.done }
    val total = tasks.size
    val progress = if (total == 0) 0f else completed.toFloat() / total

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        item {
            PageTitle(
                "Good day.",
                SimpleDateFormat(
                    "EEEE, dd MMMM",
                    Locale.getDefault()
                ).format(Date()).uppercase(),
                colors
            )
        }

        item {
            SystemCard(colors, Modifier.fillMaxWidth()) {
                Text(
                    "TODAY'S PROGRESS",
                    fontSize = 11.sp,
                    color = colors.muted,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        "$completed",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.text
                    )
                    Text(
                        "/ $total tasks completed",
                        color = colors.muted,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceAlt)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(colors.accent)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Today's tasks",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text
                )
                TextButton(onClick = onAdd) {
                    Text("+ Add task", color = colors.accent)
                }
            }
        }

        if (tasks.isEmpty()) {
            item {
                EmptyState(
                    "Nothing planned yet",
                    "Add a task to start organising your day.",
                    colors
                )
            }
        }

        items(tasks, key = { it.id }) { task ->
            TaskRow(
                task,
                colors,
                onToggle,
                onEdit,
                onDelete
            )
        }

        item {
            Text(
                "Habit overview",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text
            )
        }

        if (habits.isEmpty()) {
            item {
                Text(
                    "Your habits will appear here.",
                    color = colors.muted
                )
            }
        }

        items(habits, key = { it.id }) { habit ->
            val done = todayDate() in habit.checks
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface)
                    .padding(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(habit.color))
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    habit.title,
                    color = colors.text,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    if (done) Icons.Default.CheckCircle
                    else Icons.Default.RadioButtonUnchecked,
                    null,
                    tint = if (done) colors.accent else colors.muted
                )
            }
        }
    }
}

@Composable
fun TaskRow(
    task: SystemTask,
    colors: AppColors,
    onToggle: (SystemTask) -> Unit,
    onEdit: (SystemTask) -> Unit,
    onDelete: (SystemTask) -> Unit
) {
    var menu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = task.done,
            onCheckedChange = { onToggle(task) },
            colors = CheckboxDefaults.colors(
                checkedColor = colors.accent
            )
        )
        Column(Modifier.weight(1f)) {
            Text(
                task.title,
                color = colors.text,
                fontWeight = FontWeight.SemiBold
            )
            if (task.detail.isNotBlank()) {
                Text(
                    task.detail,
                    color = colors.muted,
                    fontSize = 12.sp
                )
            }
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Default.MoreVert, null, tint = colors.muted)
            }
            DropdownMenu(
                expanded = menu,
                onDismissRequest = { menu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Edit") },
                    onClick = {
                        menu = false
                        onEdit(task)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete") },
                    onClick = {
                        menu = false
                        onDelete(task)
                    }
                )
            }
        }
    }
}

// ----------------------------------------------------
// CALENDAR
// ----------------------------------------------------

@Composable
fun CalendarScreen(
    tasks: SnapshotStateList<SystemTask>,
    habits: SnapshotStateList<SystemHabit>,
    colors: AppColors
) {
    val today = todayDate()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PageTitle("Calendar", "Your activity at a glance", colors)
        }

        item {
            SystemCard(colors, Modifier.fillMaxWidth()) {
                Text(
                    SimpleDateFormat(
                        "MMMM yyyy",
                        Locale.getDefault()
                    ).format(Date()),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text
                )
                Spacer(Modifier.height(14.dp))
                val days = listOf("M", "T", "W", "T", "F", "S", "S")
                Row(Modifier.fillMaxWidth()) {
                    days.forEach {
                        Box(
                            Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(it, color = colors.muted)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                val dayNumber = SimpleDateFormat(
                    "d",
                    Locale.getDefault()
                ).format(Date()).toInt()

                val offset = (SimpleDateFormat(
                    "u",
                    Locale.getDefault()
                ).format(Date()).toInt() - 1)

                val cells = ((offset + dayNumber - 1) / 7 + 1) * 7
                val firstDay = dayNumber - offset

                for (week in 0 until cells / 7) {
                    Row(Modifier.fillMaxWidth()) {
                        for (day in 0..6) {
                            val number = week * 7 + day - offset + 1
                            Box(
                                Modifier
                                    .weight(1f)
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (number in 1..31) {
                                    Box(
                                        Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (number == dayNumber)
                                                    colors.accent
                                                else Color.Transparent
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            number.toString(),
                                            color = if (number == dayNumber)
                                                colors.text else colors.text
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    "Today's date: $today",
                    color = colors.muted,
                    fontSize = 12.sp
                )
            }
        }

        item {
            Text(
                "Habit bands",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text
            )
        }

        if (habits.isEmpty()) {
            item {
                EmptyState(
                    "No habits yet",
                    "Add habits to see your colour-coded tracking here.",
                    colors
                )
            }
        }

        items(habits, key = { it.id }) { habit ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(habit.color))
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(habit.title, color = colors.text)
                    Text(
                        "${habit.checks.size} completed days",
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (i in 0..6) {
                        val date = java.time.LocalDate.now()
                            .minusDays((6 - i).toLong()).toString()
                        Box(
                            Modifier
                                .size(13.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (date in habit.checks)
                                        Color(habit.color)
                                    else colors.surfaceAlt
                                )
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Tasks",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text
            )
        }

        items(tasks, key = { it.id }) { task ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(colors.surface, RoundedCornerShape(12.dp))
                    .padding(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (task.done) Icons.Default.CheckCircle
                    else Icons.Default.Circle,
                    null,
                    tint = colors.accent
                )
                Spacer(Modifier.width(10.dp))
                Text(task.title, color = colors.text)
            }
        }
    }
}

// ----------------------------------------------------
// HABITS
// ----------------------------------------------------

@Composable
fun HabitsScreen(
    habits: SnapshotStateList<SystemHabit>,
    colors: AppColors,
    onAdd: () -> Unit,
    onToggle: (SystemHabit) -> Unit,
    onEdit: (SystemHabit) -> Unit,
    onDelete: (SystemHabit) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item {
            PageTitle(
                "Habits",
                "Small actions. Consistent progress.",
                colors
            )
        }

        item {
            Button(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.text
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Create a habit")
            }
        }

        if (habits.isEmpty()) {
            item {
                EmptyState(
                    "Build your routine",
                    "Create your first habit to begin tracking.",
                    colors
                )
            }
        }

        items(habits, key = { it.id }) { habit ->
            var menu by remember { mutableStateOf(false) }
            val done = todayDate() in habit.checks

            SystemCard(colors, Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(Color(habit.color))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        habit.title,
                        color = colors.text,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Default.MoreVert, null, tint = colors.muted)
                    }
                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                menu = false
                                onEdit(habit)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = {
                                menu = false
                                onDelete(habit)
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceAlt)
                        .clickable { onToggle(habit) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (done) Icons.Default.CheckCircle
                        else Icons.Default.RadioButtonUnchecked,
                        null,
                        tint = Color(habit.color)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (done) "Completed today" else "Mark as completed",
                        color = colors.text,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${habit.checks.size} days",
                        color = colors.muted,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// NOTES
// ----------------------------------------------------

@Composable
fun NotesScreen(
    notes: SnapshotStateList<SystemNote>,
    colors: AppColors,
    onAdd: () -> Unit,
    onEdit: (SystemNote) -> Unit,
    onDelete: (SystemNote) -> Unit,
    onPin: (SystemNote) -> Unit
) {
    var search by remember { mutableStateOf("") }

    val filtered = notes
        .filter {
            it.title.contains(search, true) ||
                it.content.contains(search, true)
        }
        .sortedByDescending { it.pinned }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PageTitle(
                "Notes",
                "Your thoughts, organised.",
                colors
            )
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search notes...") },
                leadingIcon = {
                    Icon(Icons.Default.Search, null)
                },
                singleLine = true,
                shape = RoundedCornerShape(15.dp)
            )
        }

        item {
            Button(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.text
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Create a note")
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyState(
                    "Your notes live here",
                    "Create a note or try another search.",
                    colors
                )
            }
        }

        items(filtered, key = { it.id }) { note ->
            var menu by remember { mutableStateOf(false) }

            SystemCard(colors, Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        note.title,
                        color = colors.text,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (note.pinned) {
                        Icon(
                            Icons.Default.PushPin,
                            null,
                            tint = colors.accent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Box {
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Default.MoreVert, null, tint = colors.muted)
                        }
                        DropdownMenu(
                            expanded = menu,
                            onDismissRequest = { menu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit") },
                                onClick = {
                                    menu = false
                                    onEdit(note)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(if (note.pinned) "Unpin" else "Pin")
                                },
                                onClick = {
                                    menu = false
                                    onPin(note)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete") },
                                onClick = {
                                    menu = false
                                    onDelete(note)
                                }
                            )
                        }
                    }
                }
                if (note.content.isNotBlank()) {
                    Text(
                        note.content,
                        color = colors.muted,
                        fontSize = 13.sp,
                        maxLines = 5
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// STATISTICS
// ----------------------------------------------------

@Composable
fun StatsScreen(
    tasks: SnapshotStateList<SystemTask>,
    habits: SnapshotStateList<SystemHabit>,
    colors: AppColors
) {
    val completed = tasks.count { it.done }
    val total = tasks.size
    val percent = if (total == 0) 0 else completed * 100 / total

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PageTitle(
                "Statistics",
                "A look at your progress.",
                colors
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SystemCard(colors, Modifier.weight(1f)) {
                    Icon(
                        Icons.Default.CheckCircle,
                        null,
                        tint = colors.accent
                    )
                    Text(
                        "$completed",
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.text
                    )
                    Text(
                        "Tasks completed",
                        fontSize = 11.sp,
                        color = colors.muted
                    )
                }
                SystemCard(colors, Modifier.weight(1f)) {
                    Icon(
                        Icons.Default.Loop,
                        null,
                        tint = colors.secondary
                    )
                    Text(
                        "${habits.size}",
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.text
                    )
                    Text(
                        "Active habits",
                        fontSize = 11.sp,
                        color = colors.muted
                    )
                }
            }
        }

        item {
            SystemCard(colors, Modifier.fillMaxWidth()) {
                Text(
                    "Task completion",
                    color = colors.text,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "$percent%",
                    fontSize = 32.sp,
                    color = colors.text,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceAlt)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(percent / 100f)
                            .fillMaxHeight()
                            .background(colors.accent)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "$completed out of $total tasks completed",
                    color = colors.muted,
                    fontSize = 12.sp
                )
            }
        }

        item {
            Text(
                "Habit activity",
                color = colors.text,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            )
        }

        if (habits.isEmpty()) {
            item {
                Text("Add habits to see your activity.", color = colors.muted)
            }
        }

        items(habits, key = { it.id }) { habit ->
            val count = habit.checks.size
            SystemCard(colors, Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(Color(habit.color))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        habit.title,
                        color = colors.text,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "$count days",
                        color = colors.muted,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 0..6) {
                        val date = java.time.LocalDate.now()
                            .minusDays((6 - i).toLong()).toString()
                        Box(
                            Modifier
                                .weight(1f)
                                .height(25.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    if (date in habit.checks)
                                        Color(habit.color)
                                    else colors.surfaceAlt
                                )
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// MORE AND SETTINGS
// ----------------------------------------------------

@Composable
fun MoreScreen(
    colors: AppColors,
    onHabits: () -> Unit,
    onNotes: () -> Unit,
    onSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PageTitle("More", "Your personal workspace", colors)

        Spacer(Modifier.height(5.dp))

        MoreItem(
            "Habits",
            "Build routines and track consistency",
            Icons.Default.Loop,
            colors,
            onHabits
        )
        MoreItem(
            "Notes",
            "Keep ideas and thoughts together",
            Icons.Default.EditNote,
            colors,
            onNotes
        )
        MoreItem(
            "Settings",
            "Appearance and personalisation",
            Icons.Default.Settings,
            colors,
            onSettings
        )
    }
}

@Composable
fun MoreItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    colors: AppColors,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(colors.surface)
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(43.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(colors.surfaceAlt),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = colors.accent)
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = colors.text,
                fontWeight = FontWeight.Bold
            )
            Text(
                subtitle,
                color = colors.muted,
                fontSize = 11.sp
            )
        }
        Icon(
            Icons.Default.ChevronRight,
            null,
            tint = colors.muted
        )
    }
}

@Composable
fun SettingsScreen(
    paletteIndex: Int,
    dark: Boolean,
    colors: AppColors,
    onPalette: (Int) -> Unit,
    onDark: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item {
            PageTitle(
                "Theme Studio",
                "Make SYSTEM look like yours.",
                colors
            )
        }

        item {
            SystemCard(colors, Modifier.fillMaxWidth()) {
                Text(
                    "Appearance",
                    fontWeight = FontWeight.Bold,
                    color = colors.text
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Dark mode", color = colors.text)
                        Text(
                            "Use a darker interface",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = dark,
                        onCheckedChange = onDark
                    )
                }
            }
        }

        item {
            Text(
                "Choose a colour palette",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text
            )
        }

        items(palettes.size) { index ->
            val palette = palettes[index]
            val selected = index == paletteIndex

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(colors.surface)
                    .border(
                        if (selected) 2.dp else 0.dp,
                        if (selected) colors.accent else Color.Transparent,
                        RoundedCornerShape(15.dp)
                    )
                    .clickable { onPalette(index) }
                    .padding(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        palette.name,
                        color = colors.text,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(
                            palette.background,
                            palette.surface,
                            palette.accent,
                            palette.secondary,
                            palette.text
                        ).forEach { shade ->
                            Box(
                                Modifier
                                    .size(25.dp)
                                    .clip(CircleShape)
                                    .background(shade)
                                    .border(
                                        1.dp,
                                        colors.muted.copy(alpha = 0.25f),
                                        CircleShape
                                    )
                            )
                        }
                    }
                }
                if (selected) {
                    Icon(
                        Icons.Default.CheckCircle,
                        null,
                        tint = colors.accent
                    )
                }
            }
        }

        item {
            Text(
                "Your theme is saved automatically on this device.",
                color = colors.muted,
                fontSize = 12.sp
            )
        }
    }
}

// ----------------------------------------------------
// EDITORS
// ----------------------------------------------------

@Composable
fun TaskEditor(
    colors: AppColors,
    existing: SystemTask?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember(existing) {
        mutableStateOf(existing?.title ?: "")
    }
    var detail by remember(existing) {
        mutableStateOf(existing?.detail ?: "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                if (existing == null) "New task" else "Edit task",
                color = colors.text
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it },
                    label = { Text("Description (optional)") }
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onSave(title.trim(), detail.trim()) }
            ) {
                Text("Save", color = colors.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.muted)
            }
        }
    )
}

@Composable
fun HabitEditor(
    colors: AppColors,
    existing: SystemHabit?,
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit
) {
    var title by remember(existing) {
        mutableStateOf(existing?.title ?: "")
    }
    var selectedColor by remember(existing) {
        mutableLongStateOf(
            existing?.color ?: palettes[0].accent.value.toLong()
        )
    }

    val habitColors = listOf(
        0xFFA5B99AL,
        0xFFB9A9D5L,
        0xFFB79B7DL,
        0xFF8EAFBFL,
        0xFFC99DA5L,
        0xFF8FA58AL,
        0xFFC47F62L,
        0xFF6EAA91L,
        0xFFA3A078L,
        0xFFA8C3DDL
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                if (existing == null) "Create habit" else "Edit habit",
                color = colors.text
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Habit name") },
                    singleLine = true
                )
                Text("Choose habit colour", color = colors.text)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    habitColors.take(5).forEach { shade ->
                        ColorChoice(
                            shade,
                            selectedColor == shade,
                            { selectedColor = shade }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    habitColors.drop(5).forEach { shade ->
                        ColorChoice(
                            shade,
                            selectedColor == shade,
                            { selectedColor = shade }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onSave(title.trim(), selectedColor) }
            ) {
                Text("Save", color = colors.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.muted)
            }
        }
    )
}

@Composable
fun ColorChoice(
    shade: Long,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(35.dp)
            .clip(CircleShape)
            .background(Color(shade))
            .border(
                if (selected) 3.dp else 1.dp,
                if (selected) Color.White else Color.Gray.copy(alpha = 0.3f),
                CircleShape
            )
            .clickable { onClick() }
    )
}

@Composable
fun NoteEditor(
    colors: AppColors,
    existing: SystemNote?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember(existing) {
        mutableStateOf(existing?.title ?: "")
    }
    var content by remember(existing) {
        mutableStateOf(existing?.content ?: "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                if (existing == null) "New note" else "Edit note",
                color = colors.text
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Note title") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Write something...") },
                    minLines = 4,
                    maxLines = 8
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onSave(title.trim(), content.trim()) }
            ) {
                Text("Save note", color = colors.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.muted)
            }
        }
    )
}

// ----------------------------------------------------
// EMPTY STATE AND HELPERS
// ----------------------------------------------------

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    colors: AppColors
) {
    SystemCard(colors, Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.Inbox,
                    null,
                    tint = colors.muted,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    title,
                    color = colors.text,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    subtitle,
                    color = colors.muted,
                    fontSize = 12.sp
                )
            }
        }
    }
}

fun todayDate(): String {
    return java.time.LocalDate.now().toString()
}
