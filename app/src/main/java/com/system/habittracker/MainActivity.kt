
package com.system.habittracker

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val Bg = Color(0xFF0B0A10)
private val Surface = Color(0xFF171520)
private val Purple = Color(0xFFAA7BFF)
private val Muted = Color(0xFF9993A8)
private val White = Color(0xFFF5F1FC)

data class Task(
    val title: String,
    val description: String,
    val date: String,
    val time: String,
    val done: Boolean = false
)

data class Note(val title: String, val body: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Bg,
                    surface = Surface,
                    primary = Purple
                )
            ) {
                SystemApp(this)
            }
        }
    }
}

private fun todayKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Calendar.getInstance().time)

private fun loadTasks(context: Context): MutableList<Task> {
    val result = mutableListOf<Task>()
    val raw = context.getSharedPreferences("system_v3", 0)
        .getString("tasks", "[]") ?: "[]"
    try {
        val array = JSONArray(raw)
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            result.add(Task(
                o.optString("title"),
                o.optString("description"),
                o.optString("date"),
                o.optString("time"),
                o.optBoolean("done")
            ))
        }
    } catch (_: Exception) {}
    return result
}

private fun saveTasks(context: Context, tasks: List<Task>) {
    val array = JSONArray()
    tasks.forEach {
        array.put(JSONObject().apply {
            put("title", it.title)
            put("description", it.description)
            put("date", it.date)
            put("time", it.time)
            put("done", it.done)
        })
    }
    context.getSharedPreferences("system_v3", 0)
        .edit().putString("tasks", array.toString()).apply()
}

private fun loadNotes(context: Context): MutableList<Note> {
    val result = mutableListOf<Note>()
    val raw = context.getSharedPreferences("system_v3", 0)
        .getString("notes", "[]") ?: "[]"
    try {
        val array = JSONArray(raw)
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            result.add(Note(o.optString("title"), o.optString("body")))
        }
    } catch (_: Exception) {}
    return result
}

private fun saveNotes(context: Context, notes: List<Note>) {
    val array = JSONArray()
    notes.forEach {
        array.put(JSONObject().apply {
            put("title", it.title)
            put("body", it.body)
        })
    }
    context.getSharedPreferences("system_v3", 0)
        .edit().putString("notes", array.toString()).apply()
}

