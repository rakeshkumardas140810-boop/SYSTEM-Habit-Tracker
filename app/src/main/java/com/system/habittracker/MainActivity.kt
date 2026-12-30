
package com.system.habittracker

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar

private val Black = Color(0xFF080808)
private val Charcoal = Color(0xFF151515)
private val CardGrey = Color(0xFF202020)
private val SoftGrey = Color(0xFF999999)
private val White = Color(0xFFF5F5F5)
private val LineGrey = Color(0xFF343434)

data class Habit(
    val id: Long,
    val name: String,
    val done: Boolean = false,
    val streak: Int = 0
)

data class Task(
    val id: Long,
    val title: String,
    val done: Boolean = false,
    val date: String
)

data class Note(
    val id: Long,
    val title: String,
    val body: String,
    val pinned: Boolean = false
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SystemApp(this) }
    }
}

@Composable
fun SystemApp(context: Context) {
    val prefs = remember {
        context.getSharedPreferences("system44", Context.MODE_PRIVATE)
    }

    val habits = remember { mutableStateListOf<Habit>() }
    val tasks = remember { mutableStateListOf<Task>() }
    val notes = remember { mutableStateListOf<Note>() }

    var loaded by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf("Home") }
    var previousPage by remember { mutableStateOf("Home") }
    var showExit by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var addType by remember { mutableStateOf("Habit") }
    var editingNote by remember { mutableStateOf<Note?>(null) }
    var darkMode by remember { mutableStateOf(true) }
    var accent by remember { mutableStateOf(White) }

    val today = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    LaunchedEffect(Unit) {
        darkMode = prefs.getBoolean("dark", true)
        accent = Color(prefs.getLong("accent", White.value.toLong()))
        try {
            val h = JSONArray(prefs.getString("habits", "[]"))
            for (i in 0 until h.length()) {
                val o = h.getJSONObject(i)
                habits.add(
                    Habit(
                        o.getLong("id"),
                        o.getString("name"),
                        o.optBoolean("done"),
                        o.optInt("streak")
                    )
                )
            }
            val t = JSONArray(prefs.getString("tasks", "[]"))
            for (i in 0 until t.length()) {
                val o = t.getJSONObject(i)
                tasks.add(
                    Task(
                        o.getLong("id"),
                        o.getString("title"),
                        o.optBoolean("done"),
                        o.optString("date", today)
                    )
                )
            }
            val n = JSONArray(prefs.getString("notes", "[]"))
            for (i in 0 until n.length()) {
                val o = n.getJSONObject(i)
                notes.add(
                    Note(
                        o.getLong("id"),
                        o.getString("title"),
                        o.optString("body"),
                        o.optBoolean("pinned")
                    )
                )
            }
        } catch (_: Exception) { }
        loaded = true
    }

    fun saveData() {
        val h = JSONArray()
        habits.forEach {
            h.put(JSONObject().put("id", it.id).put("name", it.name)
                .put("done", it.done).put("streak", it.streak))
        }
        val t = JSONArray()
        tasks.forEach {
            t.put(JSONObject().put("id", it.id).put("title", it.title)
                .put("done", it.done).put("date", it.date))
        }
        val n = JSONArray()
        notes.forEach {
            n.put(JSONObject().put("id", it.id).put("title", it.title)
                .put("body", it.body).put("pinned", it.pinned))
        }
        prefs.edit()
            .putString("habits", h.toString())
            .putString("tasks", t.toString())
            .putString("notes", n.toString())
            .putBoolean("dark", darkMode)
            .putLong("accent", accent.value.toLong())
            .apply()
    }

    val background = if (darkMode) Black else Color(0xFFF2F2F2)
    val surface = if (darkMode) Charcoal else Color.White
    val foreground = if (darkMode) White else Color(0xFF151515)
    val secondary = if (darkMode) SoftGrey else Color(0xFF666666)

    BackHandler(enabled = true) {
        when {
            showAdd -> showAdd = false
            editingNote != null -> editingNote = null
            page != "Home" -> page = "Home"
            else -> showExit = true
        }
    }

    MaterialTheme(
        colorScheme = if (darkMode) darkColorScheme(
            background = Black,
            surface = Charcoal,
            primary = accent,
            onBackground = White,
            onSurface = White
        ) else lightColorScheme(
            background = Color(0xFFF2F2F2),
            surface = Color.White,
            primary = accent,
            onBackground = Color.Black,
            onSurface = Color.Black
        )
    ) {
        if (!loaded) {
            LoadingScreen()
        } else {
            Box(
                Modifier.fillMaxSize().background(background)
            ) {
                Column(Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = page,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                        },
                        label = "page"
                    ) { destination ->
                        Box(Modifier.weight(1f)) {
                            when (destination) {
                                "Home" -> HomePage(
                                    habits, tasks, today, foreground, secondary,
                                    surface, accent,
                                    onMonthly = { page = "Monthly" }
                                )
                                "Habits" -> HabitsPage(
                                    habits, foreground, secondary, surface, accent,
                                    onAdd = {
                                        addType = "Habit"
                                        showAdd = true
                                    },
                                    onSave = { saveData() }
                                )
                                "Notes" -> NotesPage(
                                    notes, foreground, secondary, surface, accent,
                                    onAdd = {
                                        editingNote = Note(
                                            System.currentTimeMillis(), "", ""
                                        )
                                    },
                                    onEdit = { editingNote = it },
                                    onSave = { saveData() }
                                )
                                "Calendar" -> CalendarPage(
                                    tasks, foreground, secondary, surface, accent,
                                    onAdd = {
                                        addType = "Task"
                                        showAdd = true
                                    },
                                    onSave = { saveData() }
                                )
                                "Stats" -> StatsPage(
                                    habits, tasks, foreground, secondary,
                                    surface, accent
                                )
                                "Monthly" -> MonthlyPage(
                                    habits, tasks, foreground, secondary,
                                    surface, accent,
                                    onBack = { page = "Home" }
                                )
                            }
                        }
                    }

                    if (page != "Monthly") {
                        Dock(
                            page = page,
                            foreground = foreground,
                            surface = surface,
                            accent = accent,
                            onSelect = { page = it }
                        )
                    }
                }

                if (showAdd) {
                    AddDialog(
                        type = addType,
                        foreground = foreground,
                        surface = surface,
                        onDismiss = { showAdd = false },
                        onConfirm = { value ->
                            if (value.isNotBlank()) {
                                if (addType == "Habit") {
                                    habits.add(
                                        Habit(System.currentTimeMillis(), value)
                                    )
                                } else {
                                    tasks.add(
                                        Task(
                                            System.currentTimeMillis(),
                                            value,
                                            false,
                                            today
                                        )
                                    )
                                }
                                saveData()
                            }
                            showAdd = false
                        }
                    )
                }

                editingNote?.let { note ->
                    NoteEditor(
                        note = note,
                        foreground = foreground,
                        surface = surface,
                        accent = accent,
                        onClose = { editingNote = null },
                        onDelete = {
                            notes.removeAll { it.id == note.id }
                            saveData()
                            editingNote = null
                        },
                        onSave = { title, body, pinned ->
                            val index = notes.indexOfFirst { it.id == note.id }
                            val updated = Note(note.id, title, body, pinned)
                            if (index >= 0) notes[index] = updated
                            else notes.add(updated)
                            saveData()
                            editingNote = null
                        }
                    )
                }

                if (showExit) {
                    AlertDialog(
                        onDismissRequest = { showExit = false },
                        containerColor = surface,
                        title = { Text("Leave SYSTEM?", color = foreground) },
                        text = {
                            Text(
                                "Are you sure you want to exit?",
                                color = secondary
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                showExit = false
                                (context as? ComponentActivity)?.finish()
                            }) {
                                Text("EXIT", color = foreground)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showExit = false }) {
                                Text("CANCEL", color = secondary)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun LoadingScreen() {
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (progress < 1f) {
            delay(20)
            progress = (progress + 0.035f).coerceAtMost(1f)
        }
    }
    Box(
        Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "SYSTEM.",
                color = White,
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.sp
            )
            Spacer(Modifier.height(9.dp))
            Text(
                "MAKE SPACE FOR PROGRESS",
                color = SoftGrey,
                fontSize = 9.sp,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(34.dp))
            Box(
                Modifier.width(150.dp).height(2.dp)
                    .background(Color(0xFF333333))
            ) {
                Box(
                    Modifier.fillMaxHeight().fillMaxWidth(progress)
                        .background(White)
                )
            }
            Spacer(Modifier.height(15.dp))
            Text("SYSTEM 4.4  •  OFFLINE", color = SoftGrey, fontSize = 9.sp)
        }
    }
}

