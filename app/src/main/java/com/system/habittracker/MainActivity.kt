
package com.system.habittracker

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

private val Black = Color(0xFF090909)
private val Panel = Color(0xFF191919)
private val Panel2 = Color(0xFF242424)
private val White = Color(0xFFF4F4F4)
private val Grey = Color(0xFF929292)

data class Task(
    val id: String,
    val title: String,
    val detail: String,
    val date: String,
    val time: String,
    val done: Boolean = false
)

data class Note(
    val id: String,
    val title: String,
    val body: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SystemApp(this) }
    }
}

private fun today(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private fun moveDate(date: String, amount: Int): String {
    val c = Calendar.getInstance()
    c.time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date) ?: Date()
    c.add(Calendar.DAY_OF_YEAR, amount)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.time)
}

private fun prettyDate(date: String): String {
    return try {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date)
        SimpleDateFormat("EEEE, d MMMM", Locale.US).format(d!!)
    } catch (_: Exception) { date }
}

@Composable
fun SystemApp(context: Context) {
    val prefs = remember {
        context.getSharedPreferences("system_4", Context.MODE_PRIVATE)
    }

    val tasks = remember {
        mutableStateListOf<Task>().apply {
            try {
                val a = JSONArray(prefs.getString("tasks", "[]"))
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    add(Task(
                        o.getString("id"), o.getString("title"),
                        o.optString("detail"), o.getString("date"),
                        o.optString("time"), o.optBoolean("done")
                    ))
                }
            } catch (_: Exception) {}
        }
    }

    val notes = remember {
        mutableStateListOf<Note>().apply {
            try {
                val a = JSONArray(prefs.getString("notes", "[]"))
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    add(Note(o.getString("id"), o.getString("title"), o.getString("body")))
                }
            } catch (_: Exception) {}
        }
    }

    val habits = remember {
        mutableStateListOf<String>().apply {
            try {
                val a = JSONArray(prefs.getString("habits", "[]"))
                for (i in 0 until a.length()) add(a.getString(i))
            } catch (_: Exception) {}
        }
    }

    val history = remember {
        mutableStateMapOf<String, Int>().apply {
            try {
                val o = JSONObject(prefs.getString("history", "{}"))
                val keys = o.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, o.optInt(k))
                }
            } catch (_: Exception) {}
        }
    }

    val habitChecks = remember {
        mutableStateListOf<String>().apply {
            try {
                val a = JSONArray(prefs.getString("habit_checks", "[]"))
                for (i in 0 until a.length()) add(a.getString(i))
            } catch (_: Exception) {}
        }
    }

    var page by remember { mutableStateOf("Today") }
    var selectedDate by remember { mutableStateOf(today()) }
    var dark by remember { mutableStateOf(true) }
    var animations by remember { mutableStateOf(true) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var editingNote by remember { mutableStateOf<Note?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showHabitDialog by remember { mutableStateOf(false) }
    var habitName by remember { mutableStateOf("") }

    val bg = if (dark) Black else Color(0xFFF1F1F1)
    val card = if (dark) Panel else Color.White
    val fg = if (dark) White else Color(0xFF171717)
    val muted = if (dark) Grey else Color(0xFF666666)

    fun saveAll() {
        val taskArray = JSONArray()
        tasks.forEach {
            taskArray.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("detail", it.detail)
                put("date", it.date)
                put("time", it.time)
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
        val habitArray = JSONArray()
        habits.forEach { habitArray.put(it) }
        val checkArray = JSONArray()
        habitChecks.forEach { checkArray.put(it) }
        val historyObject = JSONObject()
        history.forEach { (k, v) -> historyObject.put(k, v) }

        prefs.edit()
            .putString("tasks", taskArray.toString())
            .putString("notes", noteArray.toString())
            .putString("habits", habitArray.toString())
            .putString("habit_checks", checkArray.toString())
            .putString("history", historyObject.toString())
            .apply()
    }

    fun recordProgress(date: String, amount: Int) {
        history[date] = maxOf(0, (history[date] ?: 0) + amount)
        saveAll()
    }

    fun toggleTask(task: Task) {
        val index = tasks.indexOfFirst { it.id == task.id }
        if (index >= 0) {
            val updated = task.copy(done = !task.done)
            tasks[index] = updated
            recordProgress(task.date, if (updated.done) 1 else -1)
        }
    }

    fun toggleHabit(habit: String) {
        val key = "$selectedDate|$habit"
        if (habitChecks.contains(key)) {
            habitChecks.remove(key)
            recordProgress(selectedDate, -1)
        } else {
            habitChecks.add(key)
            recordProgress(selectedDate, 1)
        }
        saveAll()
    }

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = bg) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("SYSTEM", color = fg, fontSize = 25.sp,
                            fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                        Text("YOUR PERSONAL SPACE", color = muted,
                            fontSize = 9.sp, letterSpacing = 2.sp)
                    }
                    Text("●", color = fg, fontSize = 15.sp)
                }

                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        if (animations) {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                        } else {
                            EnterTransition.None togetherWith ExitTransition.None
                        }
                    },
                    label = "page"
                ) { current ->
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (current) {
                            "Today" -> TodayScreen(
                                tasks, selectedDate, card, fg, muted,
                                onAdd = { editingTask = null; showTaskDialog = true },
                                onToggle = { toggleTask(it) },
                                onEdit = { editingTask = it; showTaskDialog = true },
                                onDelete = {
                                    if (it.done) recordProgress(it.date, -1)
                                    tasks.remove(it); saveAll()
                                },
                                onNotes = { page = "Notes" }
                            )
                            "Calendar" -> CalendarScreen(
                                tasks, selectedDate, card, fg, muted,
                                onDate = { selectedDate = it },
                                onAdd = { editingTask = null; showTaskDialog = true },
                                onToggle = { toggleTask(it) },
                                onEdit = { editingTask = it; showTaskDialog = true },
                                onDelete = {
                                    if (it.done) recordProgress(it.date, -1)
                                    tasks.remove(it); saveAll()
                                }
                            )
                            "Stats" -> StatsScreen(history, tasks, card, fg, muted)
                            "Habits" -> HabitsScreen(
                                habits, habitChecks, selectedDate, card, fg, muted,
                                onAdd = { showHabitDialog = true },
                                onToggle = { toggleHabit(it) },
                                onDelete = { habits.remove(it); saveAll() }
                            )
                            "Notes" -> NotesScreen(
                                notes, card, fg, muted,
                                onAdd = { editingNote = null; showNoteDialog = true },
                                onEdit = { editingNote = it; showNoteDialog = true },
                                onDelete = { notes.remove(it); saveAll() }
                            )
                            else -> SettingsScreen(
                                dark, animations, fg, muted,
                                onTheme = { dark = it },
                                onAnimations = { animations = it }
                            )
                        }
                    }
                }

                // Glossy floating navigation dock
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
                        .shadow(14.dp, RoundedCornerShape(28.dp))
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    if (dark) Color(0xFF353535) else Color.White,
                                    if (dark) Color(0xFF171717) else Color(0xFFDADADA)
                                )
                            )
                        )
                        .border(1.dp, if (dark) Color(0xFF555555) else Color.White,
                            RoundedCornerShape(28.dp))
                        .padding(vertical = 9.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Today", "Calendar", "Stats", "Habits", "Notes", "Settings").forEach {
                        val active = page == it
                        Column(
                            Modifier.weight(1f).clickable { page = it }
                                .padding(vertical = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                when (it) {
                                    "Today" -> "⌂"
                                    "Calendar" -> "▦"
                                    "Stats" -> "▥"
                                    "Habits" -> "◉"
                                    "Notes" -> "▤"
                                    else -> "⚙"
                                },
                                color = if (active) fg else muted,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(it, color = if (active) fg else muted, fontSize = 8.sp)
                        }
                    }
                }
            }
        }
    }

    if (showTaskDialog) {
        TaskDialog(
            initial = editingTask,
            initialDate = selectedDate,
            onDismiss = { showTaskDialog = false },
            onSave = { title, detail, date, time ->
                val old = editingTask
                if (old == null) {
                    tasks.add(Task(UUID.randomUUID().toString(), title, detail, date, time))
                } else {
                    val index = tasks.indexOfFirst { it.id == old.id }
                    if (index >= 0) {
                        if (old.done && old.date != date) recordProgress(old.date, -1)
                        if (!old.done && date != old.date) {
                            tasks[index] = old.copy(title = title, detail = detail, date = date, time = time)
                        } else {
                            tasks[index] = old.copy(title = title, detail = detail, date = date, time = time)
                        }
                    }
                }
                saveAll()
                showTaskDialog = false
            }
        )
    }

    if (showNoteDialog) {
        NoteDialog(
            initial = editingNote,
            onDismiss = { showNoteDialog = false },
            onSave = { title, body ->
                val old = editingNote
                if (old == null) {
                    notes.add(Note(UUID.randomUUID().toString(), title, body))
                } else {
                    val index = notes.indexOfFirst { it.id == old.id }
                    if (index >= 0) notes[index] = old.copy(title = title, body = body)
                }
                saveAll()
                showNoteDialog = false
            }
        )
    }

    if (showHabitDialog) {
        var value by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showHabitDialog = false },
            containerColor = Panel,
            title = { Text("New habit", color = White) },
            text = {
                OutlinedTextField(value, { value = it },
                    label = { Text("Habit name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (value.isNotBlank()) {
                        habits.add(value.trim())
                        saveAll()
                    }
                    showHabitDialog = false
                }) { Text("SAVE", color = White) }
            },
            dismissButton = {
                TextButton(onClick = { showHabitDialog = false }) {
                    Text("CANCEL", color = Grey)
                }
            }
        )
    }
}

