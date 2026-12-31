package com.system.habittracker

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val bg = Color(0xFF090909)
private val card = Color(0xFF171717)
private val raised = Color(0xFF222222)
private val stroke = Color(0xFF333333)
private val white = Color(0xFFF2F2F2)
private val muted = Color(0xFF999999)

private data class Habit(val id: Long, val title: String, val dates: Set<String> = emptySet())
private data class Task(val id: Long, val title: String, val date: String, val done: Boolean = false)
private data class Note(val id: Long, val title: String, val body: String, val time: Long, val pinned: Boolean = false)
private enum class Screen(val title: String, val icon: String) {
    HOME("Home", "⌂"), HABITS("Habits", "◉"), NOTES("Notes", "▤"),
    CALENDAR("Calendar", "▦"), STATS("Stats", "⌁")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SystemApp(this) }
    }
}

@Composable
private fun SystemApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("system44", Context.MODE_PRIVATE) }
    val habits = remember { mutableStateListOf<Habit>().apply { addAll(readHabits(prefs)) } }
    val tasks = remember { mutableStateListOf<Task>().apply { addAll(readTasks(prefs)) } }
    val notes = remember { mutableStateListOf<Note>().apply { addAll(readNotes(prefs)) } }
    var screen by remember { mutableStateOf(Screen.HOME) }
    var ready by remember { mutableStateOf(false) }
    var exitDialog by remember { mutableStateOf(false) }
    var habitDialog by remember { mutableStateOf(false) }
    var taskDialog by remember { mutableStateOf(false) }
    var noteDialog by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<Long?>(null) }

    fun save() {
        prefs.edit().putString("habits", saveHabits(habits))
            .putString("tasks", saveTasks(tasks)).putString("notes", saveNotes(notes)).apply()
    }

    LaunchedEffect(Unit) { delay(850); ready = true }
    BackHandler {
        when {
            noteDialog -> noteDialog = false
            habitDialog -> habitDialog = false
            taskDialog -> taskDialog = false
            exitDialog -> exitDialog = false
            screen != Screen.HOME -> screen = Screen.HOME
            else -> exitDialog = true
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = white, background = bg, surface = card)) {
        Box(Modifier.fillMaxSize().background(bg)) {
            if (!ready) Loading()
            else Column(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = screen,
                    modifier = Modifier.weight(1f),
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(130)) },
                    label = "screen"
                ) { target ->
                    when (target) {
                        Screen.HOME -> Home(habits, tasks, notes,
                            open = { screen = it }, addHabit = { habitDialog = true },
                            addTask = { taskDialog = true },
                            toggleHabit = { toggleHabit(habits, it); save() },
                            toggleTask = { toggleTask(tasks, it); save() })
                        Screen.HABITS -> HabitsScreen(habits,
                            add = { habitDialog = true },
                            toggle = { toggleHabit(habits, it); save() },
                            delete = { habits.removeAll { h -> h.id == it }; save() })
                        Screen.NOTES -> NotesScreen(notes,
                            create = { editingId = null; noteDialog = true },
                            open = { editingId = it; noteDialog = true },
                            pin = { id ->
                                val i = notes.indexOfFirst { it.id == id }
                                if (i >= 0) notes[i] = notes[i].copy(pinned = !notes[i].pinned)
                                save()
                            },
                            delete = { notes.removeAll { n -> n.id == it }; save() })
                        Screen.CALENDAR -> CalendarScreen(tasks,
                            add = { taskDialog = true },
                            toggle = { toggleTask(tasks, it); save() },
                            delete = { tasks.removeAll { t -> t.id == it }; save() })
                        Screen.STATS -> StatsScreen(habits, tasks)
                    }
                }
                Dock(screen) { screen = it }
            }
        }

        if (habitDialog) EntryDialog("New habit", "e.g. Read for 20 minutes", "Add",
            dismiss = { habitDialog = false }) {
            habits.add(Habit(System.currentTimeMillis(), it)); save(); habitDialog = false
        }
        if (taskDialog) EntryDialog("New task", "What needs to be done?", "Add",
            dismiss = { taskDialog = false }) {
            tasks.add(Task(System.currentTimeMillis(), it, today())); save(); taskDialog = false
        }
        if (noteDialog) {
            val old = notes.firstOrNull { it.id == editingId }
            NoteDialog(old, dismiss = { noteDialog = false }) { title, body ->
                if (old == null) notes.add(0, Note(System.currentTimeMillis(), title, body, System.currentTimeMillis()))
                else {
                    val i = notes.indexOfFirst { it.id == old.id }
                    if (i >= 0) notes[i] = old.copy(title = title, body = body, time = System.currentTimeMillis())
                }
                save(); noteDialog = false
            }
        }
        if (exitDialog) AlertDialog(
            onDismissRequest = { exitDialog = false }, containerColor = card,
            title = { Text("Leave SYSTEM?", color = white) },
            text = { Text("Your saved information stays on this device.", color = muted) },
            confirmButton = { TextButton(onClick = { exitDialog = false; (context as? ComponentActivity)?.finish() }) { Text("Exit", color = white) } },
            dismissButton = { TextButton(onClick = { exitDialog = false }) { Text("Stay", color = muted) } }
        )
    }
}