@Composable
fun SystemApp(context: Context) {
    var loading by remember { mutableStateOf(true) }
    var page by remember { mutableStateOf("Home") }

    val tasks = remember { mutableStateListOf<Task>().apply { addAll(loadTasks(context)) } }
    val notes = remember { mutableStateListOf<Note>().apply { addAll(loadNotes(context)) } }
    val habits = remember {
        mutableStateListOf("Read", "Study", "Exercise", "Plan tomorrow")
    }
    val completedHabits = remember { mutableStateListOf<String>() }

    LaunchedEffect(Unit) {
        delay(1800)
        loading = false
    }

    Box(Modifier.fillMaxSize().background(Bg)) {
        AnimatedContent(
            targetState = loading,
            transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(400)) },
            label = "startup"
        ) { isLoading ->
            if (isLoading) {
                LoadingScreen()
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("SYSTEM", color = White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                            Text("YOUR PERSONAL WORKSPACE", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
                        }
                        Box(
                            Modifier.size(42.dp).clip(CircleShape).background(Surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Bolt, null, tint = Purple)
                        }
                    }

                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (page) {
                            "Home" -> HomePage(
                                tasks, completedHabits.size, habits.size,
                                onTasks = { page = "Tasks" },
                                onCalendar = { page = "Calendar" }
                            )
                            "Calendar" -> CalendarPage(tasks)
                            "Tasks" -> TasksPage(tasks) {
                                saveTasks(context, tasks)
                            }
                            "Notes" -> NotesPage(notes) {
                                saveNotes(context, notes)
                            }
                            "Habits" -> HabitsPage(habits, completedHabits)
                            "Insights" -> InsightsPage(tasks, completedHabits.size, habits.size)
                            "Settings" -> SettingsPage()
                        }
                    }

                    NavigationBar(
                        containerColor = Surface,
                        contentColor = Muted
                    ) {
                        val destinations = listOf(
                            "Home" to Icons.Default.Home,
                            "Calendar" to Icons.Default.CalendarMonth,
                            "Tasks" to Icons.Default.CheckCircle,
                            "Notes" to Icons.Default.EditNote,
                            "Habits" to Icons.Default.Favorite,
                            "Insights" to Icons.Default.BarChart,
                            "Settings" to Icons.Default.Settings
                        )
                        destinations.forEach { (name, icon) ->
                            NavigationBarItem(
                                selected = page == name,
                                onClick = { page = name },
                                icon = { Icon(icon, contentDescription = name) },
                                label = { Text(name, fontSize = 9.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Purple,
                                    selectedTextColor = Purple,
                                    indicatorColor = Purple.copy(alpha = 0.15f),
                                    unselectedIconColor = Muted,
                                    unselectedTextColor = Muted
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LoadingScreen() {
    val infinite = rememberInfiniteTransition(label = "loading")
    val progress by infinite.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            tween(1100, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "progress"
    )
    Column(
        Modifier.fillMaxSize().background(Bg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("SYSTEM", color = Purple, fontSize = 38.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
        Spacer(Modifier.height(12.dp))
        Text("BUILD YOUR DAY. CONTROL YOUR SYSTEM.", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(42.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.width(190.dp).height(3.dp).clip(CircleShape),
            color = Purple,
            trackColor = Surface
        )
        Spacer(Modifier.height(14.dp))
        Text("INITIALIZING YOUR WORKSPACE...", color = Muted, fontSize = 9.sp)
    }
}

@Composable
fun SectionTitle(title: String, subtitle: String = "") {
    Column(Modifier.padding(bottom = 18.dp)) {
        Text(title, color = White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        if (subtitle.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(bottom = 12.dp)
            .clip(RoundedCornerShape(18.dp)).background(Surface).padding(16.dp),
        content = content
    )
}

@Composable
fun HomePage(
    tasks: List<Task>,
    doneHabits: Int,
    totalHabits: Int,
    onTasks: () -> Unit,
    onCalendar: () -> Unit
) {
    val date = SimpleDateFormat("EEEE, dd MMMM", Locale.getDefault()).format(Calendar.getInstance().time)
    val pending = tasks.count { !it.done }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        item {
            Text(date.uppercase(), color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(8.dp))
            Text("Stay focused.", color = White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Make today count.", color = Muted, fontSize = 14.sp)
            Spacer(Modifier.height(22.dp))
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("TASKS LEFT", "$pending", Modifier.weight(1f))
                StatCard("HABITS DONE", "$doneHabits/$totalHabits", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }
        item {
            Panel {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Upcoming tasks", color = White, fontWeight = FontWeight.SemiBold)
                    Text("VIEW ALL  →", color = Purple, fontSize = 10.sp,
                        modifier = Modifier.clickable { onTasks() })
                }
                Spacer(Modifier.height(12.dp))
                val upcoming = tasks.filter { !it.done }.take(3)
                if (upcoming.isEmpty()) Text("No upcoming tasks. Enjoy the space.", color = Muted, fontSize = 12.sp)
                upcoming.forEach {
                    Text("○  ${it.title}", color = White, fontSize = 13.sp, modifier = Modifier.padding(vertical = 5.dp))
                    Text("     ${it.date}  •  ${it.time}", color = Muted, fontSize = 10.sp)
                }
            }
        }
        item {
            Panel {
                Text("Quick access", color = White, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickButton("Calendar", Icons.Default.CalendarMonth, Modifier.weight(1f), onCalendar)
                    QuickButton("Tasks", Icons.Default.CheckCircle, Modifier.weight(1f), onTasks)
                }
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Surface).padding(15.dp)) {
        Text(label, color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(9.dp))
        Text(value, color = Purple, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun QuickButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, action: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(Bg)
            .clickable { action() }.padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = Purple)
        Spacer(Modifier.height(6.dp))
        Text(label, color = White, fontSize = 11.sp)
    }
}

@Composable
fun TasksPage(tasks: MutableList<Task>, save: () -> Unit) {
    var showDialog by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayKey()) }
    var time by remember { mutableStateOf("09:00") }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Tasks", "Plan it. Do it. Complete it.")
            Button(onClick = { showDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                Icon(Icons.Default.Add, null)
                Text(" Add")
            }
        }
        if (tasks.isEmpty()) {
            Text("Nothing here yet. Add your first task.", color = Muted, fontSize = 13.sp)
        } else {
            LazyColumn {
                items(tasks.toList()) { task ->
                    Panel {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = task.done,
                                onCheckedChange = {
                                    val index = tasks.indexOf(task)
                                    if (index >= 0) tasks[index] = task.copy(done = it)
                                    save()
                                },
                                colors = CheckboxDefaults.colors(checkedColor = Purple)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(task.title, color = if (task.done) Muted else White, fontWeight = FontWeight.SemiBold)
                                Text("${task.date}  •  ${task.time}", color = Muted, fontSize = 10.sp)
                                if (task.description.isNotBlank()) Text(task.description, color = Muted, fontSize = 11.sp)
                            }
                            IconButton(onClick = { tasks.remove(task); save() }) {
                                Icon(Icons.Default.DeleteOutline, null, tint = Muted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = Surface,
            title = { Text("New task", color = White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SystemField(title, { title = it }, "Task name")
                    SystemField(description, { description = it }, "Description")
                    SystemField(date, { date = it }, "Date: YYYY-MM-DD")
                    SystemField(time, { time = it }, "Time: HH:MM")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        tasks.add(Task(title.trim(), description.trim(), date.trim(), time.trim()))
                        save()
                        title = ""; description = ""; date = todayKey(); time = "09:00"
                        showDialog = false
                    }
                }) { Text("SAVE", color = Purple) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("CANCEL", color = Muted) } }
        )
    }
}

@Composable
fun CalendarPage(tasks: List<Task>) {
    var monthOffset by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(todayKey()) }
    val cal = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, monthOffset)
    }
    val monthName = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    val firstDay = cal.get(Calendar.DAY_OF_WEEK) - 1
    val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = List(firstDay) { 0 } + (1..days).toList()
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        SectionTitle("Calendar", "Your month, organised.")
        Panel {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { monthOffset-- }) { Icon(Icons.Default.ChevronLeft, null, tint = Purple) }
                Text(monthName, color = White, fontWeight = FontWeight.Bold)
                IconButton(onClick = { monthOffset++ }) { Icon(Icons.Default.ChevronRight, null, tint = Purple) }
            }
            Row(Modifier.fillMaxWidth()) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(it, color = Muted, fontSize = 11.sp)
                    }
                }
            }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    (week + List(7 - week.size) { 0 }).forEach { day ->
                        Box(
                            Modifier.weight(1f).padding(vertical = 5.dp).aspectRatio(1f)
                                .clip(CircleShape)
                                .background(
                                    if (day > 0 && selected == SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(
                                            Calendar.getInstance().apply {
                                                set(Calendar.YEAR, cal.get(Calendar.YEAR))
                                                set(Calendar.MONTH, cal.get(Calendar.MONTH))
                                                set(Calendar.DAY_OF_MONTH, day)
                                            }.time
                                        )
                                    ) Purple else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (day > 0) {
                                Text(
                                    "$day",
                                    color = if (selected == SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(
                                            Calendar.getInstance().apply {
                                                set(Calendar.YEAR, cal.get(Calendar.YEAR))
                                                set(Calendar.MONTH, cal.get(Calendar.MONTH))
                                                set(Calendar.DAY_OF_MONTH, day)
                                            }.time
                                        )
                                    ) Bg else White,
                                    modifier = Modifier.clickable {
                                        selected = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(
                                            Calendar.getInstance().apply {
                                                set(Calendar.YEAR, cal.get(Calendar.YEAR))
                                                set(Calendar.MONTH, cal.get(Calendar.MONTH))
                                                set(Calendar.DAY_OF_MONTH, day)
                                            }.time
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        Text("TASKS ON $selected", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(10.dp))
        val selectedTasks = tasks.filter { it.date == selected }
        if (selectedTasks.isEmpty()) Text("No tasks for this date.", color = Muted, fontSize = 12.sp)
        else selectedTasks.forEach {
            Panel {
                Text(it.title, color = White, fontWeight = FontWeight.SemiBold)
                Text("${it.time}  •  ${it.description}", color = Muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun NotesPage(notes: MutableList<Note>, save: () -> Unit) {
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableIntStateOf(-1) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Notes", "Keep your thoughts in one place.")
            Button(onClick = {
                editing = -1; title = ""; body = ""; showDialog = true
            }, colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                Icon(Icons.Default.Add, null)
                Text(" Add")
            }
        }
        if (notes.isEmpty()) Text("Your notebook is empty. Create a note.", color = Muted, fontSize = 13.sp)
        LazyColumn {
            items(notes.toList()) { note ->
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable {
                            editing = notes.indexOf(note)
                            title = note.title; body = note.body; showDialog = true
                        }) {
                            Text(note.title, color = White, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(5.dp))
                            Text(note.body, color = Muted, fontSize = 12.sp, maxLines = 3)
                        }
                        IconButton(onClick = { notes.remove(note); save() }) {
                            Icon(Icons.Default.DeleteOutline, null, tint = Muted)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = Surface,
            title = { Text(if (editing < 0) "New note" else "Edit note", color = White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SystemField(title, { title = it }, "Title")
                    SystemField(body, { body = it }, "Write your note")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        val note = Note(title.trim(), body.trim())
                        if (editing < 0) notes.add(note)
                        else if (editing < notes.size) notes[editing] = note
                        save()
                        showDialog = false
                    }
                }) { Text("SAVE", color = Purple) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("CANCEL", color = Muted) } }
        )
    }
}

@Composable
fun HabitsPage(habits: MutableList<String>, completed: MutableList<String>) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        SectionTitle("Habits", "Small actions. Consistent progress.")
        habits.forEach { habit ->
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = completed.contains(habit),
                        onCheckedChange = {
                            if (it) completed.add(habit) else completed.remove(habit)
                        },
                        colors = CheckboxDefaults.colors(checkedColor = Purple)
                    )
                    Text(habit, color = White, modifier = Modifier.weight(1f))
                    if (completed.contains(habit)) Icon(Icons.Default.CheckCircle, null, tint = Purple)
                }
            }
        }
        Text("${completed.size} of ${habits.size} habits completed today", color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun InsightsPage(tasks: List<Task>, done: Int, total: Int) {
    val finished = tasks.count { it.done }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        SectionTitle("Insights", "A simple look at your progress.")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("TOTAL TASKS", "${tasks.size}", Modifier.weight(1f))
            StatCard("COMPLETED", "$finished", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Panel {
            Text("Task completion", color = White, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            val fraction = if (tasks.isEmpty()) 0f else finished.toFloat() / tasks.size
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                color = Purple,
                trackColor = Bg
            )
            Spacer(Modifier.height(8.dp))
            Text("${(fraction * 100).toInt()}% completed", color = Muted, fontSize = 12.sp)
        }
        Panel {
            Text("Habit progress today", color = White, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("$done of $total habits completed", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun SettingsPage() {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        SectionTitle("Settings", "Your SYSTEM preferences.")
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Palette, null, tint = Purple)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Appearance", color = White, fontWeight = FontWeight.SemiBold)
                    Text("Minimal dark • Purple accent", color = Muted, fontSize = 11.sp)
                }
            }
        }
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, null, tint = Purple)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Offline storage", color = White, fontWeight = FontWeight.SemiBold)
                    Text("Your tasks and notes stay on this device.", color = Muted, fontSize = 11.sp)
                }
            }
        }
        Text("SYSTEM 3.0", color = Muted, fontSize = 10.sp)
    }
}

@Composable
fun SystemField(value: String, onChange: (String) -> Unit, hint: String) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(Bg).padding(13.dp),
        textStyle = androidx.compose.ui.text.TextStyle(color = White, fontSize = 14.sp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(hint, color = Muted, fontSize = 13.sp)
                inner()
            }
        }
    )
}

        
