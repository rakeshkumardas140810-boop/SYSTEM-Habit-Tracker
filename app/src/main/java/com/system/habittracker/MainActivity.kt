
package com.system.habittracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val Black = Color(0xFF090909)
private val Panel = Color(0xFF191919)
private val Panel2 = Color(0xFF252525)
private val White = Color(0xFFF4F4F4)
private val Grey = Color(0xFF929292)

data class Task(
    val id: Long,
    val title: String,
    val detail: String,
    val date: String,
    val done: Boolean = false
)

data class Note(
    val id: Long,
    val title: String,
    val body: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SystemApp() }
    }
}

private fun todayString() = LocalDate.now().toString()

private fun loadTasks(raw: String): List<Task> {
    return try {
        val a = JSONArray(raw)
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Task(
                o.getLong("id"),
                o.getString("title"),
                o.optString("detail"),
                o.getString("date"),
                o.optBoolean("done")
            )
        }
    } catch (_: Exception) { emptyList() }
}

private fun loadNotes(raw: String): List<Note> {
    return try {
        val a = JSONArray(raw)
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Note(o.getLong("id"), o.getString("title"), o.getString("body"))
        }
    } catch (_: Exception) { emptyList() }
}

@Composable
fun SystemApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("system_41", 0) }

    var tasks by remember {
        mutableStateOf(loadTasks(prefs.getString("tasks", "[]") ?: "[]"))
    }
    var notes by remember {
        mutableStateOf(loadNotes(prefs.getString("notes", "[]") ?: "[]"))
    }
    var habits by remember {
        mutableStateOf(
            (prefs.getString("habits", "") ?: "")
                .split("|").filter { it.isNotBlank() }
        )
    }
    var completedHabits by remember {
        mutableStateOf(
            (prefs.getString("completed", "") ?: "")
                .split("|").filter { it.isNotBlank() }.toSet()
        )
    }

    var page by remember { mutableStateOf("Today") }
    var selectedDate by remember { mutableStateOf(todayString()) }
    var dark by remember { mutableStateOf(true) }
    var animations by remember { mutableStateOf(true) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showHabitDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var editingNote by remember { mutableStateOf<Note?>(null) }

    val bg = if (dark) Black else Color(0xFFF1F1F1)
    val card = if (dark) Panel else Color.White
    val fg = if (dark) White else Color(0xFF171717)
    val muted = if (dark) Grey else Color(0xFF666666)

    fun save() {
        val taskArray = JSONArray()
        tasks.forEach {
            taskArray.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("detail", it.detail)
                put("date", it.date)
                put("done", it.done)
            })
        }
        val noteArray = JSONArray()
        notes.forEach {
            noteArray.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("body", it.body)
            })
        }
        prefs.edit()
            .putString("tasks", taskArray.toString())
            .putString("notes", noteArray.toString())
            .putString("habits", habits.joinToString("|"))
            .putString("completed", completedHabits.joinToString("|"))
            .apply()
    }

    LaunchedEffect(tasks, notes, habits, completedHabits) { save() }

    BackHandler(
        enabled = page != "Today" || showTaskDialog ||
            showNoteDialog || showHabitDialog
    ) {
        when {
            showTaskDialog -> showTaskDialog = false
            showNoteDialog -> showNoteDialog = false
            showHabitDialog -> showHabitDialog = false
            page != "Today" -> page = "Today"
        }
    }

    MaterialTheme(
        colorScheme = if (dark) darkColorScheme(
            background = Black,
            surface = Panel,
            primary = White,
            onPrimary = Black,
            onBackground = White,
            onSurface = White
        ) else lightColorScheme(
            background = Color(0xFFF1F1F1),
            surface = Color.White,
            primary = Color(0xFF171717),
            onPrimary = White,
            onBackground = Color(0xFF171717),
            onSurface = Color(0xFF171717)
        )
    ) {
        Column(
            Modifier.fillMaxSize().background(bg)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("SYSTEM", fontSize = 25.sp,
                        fontWeight = FontWeight.Black, color = fg,
                        letterSpacing = 3.sp)
                    Text("YOUR SPACE. YOUR SYSTEM.",
                        fontSize = 9.sp, color = muted, letterSpacing = 2.sp)
                }
                Text(
                    LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, dd MMM")),
                    color = muted, fontSize = 11.sp
                )
            }

            AnimatedContent(
                targetState = page,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    if (animations) {
                        (androidx.compose.animation.slideInHorizontally(
                            animationSpec = tween(180)
                        ) { it / 8 } + androidx.compose.animation.fadeIn()) togetherWith
                            (androidx.compose.animation.slideOutHorizontally(
                                animationSpec = tween(180)
                            ) { -it / 8 } + androidx.compose.animation.fadeOut())
                    } else {
                        androidx.compose.animation.fadeIn(tween(1)) togetherWith
                            androidx.compose.animation.fadeOut(tween(1))
                    }
                },
                label = "SYSTEM pages"
            ) { current ->
                Box(Modifier.fillMaxSize()) {
                    when (current) {
                        "Today" -> TodayPage(
                            tasks, habits, completedHabits, selectedDate,
                            card, fg, muted,
                            onAdd = { editingTask = null; showTaskDialog = true },
                            onToggle = { task ->
                                tasks = tasks.map {
                                    if (it.id == task.id) it.copy(done = !it.done) else it
                                }
                            },
                            onEdit = { editingTask = it; showTaskDialog = true },
                            onDelete = { tasks = tasks.filterNot { t -> t.id == it.id } }
                        )
                        "Calendar" -> CalendarPage(
                            tasks, selectedDate, card, fg, muted,
                            onDate = { selectedDate = it },
                            onToggle = { task ->
                                tasks = tasks.map {
                                    if (it.id == task.id) it.copy(done = !it.done) else it
                                }
                            },
                            onAdd = { editingTask = null; showTaskDialog = true }
                        )
                        "Stats" -> StatsPage(tasks, completedHabits.size, card, fg, muted)
                        "Habits" -> HabitsPage(
                            habits, completedHabits, card, fg, muted,
                            onAdd = { showHabitDialog = true },
                            onToggle = { name ->
                                completedHabits = if (name in completedHabits)
                                    completedHabits - name else completedHabits + name
                            },
                            onDelete = { name ->
                                habits = habits - name
                                completedHabits = completedHabits - name
                            }
                        )
                        "Notes" -> NotesPage(
                            notes, card, fg, muted,
                            onAdd = { editingNote = null; showNoteDialog = true },
                            onEdit = { editingNote = it; showNoteDialog = true },
                            onDelete = { notes = notes.filterNot { n -> n.id == it.id } }
                        )
                        else -> SettingsPage(
                            dark, animations, card, fg, muted,
                            onTheme = { dark = it },
                            onAnimations = { animations = it }
                        )
                    }
                }
            }

            Dock(
                page = page,
                fg = fg,
                onPage = { page = it },
                onAdd = { editingTask = null; showTaskDialog = true }
            )
        }

        if (showTaskDialog) {
            TaskEditor(
                task = editingTask,
                onDismiss = { showTaskDialog = false },
                onSave = { title, detail, date ->
                    val old = editingTask
                    tasks = if (old == null) {
                        tasks + Task(System.currentTimeMillis(), title, detail, date)
                    } else {
                        tasks.map {
                            if (it.id == old.id)
                                old.copy(title = title, detail = detail, date = date)
                            else it
                        }
                    }
                    showTaskDialog = false
                }
            )
        }

        if (showNoteDialog) {
            NoteEditor(
                note = editingNote,
                onDismiss = { showNoteDialog = false },
                onSave = { title, body ->
                    val old = editingNote
                    notes = if (old == null)
                        notes + Note(System.currentTimeMillis(), title, body)
                    else notes.map {
                        if (it.id == old.id) old.copy(title = title, body = body) else it
                    }
                    showNoteDialog = false
                }
            )
        }

        if (showHabitDialog) {
            var name by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showHabitDialog = false },
                title = { Text("New habit") },
                text = {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
                        label = { Text("Habit name") }, singleLine = true
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (name.isNotBlank() && name !in habits)
                            habits = habits + name.trim()
                        showHabitDialog = false
                    }) { Text("ADD") }
                },
                dismissButton = {
                    TextButton(onClick = { showHabitDialog = false }) {
                        Text("CANCEL")
                    }
                },
                containerColor = card
            )
        }
    }
}