@Composable
fun Dock(
    page: String,
    foreground: Color,
    surface: Color,
    accent: Color,
    onSelect: (String) -> Unit
) {
    val destinations = listOf(
        "Home" to "⌂",
        "Habits" to "◉",
        "Notes" to "▤",
        "Calendar" to "▦",
        "Stats" to "⌁"
    )

    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(
                Brush.verticalGradient(
                    listOf(surface.copy(alpha = 0.98f), surface.copy(alpha = 0.88f))
                )
            )
            .border(1.dp, Color.Gray.copy(alpha = 0.18f), RoundedCornerShape(25.dp))
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        destinations.forEach { (name, symbol) ->
            val selected = page == name
            val scale by animateFloatAsState(
                if (selected) 1.08f else 1f,
                label = "dockScale"
            )
            Column(
                Modifier.weight(1f).scale(scale).clickable { onSelect(name) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    symbol,
                    color = if (selected) accent else foreground.copy(alpha = 0.55f),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    name.uppercase(),
                    color = if (selected) foreground else foreground.copy(alpha = 0.48f),
                    fontSize = 8.sp,
                    letterSpacing = 0.7.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.width(if (selected) 14.dp else 3.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(if (selected) accent else Color.Transparent)
                )
            }
        }
    }
}

@Composable
fun ScreenTitle(
    title: String,
    subtitle: String,
    foreground: Color,
    secondary: Color
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 22.dp)) {
        Text(
            title,
            color = foreground,
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1).sp
        )
        Spacer(Modifier.height(5.dp))
        Text(subtitle, color = secondary, fontSize = 12.sp)
    }
}