@Composable
private fun Loading() {
    var progress by remember { mutableFloatStateOf(0f) }
    val pulse = rememberInfiniteTransition(label = "pulse").animateFloat(
        .4f, 1f, infiniteRepeatable(tween(750), RepeatMode.Reverse), label = "pulse-alpha"
    )
    LaunchedEffect(Unit) { repeat(32) { progress = (it + 1) / 32f; delay(22) } }
    Column(Modifier.fillMaxSize().background(bg).padding(30.dp), verticalArrangement = Arrangement.Center) {
        Text("SYSTEM.", color = white, fontSize = 39.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp)
        Spacer(Modifier.height(8.dp))
        Text("Make space for what matters.", color = muted, fontSize = 13.sp)
        Spacer(Modifier.height(34.dp))
        Box(Modifier.fillMaxWidth().height(2.dp).clip(CircleShape).background(stroke)) {
            Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(white))
        }
        Spacer(Modifier.height(12.dp))
        Text("A QUIETER WAY TO GET THINGS DONE", color = white, fontSize = 9.sp,
            letterSpacing = 1.2.sp, modifier = Modifier.alpha(pulse.value))
        Spacer(Modifier.height(8.dp))
        Text("SYSTEM 4.4  ·  PERSONAL WORKSPACE", color = muted, fontSize = 9.sp)
    }
}

@Composable
private fun Dock(selected: Screen, onClick: (Screen) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp)
            .clip(RoundedCornerShape(25.dp)).background(Color(0xFF1C1C1C))
            .border(1.dp, Color(0xFF393939), RoundedCornerShape(25.dp)).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Screen.values().forEach { item ->
            val active = item == selected
            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { onClick(item) }.padding(vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(item.icon, color = if (active) white else muted, fontSize = 23.sp)
                Text(item.title, color = if (active) white else muted, fontSize = 9.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                Spacer(Modifier.height(4.dp))
                if (active) Box(Modifier.size(13.dp, 2.dp).clip(CircleShape).background(white))
                else Spacer(Modifier.height(2.dp))
            }
        }
    }
}