@Composable
fun PageTitle(title: String, subtitle: String, fg: Color, muted: Color) {
    Column(Modifier.padding(bottom = 18.dp)) {
        Text(title, color = fg, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = muted, fontSize = 12.sp)
    }
}

@Composable
fun TaskCard(
    task: Task,
    card: Color,
    fg: Color,
    muted: Color,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp)
            .clip(RoundedCornerShape(17.dp)).background(card).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = task.done,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = fg,
                uncheckedColor = muted,
                checkmarkColor = Black
            )
        )
        Column(Modifier.weight(1f).padding(start = 5.dp)) {
            Text(task.title, color = fg, fontWeight = FontWeight.SemiBold,
                textDecoration = if (task.done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null)
            if (task.detail.isNotBlank()) Text(task.detail, color = muted, fontSize = 11.sp)
            Text("${task.date}  •  ${task.time}", color = muted, fontSize = 10.sp)
        }
        Text("Edit", color = muted, fontSize = 11.sp,
            modifier = Modifier.clickable { onEdit() }.padding(5.dp))
        Text("×", color = muted, fontSize = 20.sp,
            modifier = Modifier.clickable { onDelete() }.padding(5.dp))
    }
}

@Composable
fun TodayScreen(
    tasks: List<Task>, date: String, card: Color, fg: Color, muted: Color,
    onAdd: () -> Unit, onToggle: (Task) -> Unit, onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit, onNotes: () -> Unit
) {
    val todayTasks = tasks.filter { it.date == today() }
    val done = todayTasks.count { it.done }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        PageTitle("Today", prettyDate(today()), fg, muted)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(card).padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("DAILY PROGRESS", color = muted, fontSize = 10.sp, letterSpacing = 2.sp)
                Text("$done / ${todayTasks.size}", color = fg, fontSize = 30.sp,
                    fontWeight = FontWeight.Bold)
                Text("Tasks completed", color = muted, fontSize = 11.sp)
            }
            Box(Modifier.size(65.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { if (todayTasks.isEmpty()) 0f else done.toFloat() / todayTasks.size },
                    color = fg, trackColor = Panel2, strokeWidth = 5.dp
                )
                Text("${if (todayTasks.isEmpty()) 0 else done * 100 / todayTasks.size}%",
                    color = fg, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("YOUR TASKS", color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("+ ADD TASK", color = fg, fontSize = 11.sp,
                modifier = Modifier.clickable { onAdd() })
        }
        Spacer(Modifier.height(8.dp))
        if (todayTasks.isEmpty()) {
            EmptyMessage("Nothing scheduled for today.", fg, muted)
        } else {
            todayTasks.forEach {
                TaskCard(it, card, fg, muted, { onToggle(it) }, { onEdit(it) }, { onDelete(it) })
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(card).clickable { onNotes() }.padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Open your notes", color = fg, fontWeight = FontWeight.SemiBold)
            Text("→", color = muted)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun CalendarScreen(
    tasks: List<Task>, date: String, card: Color, fg: Color, muted: Color,
    onDate: (String) -> Unit, onAdd: () -> Unit,
    onToggle: (Task) -> Unit, onEdit: (Task) -> Unit, onDelete: (Task) -> Unit
) {
    val selectedTasks = tasks.filter { it.date == date }.sortedBy { it.time }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        PageTitle("Calendar", "Your schedule", fg, muted)
        Row(
            Modifier.fillMaxWidth().padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("‹", color = fg, fontSize = 27.sp,
                modifier = Modifier.clickable { onDate(moveDate(date, -1)) })
            Text(prettyDate(date), color = fg, fontWeight = FontWeight.SemiBold)
            Text("›", color = fg, fontSize = 27.sp,
                modifier = Modifier.clickable { onDate(moveDate(date, 1)) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(-2, -1, 0, 1, 2).forEach { offset ->
                val d = moveDate(date, offset)
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                        .background(if (d == date) Panel2 else card)
                        .clickable { onDate(d) }.padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(d.takeLast(2), color = fg, fontWeight = FontWeight.Bold)
                    Text(
                        try {
                            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(d)!!
                            SimpleDateFormat("EE", Locale.US).format(parsed)
                        } catch (_: Exception) { "" },
                        color = muted, fontSize = 10.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("SCHEDULE", color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("+ ADD", color = fg, fontSize = 11.sp,
                modifier = Modifier.clickable { onAdd() })
        }
        Spacer(Modifier.height(8.dp))
        if (selectedTasks.isEmpty()) {
            EmptyMessage("No events for this date.", fg, muted)
        } else {
            LazyColumn {
                items(selectedTasks, key = { it.id }) {
                    TaskCard(it, card, fg, muted,
                        { onToggle(it) }, { onEdit(it) }, { onDelete(it) })
                }
            }
        }
    }
}

@Composable
fun StatsScreen(
    history: Map<String, Int>, tasks: List<Task>,
    card: Color, fg: Color, muted: Color
) {
    var range by remember { mutableStateOf("Week") }
    val count = tasks.count { it.done }
    val values = remember(history.toMap(), range) {
        val c = Calendar.getInstance()
        val number = when (range) {
            "Day" -> 7
            "Week" -> 7
            else -> 6
        }
        val result = mutableListOf<Pair<String, Int>>()
        for (i in number - 1 downTo 0) {
            c.time = Date()
            when (range) {
                "Day" -> c.add(Calendar.DAY_OF_YEAR, -i)
                "Week" -> c.add(Calendar.DAY_OF_YEAR, -i * 7)
                else -> c.add(Calendar.MONTH, -i)
            }
            val key = if (range == "Month") {
                SimpleDateFormat("yyyy-MM", Locale.US).format(c.time)
            } else {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.time)
            }
            val value = if (range == "Month") {
                history.filterKeys { it.startsWith(key) }.values.sum()
            } else history[key] ?: 0
            result.add(
                (if (range == "Month") SimpleDateFormat("MMM", Locale.US).format(c.time)
                else SimpleDateFormat("dd", Locale.US).format(c.time)) to value
            )
        }
        result
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        PageTitle("Statistics", "Your progress over time", fg, muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Day", "Week", "Month").forEach {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(13.dp))
                        .background(if (range == it) Panel2 else card)
                        .clickable { range = it }.padding(12.dp),
                    contentAlignment = Alignment.Center
                ) { Text(it, color = fg, fontSize = 12.sp) }
            }
        }
        Spacer(Modifier.height(18.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(card).padding(16.dp)
        ) {
            Text("COMPLETION HISTORY", color = muted, fontSize = 10.sp, letterSpacing = 2.sp)
            Text("Your activity", color = fg, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.fillMaxWidth().height(150.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                val maxValue = maxOf(1, values.maxOfOrNull { it.second } ?: 1)
                values.forEach { (label, value) ->
                    Column(
                        Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text("$value", color = muted, fontSize = 9.sp)
                        Spacer(Modifier.height(5.dp))
                        Box(
                            Modifier.fillMaxWidth(0.65f)
                                .fillMaxHeight((value.toFloat() / maxValue).coerceAtLeast(0.035f))
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(
                                    Brush.verticalGradient(listOf(White, Color(0xFF777777)))
                                )
                        )
                        Spacer(Modifier.height(7.dp))
                        Text(label, color = muted, fontSize = 9.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Bars show completed tasks and habits saved on each date.",
                color = muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(15.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("ALL-TIME TASKS", "$count", card, fg, muted, Modifier.weight(1f))
            StatCard("RECORDED DAYS", "${history.size}", card, fg, muted, Modifier.weight(1f))
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
fun StatCard(
    label: String, value: String, card: Color, fg: Color, muted: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier.clip(RoundedCornerShape(17.dp)).background(card).padding(15.dp)) {
        Text(label, color = muted, fontSize = 9.sp)
        Text(value, color = fg, fontSize = 25.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun HabitsScreen(
    habits: List<String>, checks: List<String>, date: String,
    card: Color, fg: Color, muted: Color,
    onAdd: () -> Unit, onToggle: (String) -> Unit, onDelete: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        PageTitle("Habits", prettyDate(date), fg, muted)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("YOUR ROUTINE", color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("+ ADD HABIT", color = fg, fontSize = 11.sp,
                modifier = Modifier.clickable { onAdd() })
        }
        Spacer(Modifier.height(12.dp))
        if (habits.isEmpty()) EmptyMessage("Add a habit to begin.", fg, muted)
        LazyColumn {
            items(habits) { habit ->
                val checked = checks.contains("$date|$habit")
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(16.dp)).background(card)
                        .clickable { onToggle(habit) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked, { onToggle(habit) })
                    Text(habit, color = fg, modifier = Modifier.weight(1f))
                    Text(if (checked) "DONE" else "PENDING", color = muted, fontSize = 9.sp)
                    Text("×", color = muted, modifier = Modifier.clickable { onDelete(habit) }.padding(8.dp))
                }
            }
        }
    }
}

@Composable
fun NotesScreen(
    notes: List<Note>, card: Color, fg: Color, muted: Color,
    onAdd: () -> Unit, onEdit: (Note) -> Unit, onDelete: (Note) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        PageTitle("Notes", "Your thoughts and ideas", fg, muted)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("SAVED NOTES", color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("+ NEW NOTE", color = fg, fontSize = 11.sp,
                modifier = Modifier.clickable { onAdd() })
        }
        Spacer(Modifier.height(10.dp))
        if (notes.isEmpty()) EmptyMessage("Your notes will appear here.", fg, muted)
        LazyColumn {
            items(notes, key = { it.id }) { note ->
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(16.dp)).background(card)
                        .clickable { onEdit(note) }.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(note.title, color = fg, fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f))
                        Text("×", color = muted, modifier = Modifier.clickable { onDelete(note) })
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(note.body, color = muted, fontSize = 12.sp, maxLines = 4)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    dark: Boolean, animations: Boolean, fg: Color, muted: Color,
    onTheme: (Boolean) -> Unit, onAnimations: (Boolean) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        PageTitle("Settings", "Make SYSTEM yours", fg, muted)
        SettingRow("Dark appearance", "Use the dark interface", dark, fg, muted, onTheme)
        SettingRow("Animations", "Enable page transitions", animations, fg, muted, onAnimations)
        Spacer(Modifier.height(20.dp))
        Text("SYSTEM 4.0", color = muted, fontSize = 11.sp, letterSpacing = 2.sp)
        Text("Minimal. Focused. Yours.", color = fg, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Text("Your information is stored locally on this device.",
            color = muted, fontSize = 11.sp)
    }
}

@Composable
fun SettingRow(
    title: String, subtitle: String, checked: Boolean,
    fg: Color, muted: Color, onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.dp)
            .clip(RoundedCornerShape(16.dp)).background(Panel).padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = fg, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = muted, fontSize = 10.sp)
        }
        Switch(checked, onChange)
    }
}

@Composable
fun EmptyMessage(message: String, fg: Color, muted: Color) {
    Box(
        Modifier.fillMaxWidth().padding(vertical = 25.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, color = muted, fontSize = 12.sp)
    }
}

@Composable
fun TaskDialog(
    initial: Task?,
    initialDate: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var detail by remember { mutableStateOf(initial?.detail ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: initialDate) }
    var time by remember { mutableStateOf(initial?.time ?: "09:00") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text(if (initial == null) "New task" else "Edit task", color = White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Task title") }, singleLine = true)
                OutlinedTextField(detail, { detail = it }, label = { Text("Description") })
                OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(time, { time = it }, label = { Text("Time") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank() && date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                    onSave(title.trim(), detail.trim(), date, time.trim())
                }
            }) { Text("SAVE", color = White) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = Grey) }
        }
    )
}

@Composable
fun NoteDialog(
    initial: Note?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var body by remember { mutableStateOf(initial?.body ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text(if (initial == null) "New note" else "Edit note", color = White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(body, { body = it }, label = { Text("Write your note") }, minLines = 4)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) onSave(title.trim(), body.trim())
            }) { Text("SAVE", color = White) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = Grey) }
        }
    )
}