@Composable
fun Panel(
    surface: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier.clip(RoundedCornerShape(19.dp))
            .background(surface)
            .border(1.dp, Color.Gray.copy(alpha = 0.12f), RoundedCornerShape(19.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
fun HomePage(
    habits: List<Habit>,
    tasks: List<Task>,
    today: String,
    foreground: Color,
    secondary: Color,
    surface: Color,
    accent: Color,
    onMonthly: () -> Unit
) {
    val completed = habits.count { it.done }
    val total = habits.size
    val progress = if (total == 0) 0f else completed.toFloat() / total

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 28.dp, bottom = 18.dp)
    ) {
        item {
            Text("SYSTEM.", color = foreground, fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
            Spacer(Modifier.height(22.dp))
            ScreenTitle(
                "Today Board",
                SimpleDateFormat("EEEE, dd MMMM", Locale.getDefault()).format(Date()),
                foreground, secondary
            )
        }

        item {
            Panel(surface, Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("DAILY PROGRESS", color = secondary,
                            fontSize = 9.sp, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("$completed / $total habits",
                            color = foreground, fontSize = 22.sp,
                            fontWeight = FontWeight.Bold)
                    }
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.size(53.dp),
                            color = accent,
                            trackColor = Color.Gray.copy(alpha = 0.2f),
                            strokeWidth = 4.dp
                        )
                        Text("${(progress * 100).toInt()}%",
                            color = foreground, fontSize = 11.sp,
                            fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(4.dp)
                        .clip(CircleShape),
                    color = accent,
                    trackColor = Color.Gray.copy(alpha = 0.2f)
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("MONTHLY OVERVIEW", color = foreground,
                    fontWeight = FontWeight.Bold, fontSize = 12.sp,
                    letterSpacing = 1.sp)
                Text("VIEW ALL  ↗", color = secondary,
                    fontSize = 9.sp, modifier = Modifier.clickable { onMonthly() })
            }
            Spacer(Modifier.height(10.dp))
            Panel(surface, Modifier.fillMaxWidth()) {
                Text(
                    SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()),
                    color = foreground, fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(13.dp))
                val cal = Calendar.getInstance()
                val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val firstDay = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                }.get(Calendar.DAY_OF_WEEK) - 1
                val todayDay = cal.get(Calendar.DAY_OF_MONTH)

                val cells = firstDay + days
                for (row in 0 until ((cells + 6) / 7)) {
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        for (col in 0..6) {
                            val index = row * 7 + col
                            val day = index - firstDay + 1
                            if (day in 1..days) {
                                val isToday = day == todayDay
                                Box(
                                    Modifier.weight(1f).padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        Modifier.size(23.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isToday) accent
                                                else if (day < todayDay)
                                                    Color.Gray.copy(alpha = 0.35f)
                                                else Color.Transparent
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "$day",
                                            color = if (isToday) Black else foreground,
                                            fontSize = 9.sp,
                                            fontWeight = if (isToday) FontWeight.Bold
                                            else FontWeight.Normal
                                        )
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                Text(
                    "Tap to explore your monthly activity",
                    color = secondary, fontSize = 10.sp,
                    modifier = Modifier.clickable { onMonthly() }.padding(top = 8.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
        }

        item {
            Text("TODAY'S HABITS", color = foreground,
                fontSize = 12.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
        }

        if (habits.isEmpty()) {
            item { EmptyMessage("No habits added yet.") }
        } else {
            items(habits.take(4), key = { it.id }) { habit ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(surface).padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(8.dp).clip(CircleShape)
                            .background(if (habit.done) accent else secondary)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(habit.name, color = foreground,
                        fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(if (habit.done) "DONE" else "PENDING",
                        color = secondary, fontSize = 9.sp)
                }
            }
        }

        item {
            Spacer(Modifier.height(12.dp))
            Text("TASKS", color = foreground, fontSize = 12.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
            val todayTasks = tasks.filter { it.date == today }
            if (todayTasks.isEmpty()) {
                EmptyMessage("Nothing scheduled for today.")
            } else {
                todayTasks.forEach { task ->
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(surface).padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(task.title, color = foreground,
                            fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text(if (task.done) "DONE" else "TODAY",
                            color = secondary, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun HabitsPage(
    habits: MutableList<Habit>,
    foreground: Color,
    secondary: Color,
    surface: Color,
    accent: Color,
    onAdd: () -> Unit,
    onSave: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                ScreenTitle("Habits", "Small actions. Consistent progress.",
                    foreground, secondary)
            }
            Text("+ ADD", color = foreground, fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onAdd() }.padding(bottom = 22.dp))
        }
        val completed = habits.count { it.done }
        Panel(surface, Modifier.fillMaxWidth()) {
            Text("TODAY'S COMPLETION", color = secondary, fontSize = 9.sp,
                letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            Text("$completed of ${habits.size} completed",
                color = foreground, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = {
                    if (habits.isEmpty()) 0f
                    else completed.toFloat() / habits.size
                },
                modifier = Modifier.fillMaxWidth().height(4.dp)
                    .clip(CircleShape),
                color = accent,
                trackColor = Color.Gray.copy(alpha = 0.2f)
            )
        }
        Spacer(Modifier.height(18.dp))
        if (habits.isEmpty()) {
            EmptyMessage("Create your first habit to begin.")
        } else {
            LazyColumn {
                items(habits, key = { it.id }) { habit ->
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 9.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(surface).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = habit.done,
                            onCheckedChange = {
                                val index = habits.indexOfFirst { h -> h.id == habit.id }
                                if (index >= 0) {
                                    habits[index] = habit.copy(
                                        done = it,
                                        streak = if (it) habit.streak + 1
                                        else habit.streak
                                    )
                                    onSave()
                                }
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = accent,
                                uncheckedColor = secondary,
                                checkmarkColor = Black
                            )
                        )
                        Column(Modifier.weight(1f)) {
                            Text(habit.name, color = foreground,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium)
                            Text("${habit.streak} day streak",
                                color = secondary, fontSize = 10.sp)
                        }
                        Text("×", color = secondary, fontSize = 21.sp,
                            modifier = Modifier.clickable {
                                habits.removeAll { it.id == habit.id }
                                onSave()
                            }.padding(horizontal = 7.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun NotesPage(
    notes: MutableList<Note>,
    foreground: Color,
    secondary: Color,
    surface: Color,
    accent: Color,
    onAdd: () -> Unit,
    onEdit: (Note) -> Unit,
    onSave: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = notes.filter {
        it.title.contains(search, true) || it.body.contains(search, true)
    }.sortedByDescending { it.pinned }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                ScreenTitle("Notes", "Your thoughts, collected.",
                    foreground, secondary)
            }
            Text("+ NEW", color = foreground, fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onAdd() }.padding(bottom = 22.dp))
        }
        BasicTextField(
            value = search,
            onValueChange = { search = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(surface).padding(15.dp),
            textStyle = androidx.compose.ui.text.TextStyle(
                color = foreground, fontSize = 13.sp
            ),
            decorationBox = { inner ->
                if (search.isEmpty()) {
                    Text("⌕  Search your notes", color = secondary,
                        fontSize = 13.sp)
                }
                inner()
            }
        )
        Spacer(Modifier.height(16.dp))
        if (filtered.isEmpty()) {
            EmptyMessage(if (search.isEmpty()) "Your notebook is waiting."
                else "No matching notes.")
        } else {
            LazyColumn {
                items(filtered, key = { it.id }) { note ->
                    Panel(surface, Modifier.fillMaxWidth()
                        .padding(bottom = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                note.title.ifBlank { "Untitled note" },
                                color = foreground, fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                if (note.pinned) "PINNED" else "○",
                                color = secondary, fontSize = 9.sp,
                                modifier = Modifier.clickable {
                                    val i = notes.indexOfFirst { it.id == note.id }
                                    if (i >= 0) {
                                        notes[i] = note.copy(pinned = !note.pinned)
                                        onSave()
                                    }
                                }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            note.body.ifBlank { "No text yet..." },
                            color = secondary, fontSize = 12.sp,
                            maxLines = 3
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("OPEN NOTE  ↗", color = foreground,
                            fontSize = 9.sp, letterSpacing = 1.sp,
                            modifier = Modifier.clickable { onEdit(note) })
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarPage(
    tasks: MutableList<Task>,
    foreground: Color,
    secondary: Color,
    surface: Color,
    accent: Color,
    onAdd: () -> Unit,
    onSave: () -> Unit
) {
    var selectedDate by remember { mutableStateOf(
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    ) }
    var monthOffset by remember { mutableIntStateOf(0) }
    val calendar = Calendar.getInstance().apply {
        add(Calendar.MONTH, monthOffset)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val monthName = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        .format(calendar.time)
    val days = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val start = calendar.get(Calendar.DAY_OF_WEEK) - 1

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                ScreenTitle("Calendar", "Plan your days with intention.",
                    foreground, secondary)
            }
            Text("+ TASK", color = foreground, fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onAdd() }.padding(bottom = 22.dp))
        }
        Panel(surface, Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("‹", color = foreground, fontSize = 24.sp,
                    modifier = Modifier.clickable { monthOffset-- })
                Text(monthName, color = foreground,
                    fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text("›", color = foreground, fontSize = 24.sp,
                    modifier = Modifier.clickable { monthOffset++ })
            }
            Spacer(Modifier.height(15.dp))
            Row(Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                    Text(it, color = secondary, fontSize = 10.sp,
                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(8.dp))
            for (r in 0 until ((start + days + 6) / 7)) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0..6) {
                        val day = r * 7 + c - start + 1
                        if (day in 1..days) {
                            val date = String.format(
                                Locale.US, "%04d-%02d-%02d",
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH) + 1, day
                            )
                            val selected = selectedDate == date
                            val hasTask = tasks.any { it.date == date }
                            Box(
                                Modifier.weight(1f).padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    Modifier.size(31.dp).clip(CircleShape)
                                        .background(
                                            if (selected) accent
                                            else Color.Transparent
                                        ).clickable { selectedDate = date },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("$day",
                                            color = if (selected) Black else foreground,
                                            fontSize = 11.sp)
                                        if (hasTask && !selected) {
                                            Box(Modifier.size(3.dp).clip(CircleShape)
                                                .background(accent))
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("SCHEDULED TASKS", color = foreground,
            fontSize = 11.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp)
        Spacer(Modifier.height(10.dp))
        val selectedTasks = tasks.filter { it.date == selectedDate }
        if (selectedTasks.isEmpty()) {
            EmptyMessage("No tasks for this date.")
        } else {
            LazyColumn {
                items(selectedTasks, key = { it.id }) { task ->
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(surface).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.done,
                            onCheckedChange = {
                                val i = tasks.indexOfFirst { t -> t.id == task.id }
                                if (i >= 0) {
                                    tasks[i] = task.copy(done = it)
                                    onSave()
                                }
                            }
                        )
                        Text(task.title, color = foreground,
                            modifier = Modifier.weight(1f), fontSize = 13.sp)
                        Text("×", color = secondary,
                            modifier = Modifier.clickable {
                                tasks.removeAll { it.id == task.id }
                                onSave()
                            }.padding(5.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun MonthlyPage(
    habits: List<Habit>,
    tasks: List<Task>,
    foreground: Color,
    secondary: Color,
    surface: Color,
    accent: Color,
    onBack: () -> Unit
) {
    var offset by remember { mutableIntStateOf(0) }
    val calendar = Calendar.getInstance().apply {
        add(Calendar.MONTH, offset)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val days = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val start = calendar.get(Calendar.DAY_OF_WEEK) - 1
    var selectedDay by remember { mutableIntStateOf(
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    ) }
    val month = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        .format(calendar.time)

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = foreground, fontSize = 27.sp,
                modifier = Modifier.clickable { onBack() }.padding(end = 12.dp))
            Column(Modifier.weight(1f)) {
                ScreenTitle("Monthly Overview", "A wider view of your consistency.",
                    foreground, secondary)
            }
        }
        Panel(surface, Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("‹", color = foreground, fontSize = 23.sp,
                    modifier = Modifier.clickable { offset-- })
                Text(month, color = foreground, fontSize = 15.sp,
                    fontWeight = FontWeight.Bold)
                Text("›", color = foreground, fontSize = 23.sp,
                    modifier = Modifier.clickable { offset++ })
            }
            Spacer(Modifier.height(17.dp))
            Row(Modifier.fillMaxWidth()) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                    Text(it, color = secondary, fontSize = 10.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
            for (r in 0 until ((start + days + 6) / 7)) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0..6) {
                        val day = r * 7 + c - start + 1
                        if (day in 1..days) {
                            val isSelected = day == selectedDay
                            Box(Modifier.weight(1f).padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center) {
                                Box(
                                    Modifier.size(32.dp).clip(CircleShape)
                                        .background(
                                            if (isSelected) accent
                                            else if (day < Calendar.getInstance()
                                                    .get(Calendar.DAY_OF_MONTH))
                                                Color.Gray.copy(alpha = 0.28f)
                                            else Color.Transparent
                                        ).clickable { selectedDay = day },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$day",
                                        color = if (isSelected) Black else foreground,
                                        fontSize = 11.sp)
                                }
                            }
                        } else Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Panel(surface, Modifier.fillMaxWidth()) {
            Text("MONTHLY ACTIVITY", color = secondary,
                fontSize = 9.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            Text("Your activity calendar",
                color = foreground, fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(7.dp))
            Text(
                "Select a day above to review it. Activity indicators will become more meaningful as you record your habits and tasks.",
                color = secondary, fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(14.dp))
        Text("DAY $selectedDay", color = foreground,
            fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "Habit records: ${habits.size}   •   Task records: ${tasks.size}",
            color = secondary, fontSize = 11.sp
        )
    }
}

@Composable
fun StatsPage(
    habits: List<Habit>,
    tasks: List<Task>,
    foreground: Color,
    secondary: Color,
    surface: Color,
    accent: Color
) {
    val doneHabits = habits.count { it.done }
    val doneTasks = tasks.count { it.done }
    val total = habits.size + tasks.size
    val completed = doneHabits + doneTasks
    val rate = if (total == 0) 0 else completed * 100 / total

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 28.dp, bottom = 20.dp)
    ) {
        item {
            ScreenTitle("Statistics", "Your progress, in perspective.",
                foreground, secondary)
        }
        item {
            Panel(surface, Modifier.fillMaxWidth()) {
                Text("OVERALL COMPLETION", color = secondary,
                    fontSize = 9.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(9.dp))
                Text("$rate%", color = foreground,
                    fontSize = 37.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { rate / 100f },
                    modifier = Modifier.fillMaxWidth().height(5.dp)
                        .clip(CircleShape),
                    color = accent,
                    trackColor = Color.Gray.copy(alpha = 0.2f)
                )
            }
            Spacer(Modifier.height(12.dp))
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("HABITS", "$doneHabits/${habits.size}",
                    surface, foreground, secondary, Modifier.weight(1f))
                StatCard("TASKS", "$doneTasks/${tasks.size}",
                    surface, foreground, secondary, Modifier.weight(1f))
            }
            Spacer(Modifier.height(18.dp))
            Text("HABIT COMPLETION", color = foreground,
                fontSize = 11.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
        }
        if (habits.isEmpty()) {
            item { EmptyMessage("Add habits to see your progress.") }
        } else {
            items(habits, key = { it.id }) { habit ->
                Column(
                    Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(habit.name, color = foreground, fontSize = 12.sp)
                        Text(if (habit.done) "Completed" else "Pending",
                            color = secondary, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { if (habit.done) 1f else 0f },
                        modifier = Modifier.fillMaxWidth().height(4.dp)
                            .clip(CircleShape),
                        color = accent,
                        trackColor = surface
                    )
                }
            }
        }
        item {
            Spacer(Modifier.height(10.dp))
            Text(
                "Statistics are calculated from the records currently saved in this app.",
                color = secondary, fontSize = 10.sp
            )
        }
    }
}

@Composable
fun StatCard(
    label: String,
    value: String,
    surface: Color,
    foreground: Color,
    secondary: Color,
    modifier: Modifier = Modifier
) {
    Panel(surface, modifier) {
        Text(label, color = secondary, fontSize = 9.sp,
            letterSpacing = 1.sp)
        Spacer(Modifier.height(8.dp))
        Text(value, color = foreground, fontSize = 22.sp,
            fontWeight = FontWeight.Bold)
    }
}

@Composable
fun EmptyMessage(message: String) {
    Text(
        message,
        color = Color.Gray,
        fontSize = 12.sp,
        modifier = Modifier.fillMaxWidth()
            .padding(vertical = 18.dp),
        textAlign = TextAlign.Center
    )
}

@Composable
fun AddDialog(
    type: String,
    foreground: Color,
    surface: Color,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(surface).padding(20.dp)
        ) {
            Text("New $type", color = foreground,
                fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(17.dp))
            BasicTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Gray.copy(alpha = 0.12f))
                    .padding(14.dp),
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = foreground, fontSize = 14.sp
                ),
                decorationBox = { inner ->
                    if (value.isEmpty()) {
                        Text("Enter ${type.lowercase()} name...",
                            color = Color.Gray, fontSize = 13.sp)
                    }
                    inner()
                }
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) {
                    Text("CANCEL", color = Color.Gray)
                }
                TextButton(onClick = { onConfirm(value.trim()) }) {
                    Text("SAVE", color = foreground,
                        fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun NoteEditor(
    note: Note,
    foreground: Color,
    surface: Color,
    accent: Color,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    onSave: (String, String, Boolean) -> Unit
) {
    var title by remember(note.id) { mutableStateOf(note.title) }
    var body by remember(note.id) { mutableStateOf(note.body) }
    var pinned by remember(note.id) { mutableStateOf(note.pinned) }

    Column(
        Modifier.fillMaxSize().background(Black).padding(20.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("‹  NOTES", color = foreground, fontSize = 12.sp,
                modifier = Modifier.clickable { onClose() })
            Spacer(Modifier.weight(1f))
            Text(
                if (pinned) "PINNED" else "PIN",
                color = Color.Gray, fontSize = 10.sp,
                modifier = Modifier.clickable { pinned = !pinned }
                    .padding(end = 13.dp)
            )
            Text("SAVE", color = foreground, fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable {
                    onSave(title.trim(), body, pinned)
                })
        }
        Spacer(Modifier.height(35.dp))
        BasicTextField(
            value = title,
            onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth(),
            textStyle = androidx.compose.ui.text.TextStyle(
                color = foreground, fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            ),
            decorationBox = { inner ->
                if (title.isEmpty()) {
                    Text("Untitled note", color = Color.Gray,
                        fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                inner()
            }
        )
        Spacer(Modifier.height(20.dp))
        BasicTextField(
            value = body,
            onValueChange = { body = it },
            modifier = Modifier.fillMaxSize(),
            textStyle = androidx.compose.ui.text.TextStyle(
                color = Color(0xFFCCCCCC), fontSize = 15.sp,
                lineHeight = 25.sp
            ),
            decorationBox = { inner ->
                if (body.isEmpty()) {
                    Text("Start writing...", color = Color.Gray,
                        fontSize = 15.sp)
                }
                inner()
            }
        )
        Text(
            "DELETE NOTE",
            color = Color(0xFF888888),
            fontSize = 10.sp,
            modifier = Modifier.clickable { onDelete() }
                .padding(vertical = 12.dp)
        )
    }
}