@Composable
private fun Home(
    habits: List<Habit>, tasks: List<Task>, notes: List<Note>, open: (Screen) -> Unit,
    addHabit: () -> Unit, addTask: () -> Unit, toggleHabit: (Long) -> Unit, toggleTask: (Long) -> Unit
) {
    val today = today()
    val dayTasks = tasks.filter { it.date == today }
    val doneHabits = habits.count { today in it.dates }
    val doneTasks = dayTasks.count { it.done }
    val total = habits.size + dayTasks.size
    val done = doneHabits + doneTasks
    val percent = if (total == 0) 0 else done * 100 / total

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("SYSTEM.", color = white, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text(SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()), color = muted, fontSize = 12.sp)
                }
                Text("4.4", color = muted, fontSize = 11.sp)
            }
        }
        item {
            CardBox {
                Eyebrow("TODAY'S OVERVIEW")
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$percent%", color = white, fontSize = 36.sp, fontWeight = FontWeight.Light)
                    Spacer(Modifier.width(8.dp))
                    Text("completed", color = muted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 7.dp))
                }
                Spacer(Modifier.height(12.dp))
                Track(if (total == 0) 0f else done.toFloat() / total)
                Spacer(Modifier.height(9.dp))
                Text("$done of $total planned items completed", color = muted, fontSize = 11.sp)
            }
        }
        item { Heading("Today", "YOUR DAILY BOARD") }
        item {
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Habits", color = white, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("$doneHabits of ${habits.size} completed", color = muted, fontSize = 11.sp)
                    }
                    Action("+ Add", addHabit)
                }
                if (habits.isEmpty()) EmptyText("Your habits will appear here. Add one to get started.")
                else habits.take(5).forEach { h -> CheckRow(h.title, today in h.dates) { toggleHabit(h.id) } }
                if (habits.size > 5) Text("+ ${habits.size - 5} more habits", color = muted, fontSize = 10.sp)
            }
        }
        item {
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tasks & reminders", color = white, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("$doneTasks of ${dayTasks.size} completed", color = muted, fontSize = 11.sp)
                    }
                    Action("+ Add", addTask)
                }
                if (dayTasks.isEmpty()) EmptyText("Nothing scheduled for today.")
                else dayTasks.forEach { t -> CheckRow(t.title, t.done) { toggleTask(t.id) } }
            }
        }
        item {
            CardBox {
                Heading("Monthly overview", "YOUR ACTIVITY")
                Spacer(Modifier.height(10.dp))
                ActivityGrid(habits, tasks)
                Spacer(Modifier.height(8.dp))
                Text("Completed items are highlighted.", color = muted, fontSize = 10.sp)
            }
        }
        item {
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Your workspace", color = white, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("${notes.size} saved notes", color = muted, fontSize = 11.sp)
                    }
                    Action("Open notes", { open(Screen.NOTES) })
                }
            }
        }
        item { Action("View statistics  →", { open(Screen.STATS) }) }
    }
}