@Composable
fun PageHeading(title: String, subtitle: String, fg: Color, muted: Color) {
    Column(Modifier.padding(top = 8.dp, bottom = 18.dp)) {
        Text(title, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = fg)
        Text(subtitle, fontSize = 12.sp, color = muted)
    }
}

@Composable
fun SurfaceCard(card: Color, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(card)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun TodayPage(
    tasks: List<Task>,
    habits: List<String>,
    completed: Set<String>,
    date: String,
    card: Color,
    fg: Color,
    muted: Color,
    onAdd: () -> Unit,
    onToggle: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit
) {
    val todays = tasks.filter { it.date == date }
    val done = todays.count { it.done }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            PageHeading("Today", "Make today count.", fg, muted)
            SurfaceCard(card, Modifier.fillMaxWidth()) {
                Text("DAILY OVERVIEW", color = muted, fontSize = 10.sp,
                    letterSpacing = 2.sp)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$done", color = fg, fontSize = 34.sp,
                        fontWeight = FontWeight.Bold)
                    Text(" / ${todays.size} tasks completed",
                        color = muted, modifier = Modifier.padding(bottom = 5.dp))
                }
                LinearProgressIndicator(
                    progress = { if (todays.isEmpty()) 0f else done.toFloat() / todays.size },
                    modifier = Modifier.fillMaxWidth().height(5.dp)
                        .clip(CircleShape),
                    color = fg,
                    trackColor = Panel2
                )
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Your tasks", color = fg, fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("+ ADD TASK", color = fg, fontSize = 11.sp,
                    modifier = Modifier.clickable { onAdd() }.padding(8.dp))
            }
        }
        if (todays.isEmpty()) {
            item { EmptyCard("No tasks for this day.", "Tap + to create your first task.", card, fg, muted) }
        } else {
            items(todays, key = { it.id }) { task ->
                TaskRow(task, card, fg, muted, onToggle, onEdit, onDelete)
            }
        }
        item {
            Text("Habit checklist", color = fg, fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold)
        }
        if (habits.isEmpty()) {
            item { EmptyCard("No habits yet.", "Add habits from the Habits page.", card, fg, muted) }
        } else {
            items(habits) { habit ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(card).clickable { }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(habit, color = fg, modifier = Modifier.weight(1f))
                    Text(if (habit in completed) "DONE ✓" else "OPEN",
                        color = muted, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun TaskRow(
    task: Task, card: Color, fg: Color, muted: Color,
    onToggle: (Task) -> Unit, onEdit: (Task) -> Unit, onDelete: (Task) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(card).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = task.done, onCheckedChange = { onToggle(task) })
        Column(Modifier.weight(1f).clickable { onEdit(task) }) {
            Text(task.title, color = fg, fontWeight = FontWeight.SemiBold)
            if (task.detail.isNotBlank())
                Text(task.detail, color = muted, fontSize = 11.sp)
            Text(task.date, color = muted, fontSize = 10.sp)
        }
        Text("×", color = muted, fontSize = 22.sp,
            modifier = Modifier.clickable { onDelete(task) }.padding(8.dp))
    }
}

@Composable
fun CalendarPage(
    tasks: List<Task>, selected: String, card: Color, fg: Color, muted: Color,
    onDate: (String) -> Unit, onToggle: (Task) -> Unit, onAdd: () -> Unit
) {
    var mode by remember { mutableStateOf("Week") }
    val base = try { LocalDate.parse(selected) } catch (_: Exception) { LocalDate.now() }
    val dates = when (mode) {
        "Day" -> listOf(base)
        "Month" -> (1..base.lengthOfMonth()).map { base.withDayOfMonth(it) }
        else -> (0..6).map { base.minusDays(base.dayOfWeek.value - 1L).plusDays(it.toLong()) }
    }
    val visibleTasks = tasks.filter { it.date == selected }

    Column {
        PageHeading("Calendar", "Plan your days.", fg, muted)
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Day", "Week", "Month").forEach {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                        .background(if (mode == it) fg else card)
                        .clickable { mode = it }.padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(it, color = if (mode == it) Black else fg, fontSize = 12.sp)
                }
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(dates) { d ->
                val key = d.toString()
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                        .background(if (key == selected) Panel2 else card)
                        .clickable { onDate(key) }.padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(d.format(DateTimeFormatter.ofPattern("EEE, dd MMM")),
                        color = fg, modifier = Modifier.weight(1f))
                    Text("${tasks.count { it.date == key }} tasks", color = muted, fontSize = 11.sp)
                }
            }
            item {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Selected day", color = fg, fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("+ ADD", color = fg, fontSize = 11.sp,
                        modifier = Modifier.clickable { onAdd() }.padding(8.dp))
                }
            }
            if (visibleTasks.isEmpty()) {
                item { EmptyCard("Nothing planned.", "Add a task for this date.", card, fg, muted) }
            } else {
                items(visibleTasks, key = { it.id }) {
                    TaskRow(it, card, fg, muted, onToggle, {}, {})
                }
            }
        }
    }
}

@Composable
fun StatsPage(tasks: List<Task>, habitCount: Int, card: Color, fg: Color, muted: Color) {
    val total = tasks.size
    val done = tasks.count { it.done }
    val rate = if (total == 0) 0 else done * 100 / total
    val points = (0..6).map { index ->
        val day = LocalDate.now().minusDays((6 - index).toLong()).toString()
        tasks.count { it.date == day && it.done }.toFloat()
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PageHeading("Statistics", "Your progress at a glance.", fg, muted) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("COMPLETED", "$done", card, fg, muted, Modifier.weight(1f))
                StatTile("TOTAL TASKS", "$total", card, fg, muted, Modifier.weight(1f))
                StatTile("RATE", "$rate%", card, fg, muted, Modifier.weight(1f))
            }
        }
        item {
            SurfaceCard(card, Modifier.fillMaxWidth()) {
                Text("TASK COMPLETION", color = muted, fontSize = 10.sp,
                    letterSpacing = 2.sp)
                Spacer(Modifier.height(18.dp))
                if (points.all { it == 0f }) {
                    Text("Complete tasks to build your graph.",
                        color = muted, fontSize = 12.sp)
                } else {
                    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                        val max = (points.maxOrNull() ?: 1f).coerceAtLeast(1f)
                        val stepX = size.width / (points.size - 1)
                        val coords = points.mapIndexed { i, v ->
                            Offset(i * stepX, size.height - (v / max) * (size.height - 12.dp.toPx()))
                        }
                        for (i in 0 until coords.lastIndex) {
                            drawLine(fg, coords[i], coords[i + 1], strokeWidth = 4.dp.toPx())
                        }
                        coords.forEach { drawCircle(fg, 5.dp.toPx(), it) }
                    }
                }
                Text("LAST 7 DAYS", color = muted, fontSize = 9.sp)
            }
        }
        item {
            SurfaceCard(card, Modifier.fillMaxWidth()) {
                Text("HABIT CHECKS", color = muted, fontSize = 10.sp)
                Text("$habitCount", color = fg, fontSize = 30.sp,
                    fontWeight = FontWeight.Bold)
                Text("Habits currently marked complete.", color = muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun StatTile(title: String, value: String, card: Color, fg: Color, muted: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(card).padding(12.dp)) {
        Text(title, color = muted, fontSize = 8.sp)
        Text(value, color = fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun HabitsPage(
    habits: List<String>, completed: Set<String>, card: Color, fg: Color, muted: Color,
    onAdd: () -> Unit, onToggle: (String) -> Unit, onDelete: (String) -> Unit
) {
    Column {
        PageHeading("Habits", "Small actions. Consistent progress.", fg, muted)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${completed.size} completed", color = muted, modifier = Modifier.weight(1f))
            Text("+ NEW HABIT", color = fg, fontSize = 11.sp,
                modifier = Modifier.clickable { onAdd() }.padding(8.dp))
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(habits) { habit ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(card).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(habit in completed, { onToggle(habit) })
                    Text(habit, color = fg, modifier = Modifier.weight(1f))
                    Text("×", color = muted, fontSize = 20.sp,
                        modifier = Modifier.clickable { onDelete(habit) }.padding(5.dp))
                }
            }
        }
    }
}

@Composable
fun NotesPage(
    notes: List<Note>, card: Color, fg: Color, muted: Color,
    onAdd: () -> Unit, onEdit: (Note) -> Unit, onDelete: (Note) -> Unit
) {
    Column {
        PageHeading("Notes", "Your thoughts and ideas.", fg, muted)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${notes.size} notes", color = muted, modifier = Modifier.weight(1f))
            Text("+ NEW NOTE", color = fg, fontSize = 11.sp,
                modifier = Modifier.clickable { onAdd() }.padding(8.dp))
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(notes, key = { it.id }) { note ->
                SurfaceCard(card, Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable { onEdit(note) }) {
                            Text(note.title, color = fg, fontWeight = FontWeight.SemiBold)
                            Text(note.body, color = muted, fontSize = 12.sp, maxLines = 3)
                        }
                        Text("×", color = muted, fontSize = 20.sp,
                            modifier = Modifier.clickable { onDelete(note) }.padding(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsPage(
    dark: Boolean, animations: Boolean, card: Color, fg: Color, muted: Color,
    onTheme: (Boolean) -> Unit, onAnimations: (Boolean) -> Unit
) {
    Column {
        PageHeading("Settings", "Make SYSTEM yours.", fg, muted)
        SurfaceCard(card, Modifier.fillMaxWidth()) {
            Text("APPEARANCE", color = muted, fontSize = 10.sp)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("Dark theme", color = fg, modifier = Modifier.weight(1f))
                Switch(dark, onTheme)
            }
            HorizontalDivider(color = Panel2)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("Page animations", color = fg, modifier = Modifier.weight(1f))
                Switch(animations, onAnimations)
            }
        }
        Spacer(Modifier.height(12.dp))
        SurfaceCard(card, Modifier.fillMaxWidth()) {
            Text("SYSTEM 4.1", color = fg, fontWeight = FontWeight.Bold)
            Text("Minimal. Monochrome. Yours.", color = muted, fontSize = 12.sp)
            Text("Your tasks and notes are stored on this device.",
                color = muted, fontSize = 11.sp)
        }
    }
}

@Composable
fun EmptyCard(title: String, subtitle: String, card: Color, fg: Color, muted: Color) {
    SurfaceCard(card, Modifier.fillMaxWidth()) {
        Text(title, color = fg, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = muted, fontSize = 11.sp)
    }
}

@Composable
fun Dock(page: String, fg: Color, onPage: (String) -> Unit, onAdd: () -> Unit) {
    val pages = listOf("Today", "Calendar", "Stats", "Habits", "Notes", "Settings")
    Row(
        Modifier.fillMaxWidth()
            .padding(top = 9.dp, bottom = 8.dp)
            .navigationBarsPadding()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF353535), Color(0xFF191919), Color(0xFF101010))
                )
            )
            .border(1.dp, Color(0xFF555555), RoundedCornerShape(26.dp))
            .padding(horizontal = 5.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        pages.forEachIndexed { index, name ->
            if (index == 3) {
                Box(
                    Modifier.size(43.dp).clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFEFEFEF), Color(0xFF969696))
                            )
                        )
                        .clickable { onAdd() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", color = Black, fontSize = 27.sp,
                        fontWeight = FontWeight.Light)
                }
            }
            Column(
                Modifier.weight(1f).clickable { onPage(name) }
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    when (name) {
                        "Today" -> "⌂"
                        "Calendar" -> "▦"
                        "Stats" -> "◫"
                        "Habits" -> "◉"
                        "Notes" -> "▤"
                        else -> "⚙"
                    },
                    color = if (page == name) White else Color(0xFF929292),
                    fontSize = 18.sp
                )
                Text(name, color = if (page == name) White else Color(0xFF929292),
                    fontSize = 8.sp)
            }
        }
    }
}

@Composable
fun TaskEditor(task: Task?, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var title by remember { mutableStateOf(task?.title ?: "") }
    var detail by remember { mutableStateOf(task?.detail ?: "") }
    var date by remember { mutableStateOf(task?.date ?: todayString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (task == null) "New task" else "Edit task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Task title") }, singleLine = true)
                OutlinedTextField(detail, { detail = it }, label = { Text("Details") })
                OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank() && runCatching { LocalDate.parse(date) }.isSuccess)
                    onSave(title.trim(), detail.trim(), date)
            }) { Text("SAVE") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } }
    )
}

@Composable
fun NoteEditor(note: Note?, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var title by remember { mutableStateOf(note?.title ?: "") }
    var body by remember { mutableStateOf(note?.body ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (note == null) "New note" else "Edit note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Title") })
                OutlinedTextField(body, { body = it }, label = { Text("Write your note") },
                    minLines = 4)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) onSave(title.trim(), body.trim())
            }) { Text("SAVE") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } }
    )
}