@Composable
private fun HabitsScreen(habits: List<Habit>, add: () -> Unit, toggle: (Long) -> Unit, delete: (Long) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { PageTitle("Habits", "Small actions. Steady progress.") }
        item { Action("+ Create a habit", add) }
        if (habits.isEmpty()) item { EmptyCard("No habits yet", "Add a habit to begin building your daily rhythm.") }
        items(habits, key = { it.id }) { h ->
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(h.title, color = white, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("${h.dates.size} completed days", color = muted, fontSize = 11.sp)
                    }
                    Tick(today() in h.dates) { toggle(h.id) }
                }
                TextButton(onClick = { delete(h.id) }, contentPadding = PaddingValues(0.dp)) {
                    Text("Remove habit", color = muted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun NotesScreen(notes: List<Note>, create: () -> Unit, open: (Long) -> Unit,
                        pin: (Long) -> Unit, delete: (Long) -> Unit) {
    var query by remember { mutableStateOf("") }
    val shown = notes.filter { query.isBlank() || it.title.contains(query, true) || it.body.contains(query, true) }
        .sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.time })
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Column(Modifier.padding(top = 24.dp, bottom = 12.dp)) {
            PageTitle("Notes", "A quiet place for your thoughts.")
            Spacer(Modifier.height(13.dp))
            SearchInput(query) { query = it }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (shown.isEmpty()) item {
                EmptyCard(if (query.isBlank()) "Start a conversation with your notes" else "No matching notes",
                    if (query.isBlank()) "Write an idea, thought or reminder below. Your notes stay on this device." else "Try another search.")
            }
            items(shown, key = { it.id }) { note ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(if (note.pinned) "PINNED NOTE" else "YOUR NOTE", color = muted, fontSize = 9.sp)
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                    Column(Modifier.widthIn(max = 310.dp).clip(RoundedCornerShape(18.dp, 18.dp, 5.dp, 18.dp))
                        .background(raised).clickable { open(note.id) }.padding(15.dp)) {
                        Text(note.title, color = white, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        if (note.body.isNotBlank()) {
                            Spacer(Modifier.height(7.dp))
                            Text(note.body, color = Color(0xFFBDBDBD), fontSize = 13.sp, lineHeight = 19.sp,
                                maxLines = 5, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(SimpleDateFormat("d MMM · h:mm a", Locale.getDefault()).format(Date(note.time)),
                            color = muted, fontSize = 9.sp)
                    }
                    Row {
                        TextButton(onClick = { pin(note.id) }) { Text(if (note.pinned) "Unpin" else "Pin", color = muted, fontSize = 10.sp) }
                        TextButton(onClick = { delete(note.id) }) { Text("Delete", color = muted, fontSize = 10.sp) }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(24.dp))
            .background(card).border(1.dp, stroke, RoundedCornerShape(24.dp))
            .clickable { create() }.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("＋", color = white, fontSize = 20.sp)
            Spacer(Modifier.width(10.dp))
            Text("Write a thought...", color = muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("New note ↗", color = Color(0xFFBDBDBD), fontSize = 11.sp)
        }
    }
}

@Composable
private fun CalendarScreen(tasks: List<Task>, add: () -> Unit, toggle: (Long) -> Unit, delete: (Long) -> Unit) {
    var selected by remember { mutableStateOf(today()) }
    val selectedTasks = tasks.filter { it.date == selected }.sortedBy { it.done }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { PageTitle("Calendar", "A clear view of what's ahead.") }
        item {
            CardBox {
                Text(SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()), color = white, fontSize = 17.sp)
                Spacer(Modifier.height(12.dp))
                CalendarGrid(selected) { selected = it }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Daily timeline", color = white, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text(selected, color = muted, fontSize = 11.sp)
                }
                Action("+ Event", add)
            }
        }
        if (selectedTasks.isEmpty()) item { EmptyCard("Nothing planned", "Add a task or event for this day.") }
        items(selectedTasks, key = { it.id }) { task ->
            Row(verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(if (task.done) muted else white))
                    Box(Modifier.width(1.dp).height(54.dp).background(stroke))
                }
                Spacer(Modifier.width(12.dp))
                CardBox(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(task.title, color = if (task.done) muted else white, fontSize = 14.sp)
                            Text(if (task.done) "Completed" else "Scheduled", color = muted, fontSize = 10.sp)
                        }
                        Tick(task.done) { toggle(task.id) }
                    }
                    TextButton(onClick = { delete(task.id) }, contentPadding = PaddingValues(0.dp)) {
                        Text("Remove", color = muted, fontSize = 10.sp)
                    }
                }
            }
        }
        item { CardBox { Heading("Monthly overview", "ACTIVITY"); Spacer(Modifier.height(10.dp)); ActivityGrid(emptyList(), tasks) } }
    }
}

@Composable
private fun StatsScreen(habits: List<Habit>, tasks: List<Task>) {
    val month = monthKey(System.currentTimeMillis())
    val prev = previousMonth()
    val current = habits.sumOf { h -> h.dates.count { it.startsWith(month) } } +
        tasks.count { it.done && it.date.startsWith(month) }
    val previous = habits.sumOf { h -> h.dates.count { it.startsWith(prev) } } +
        tasks.count { it.done && it.date.startsWith(prev) }
    val change = if (previous == 0) null else (current - previous) * 100 / previous
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { PageTitle("Statistics", "Review your progress, without the pressure.") }
        item {
            CardBox {
                Eyebrow("THIS MONTH")
                Spacer(Modifier.height(8.dp))
                Text("$current", color = white, fontSize = 37.sp, fontWeight = FontWeight.Light)
                Text("completed habits and tasks", color = muted, fontSize = 11.sp)
                Spacer(Modifier.height(14.dp))
                Text(when {
                    change == null -> "Previous-month comparison appears when records are available."
                    change > 0 -> "↑ $change% compared with last month"
                    change < 0 -> "↓ ${-change}% compared with last month"
                    else -> "Same completion count as last month"
                }, color = Color(0xFFBDBDBD), fontSize = 12.sp)
            }
        }
        item {
            CardBox {
                Heading("Monthly activity", "COMPLETIONS")
                Spacer(Modifier.height(12.dp))
                MonthlyBars(habits, tasks)
                Text("Based on your saved completion records.", color = muted, fontSize = 10.sp)
            }
        }
        item {
            CardBox {
                Text("Your records", color = white, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                StatLine("Habits created", habits.size.toString())
                StatLine("Tasks created", tasks.size.toString())
                StatLine("Notes", "Stored offline")
            }
        }
    }
}

@Composable
private fun MonthlyBars(habits: List<Habit>, tasks: List<Task>) {
    val months = (0..5).map { back ->
        val c = (Calendar.getInstance().clone() as Calendar).apply { add(Calendar.MONTH, back - 5) }
        val key = SimpleDateFormat("yyyy-MM", Locale.US).format(c.time)
        val label = SimpleDateFormat("MMM", Locale.getDefault()).format(c.time)
        val count = habits.sumOf { h -> h.dates.count { it.startsWith(key) } } +
            tasks.count { it.done && it.date.startsWith(key) }
        label to count
    }
    val max = (months.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().height(125.dp), horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom) {
        months.forEach { (label, value) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom) {
                Text(value.toString(), color = muted, fontSize = 9.sp)
                Spacer(Modifier.height(5.dp))
                Box(Modifier.width(20.dp).height((16f + 65f * value / max).dp)
                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                    .background(if (value == 0) stroke else Color(0xFFBDBDBD)))
                Spacer(Modifier.height(6.dp))
                Text(label, color = muted, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun ActivityGrid(habits: List<Habit>, tasks: List<Task>) {
    val cal = Calendar.getInstance()
    val month = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    val count = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val offset = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }.get(Calendar.DAY_OF_WEEK) - 1
    val completed = mutableSetOf<String>()
    habits.forEach { completed.addAll(it.dates) }
    tasks.filter { it.done }.forEach { completed.add(it.date) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(6) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(7) { col ->
                    val day = row * 7 + col - offset + 1
                    if (day in 1..count) {
                        val key = "$month-${day.toString().padStart(2, '0')}"
                        val active = key in completed
                        Box(Modifier.weight(1f).aspectRatio(1f).clip(CircleShape)
                            .background(if (active) Color(0xFFBDBDBD) else raised),
                            contentAlignment = Alignment.Center) {
                            Text(day.toString(), color = if (active) bg else muted, fontSize = 9.sp)
                        }
                    } else Spacer(Modifier.weight(1f).aspectRatio(1f))
                }
            }
        }
    }
}

@Composable
private fun CalendarGrid(selected: String, onSelect: (String) -> Unit) {
    val c = Calendar.getInstance()
    val month = SimpleDateFormat("yyyy-MM", Locale.US).format(c.time)
    val days = c.getActualMaximum(Calendar.DAY_OF_MONTH)
    val offset = (c.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }.get(Calendar.DAY_OF_WEEK) - 1
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                Text(it, color = muted, fontSize = 10.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f))
            }
        }
        repeat(6) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val day = row * 7 + col - offset + 1
                    if (day in 1..days) {
                        val key = "$month-${day.toString().padStart(2, '0')}"
                        val active = selected == key
                        Box(Modifier.weight(1f).aspectRatio(1f).clip(CircleShape)
                            .background(if (active) white else Color.Transparent)
                            .clickable { onSelect(key) }, contentAlignment = Alignment.Center) {
                            Text(day.toString(), color = if (active) bg else white, fontSize = 11.sp)
                        }
                    } else Spacer(Modifier.weight(1f).aspectRatio(1f))
                }
            }
        }
    }
}

@Composable
private fun CardBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp)).background(card)
        .border(1.dp, stroke.copy(alpha = .75f), RoundedCornerShape(21.dp)).padding(16.dp), content = content)
}

@Composable private fun PageTitle(title: String, subtitle: String) {
    Column {
        Text(title, color = white, fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, color = muted, fontSize = 12.sp)
    }
}
@Composable private fun Heading(title: String, eyebrow: String) {
    Column {
        Eyebrow(eyebrow)
        Spacer(Modifier.height(3.dp))
        Text(title, color = white, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
@Composable private fun Eyebrow(text: String) {
    Text(text, color = muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
}
@Composable private fun EmptyText(text: String) {
    Spacer(Modifier.height(14.dp)); Text(text, color = muted, fontSize = 12.sp)
}
@Composable private fun EmptyCard(title: String, body: String) {
    CardBox {
        Text(title, color = white, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Text(body, color = muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
}
@Composable private fun Action(text: String, click: () -> Unit) {
    Text(text, color = white, fontSize = 11.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.clip(RoundedCornerShape(30.dp)).background(raised)
            .clickable { click() }.padding(horizontal = 13.dp, vertical = 9.dp))
}
@Composable private fun CheckRow(text: String, checked: Boolean, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { click() }.padding(top = 13.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Tick(checked, click)
        Spacer(Modifier.width(11.dp))
        Text(text, color = if (checked) muted else Color(0xFFBDBDBD), fontSize = 13.sp,
            modifier = Modifier.weight(1f))
    }
}
@Composable private fun Tick(checked: Boolean, click: () -> Unit) {
    Box(Modifier.size(23.dp).clip(CircleShape).border(1.dp, if (checked) white else muted, CircleShape)
        .background(if (checked) white else Color.Transparent).clickable { click() },
        contentAlignment = Alignment.Center) {
        if (checked) Text("✓", color = bg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
@Composable private fun Track(value: Float) {
    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(stroke)) {
        Box(Modifier.fillMaxWidth(value.coerceIn(0f, 1f)).fillMaxHeight().background(white))
    }
}
@Composable private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text(label, color = muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value, color = white, fontSize = 12.sp)
    }
}
@Composable private fun SearchInput(value: String, onChange: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(card)
        .border(1.dp, stroke, RoundedCornerShape(15.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text("⌕", color = muted, fontSize = 18.sp)
        Spacer(Modifier.width(8.dp))
        BasicTextField(value, onChange, Modifier.weight(1f), singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = white, fontSize = 13.sp),
            decorationBox = { inner ->
                if (value.isEmpty()) Text("Search notes", color = muted, fontSize = 13.sp)
                inner()
            })
    }
}
@Composable private fun EntryDialog(title: String, hint: String, action: String,
                                    dismiss: () -> Unit, save: (String) -> Unit) {
    var value by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = dismiss, containerColor = card,
        title = { Text(title, color = white) },
        text = {
            BasicTextField(value, { value = it },
                Modifier.fillMaxWidth().background(raised, RoundedCornerShape(10.dp)).padding(12.dp),
                textStyle = androidx.compose.ui.text.TextStyle(color = white, fontSize = 14.sp),
                decorationBox = { inner -> if (value.isEmpty()) Text(hint, color = muted); inner() })
        },
        confirmButton = { TextButton(onClick = { if (value.isNotBlank()) save(value.trim()) }) { Text(action, color = white) } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel", color = muted) } })
}
@Composable private fun NoteDialog(existing: Note?, dismiss: () -> Unit, save: (String, String) -> Unit) {
    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var body by remember(existing?.id) { mutableStateOf(existing?.body ?: "") }
    AlertDialog(onDismissRequest = dismiss, containerColor = card,
        title = { Text(if (existing == null) "New note" else "Edit note", color = white) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BasicTextField(title, { title = it }, Modifier.fillMaxWidth()
                    .background(raised, RoundedCornerShape(10.dp)).padding(12.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(color = white, fontSize = 15.sp),
                    decorationBox = { inner -> if (title.isEmpty()) Text("Title", color = muted); inner() })
                BasicTextField(body, { body = it }, Modifier.fillMaxWidth().heightIn(min = 130.dp)
                    .background(raised, RoundedCornerShape(10.dp)).padding(12.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(color = white, fontSize = 13.sp, lineHeight = 19.sp),
                    decorationBox = { inner -> if (body.isEmpty()) Text("Write your thoughts...", color = muted); inner() })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank() || body.isNotBlank()) save(title.ifBlank { "Untitled note" }.trim(), body.trim())
            }) { Text("Save", color = white) }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel", color = muted) } })
}

private fun today() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
private fun monthKey(time: Long) = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(time))
private fun previousMonth(): String {
    val c = Calendar.getInstance(); c.add(Calendar.MONTH, -1)
    return SimpleDateFormat("yyyy-MM", Locale.US).format(c.time)
}
private fun toggleHabit(list: MutableList<Habit>, id: Long) {
    val i = list.indexOfFirst { it.id == id }; if (i < 0) return
    val dates = list[i].dates.toMutableSet()
    if (!dates.add(today())) dates.remove(today())
    list[i] = list[i].copy(dates = dates)
}
private fun toggleTask(list: MutableList<Task>, id: Long) {
    val i = list.indexOfFirst { it.id == id }; if (i >= 0) list[i] = list[i].copy(done = !list[i].done)
}
private fun saveHabits(items: List<Habit>): String {
    val a = JSONArray()
    items.forEach { h -> val d = JSONArray(); h.dates.forEach { d.put(it) }
        a.put(JSONObject().put("id", h.id).put("title", h.title).put("dates", d)) }
    return a.toString()
}
private fun saveTasks(items: List<Task>): String {
    val a = JSONArray()
    items.forEach { a.put(JSONObject().put("id", it.id).put("title", it.title).put("date", it.date).put("done", it.done)) }
    return a.toString()
}
private fun saveNotes(items: List<Note>): String {
    val a = JSONArray()
    items.forEach { a.put(JSONObject().put("id", it.id).put("title", it.title).put("body", it.body)
        .put("time", it.time).put("pinned", it.pinned)) }
    return a.toString()
}
private fun readHabits(p: android.content.SharedPreferences): List<Habit> = try {
    val a = JSONArray(p.getString("habits", "[]") ?: "[]")
    List(a.length()) { i ->
        val o = a.getJSONObject(i); val d = o.optJSONArray("dates") ?: JSONArray()
        Habit(o.optLong("id"), o.optString("title"), List(d.length()) { j -> d.optString(j) }.toSet())
    }
} catch (_: Exception) { emptyList() }
private fun readTasks(p: android.content.SharedPreferences): List<Task> = try {
    val a = JSONArray(p.getString("tasks", "[]") ?: "[]")
    List(a.length()) { i -> val o = a.getJSONObject(i)
        Task(o.optLong("id"), o.optString("title"), o.optString("date", today()), o.optBoolean("done")) }
} catch (_: Exception) { emptyList() }
private fun readNotes(p: android.content.SharedPreferences): List<Note> = try {
    val a = JSONArray(p.getString("notes", "[]") ?: "[]")
    List(a.length()) { i -> val o = a.getJSONObject(i)
        Note(o.optLong("id"), o.optString("title"), o.optString("body"), o.optLong("time"), o.optBoolean("pinned")) }
} catch (_: Exception) { emptyList() }
