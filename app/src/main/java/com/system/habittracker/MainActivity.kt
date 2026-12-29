
package com.system.habittracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val BG = Color(0xFF090909)
private val CARD = Color(0xFF191919)
private val CARD2 = Color(0xFF292929)
private val FG = Color(0xFFF4F4F4)
private val MUTED = Color(0xFF929292)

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
        setContent {
            SystemApp()
        }
    }
}

private fun today() = LocalDate.now().toString()

private fun readTasks(raw: String): List<Task> = try {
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
} catch (_: Exception) {
    emptyList()
}

private fun readNotes(raw: String): List<Note> = try {
    val a = JSONArray(raw)
    (0 until a.length()).map {
        val o = a.getJSONObject(it)
        Note(
            o.getLong("id"),
            o.getString("title"),
            o.getString("body")
        )
    }
} catch (_: Exception) {
    emptyList()
}

@Composable
fun SystemApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("system_42", 0)
    }

    var tasks by remember {
        mutableStateOf(
            readTasks(prefs.getString("tasks", "[]") ?: "[]")
        )
    }

    var notes by remember {
        mutableStateOf(
            readNotes(prefs.getString("notes", "[]") ?: "[]")
        )
    }

    var habits by remember {
        mutableStateOf(
            (prefs.getString("habits", "") ?: "")
                .split("|").filter { it.isNotBlank() }
        )
    }

    var checks by remember {
        mutableStateOf(
            (prefs.getString("checks", "") ?: "")
                .split("|").filter { it.isNotBlank() }.toSet()
        )
    }

    var page by remember { mutableStateOf("Today") }
    var morePage by remember { mutableStateOf("More") }
    var selectedDate by remember { mutableStateOf(today()) }
    var graphMode by remember { mutableStateOf("Week") }
    var dark by remember { mutableStateOf(true) }
    var animations by remember { mutableStateOf(true) }

    var loading by remember { mutableStateOf(true) }
    var taskDialog by remember { mutableStateOf(false) }
    var habitDialog by remember { mutableStateOf(false) }
    var noteDialog by remember { mutableStateOf(false) }

    var editingTask by remember { mutableStateOf<Task?>(null) }
    var editingNote by remember { mutableStateOf<Note?>(null) }

    LaunchedEffect(Unit) {
        delay(1500)
        loading = false
    }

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
            .putString("checks", checks.joinToString("|"))
            .apply()
    }

    LaunchedEffect(tasks, notes, habits, checks) {
        save()
    }

    BackHandler(
        enabled = loading || taskDialog || habitDialog ||
            noteDialog || page != "Today" || morePage != "More"
    ) {
        when {
            loading -> loading = false
            taskDialog -> taskDialog = false
            habitDialog -> habitDialog = false
            noteDialog -> noteDialog = false

            page == "More" && morePage != "More" -> {
                morePage = "More"
            }

            page != "Today" -> {
                page = "Today"
                morePage = "More"
            }
        }
    }

    val background = if (dark) BG else Color(0xFFF1F1F1)
    val foreground = if (dark) FG else Color(0xFF171717)
    val panel = if (dark) CARD else Color.White
    val secondary = if (dark) MUTED else Color(0xFF666666)

    MaterialTheme(
        colorScheme = if (dark) {
            darkColorScheme(
                primary = FG,
                background = BG,
                surface = CARD,
                onPrimary = BG,
                onBackground = FG,
                onSurface = FG
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF171717),
                background = background,
                surface = panel,
                onPrimary = Color.White,
                onBackground = foreground,
                onSurface = foreground
            )
        }
    ) {
        Box(
            Modifier.fillMaxSize().background(background)
        ) {
            if (loading) {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "SYSTEM.",
                        color = foreground,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 5.sp
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        "YOUR SPACE. YOUR SYSTEM.",
                        color = secondary,
                        fontSize = 9.sp,
                        letterSpacing = 2.sp
                    )

                    Spacer(Modifier.height(32.dp))

                    LinearProgressIndicator(
                        modifier = Modifier.width(130.dp).height(3.dp),
                        color = foreground,
                        trackColor = panel
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        "INITIALIZING...",
                        color = secondary,
                        fontSize = 9.sp
                    )
                }
            } else {
                Column(
                    Modifier.fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(top = 12.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "SYSTEM",
                                color = foreground,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 3.sp
                            )

                            Text(
                                "YOUR SPACE. YOUR SYSTEM.",
                                color = secondary,
                                fontSize = 8.sp,
                                letterSpacing = 1.5.sp
                            )
                        }

                        Text(
                            LocalDate.now().format(
                                DateTimeFormatter.ofPattern("dd MMM")
                            ),
                            color = secondary,
                            fontSize = 11.sp
                        )
                    }

                    AnimatedContent(
                        targetState = page,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        transitionSpec = {
                            if (animations) {
                                (
                                    slideInHorizontally(
                                        tween(200)
                                    ) { it / 8 } + fadeIn(tween(200))
                                ) togetherWith (
                                    slideOutHorizontally(
                                        tween(200)
                                    ) { -it / 8 } + fadeOut(tween(150))
                                )
                            } else {
                                fadeIn(tween(1)) togetherWith
                                    fadeOut(tween(1))
                            }
                        },
                        label = "system-page"
                    ) { current ->

                        when (current) {
                            "Today" -> TodayScreen(
                                tasks, habits, checks, selectedDate,
                                panel, foreground, secondary,

                                onAdd = {
                                    editingTask = null
                                    taskDialog = true
                                },

                                onToggle = { task ->
                                    tasks = tasks.map {
                                        if (it.id == task.id)
                                            it.copy(done = !it.done)
                                        else it
                                    }
                                },

                                onEdit = {
                                    editingTask = it
                                    taskDialog = true
                                },

                                onDelete = {
                                    tasks = tasks.filterNot { t ->
                                        t.id == it.id
                                    }
                                },

                                onHabit = { name ->
                                    checks = if (name in checks)
                                        checks - name
                                    else checks + name
                                }
                            )

                            "Calendar" -> CalendarScreen(
                                tasks, selectedDate,
                                panel, foreground, secondary,

                                onDate = {
                                    selectedDate = it
                                },

                                onToggle = { task ->
                                    tasks = tasks.map {
                                        if (it.id == task.id)
                                            it.copy(done = !it.done)
                                        else it
                                    }
                                },

                                onAdd = {
                                    editingTask = null
                                    taskDialog = true
                                }
                            )

                            "Stats" -> StatsScreen(
                                tasks, graphMode,
                                panel, foreground, secondary,
                                onMode = {
                                    graphMode = it
                                }
                            )

                            else -> MoreScreen(
                                morePage, habits, checks, notes,
                                dark, animations,
                                panel, foreground, secondary,

                                onSelect = {
                                    morePage = it
                                },

                                onHabitAdd = {
                                    habitDialog = true
                                },

                                onHabitToggle = { name ->
                                    checks = if (name in checks)
                                        checks - name
                                    else checks + name
                                },

                                onHabitDelete = {
                                    habits = habits - it
                                    checks = checks - it
                                },

                                onNoteAdd = {
                                    editingNote = null
                                    noteDialog = true
                                },

                                onNoteEdit = {
                                    editingNote = it
                                    noteDialog = true
                                },

                                onNoteDelete = {
                                    notes = notes.filterNot { n ->
                                        n.id == it.id
                                    }
                                },

                                onTheme = {
                                    dark = it
                                },

                                onAnimations = {
                                    animations = it
                                }
                            )
                        }
                    }

                    Dock(
                        page,
                        foreground,

                        onPage = {
                            page = it
                            if (it == "More") morePage = "More"
                        },

                        onAdd = {
                            editingTask = null
                            taskDialog = true
                        }
                    )
                }
            }
        }

        if (taskDialog) {
            TaskEditor(
                editingTask,
                selectedDate,

                onDismiss = {
                    taskDialog = false
                },

                onSave = { title, detail, date ->
                    val old = editingTask

                    tasks = if (old == null) {
                        tasks + Task(
                            System.currentTimeMillis(),
                            title,
                            detail,
                            date
                        )
                    } else {
                        tasks.map {
                            if (it.id == old.id) {
                                old.copy(
                                    title = title,
                                    detail = detail,
                                    date = date
                                )
                            } else it
                        }
                    }

                    taskDialog = false
                }
            )
        }

        if (habitDialog) {
            var name by remember {
                mutableStateOf("")
            }

            AlertDialog(
                onDismissRequest = {
                    habitDialog = false
                },

                title = {
                    Text("Create habit")
                },

                text = {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                        },
                        label = {
                            Text("Habit name")
                        },
                        placeholder = {
                            Text("e.g. Read 20 minutes")
                        },
                        singleLine = true
                    )
                },

                confirmButton = {
                    TextButton(
                        onClick = {
                            if (
                                name.isNotBlank() &&
                                name.trim() !in habits
                            ) {
                                habits = habits + name.trim()
                            }
                            habitDialog = false
                        }
                    ) {
                        Text("CREATE")
                    }
                },

                dismissButton = {
                    TextButton(
                        onClick = {
                            habitDialog = false
                        }
                    ) {
                        Text("CANCEL")
                    }
                },

                containerColor = panel
            )
        }

        if (noteDialog) {
            NoteEditor(
                editingNote,

                onDismiss = {
                    noteDialog = false
                },

                onSave = { title, body ->
                    val old = editingNote

                    notes = if (old == null) {
                        notes + Note(
                            System.currentTimeMillis(),
                            title,
                            body
                        )
                    } else {
                        notes.map {
                            if (it.id == old.id) {
                                old.copy(
                                    title = title,
                                    body = body
                                )
                            } else it
                        }
                    }

                    noteDialog = false
                }
            )
        }
    }
}

@Composable
fun Heading(
    title: String,
    subtitle: String,
    fg: Color,
    muted: Color
) {
    Column(
        Modifier.padding(top = 8.dp, bottom = 17.dp)
    ) {
        Text(
            title,
            color = fg,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            subtitle,
            color = muted,
            fontSize = 12.sp
        )
    }
}

@Composable
fun PanelCard(
    color: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier.clip(RoundedCornerShape(19.dp))
            .background(color)
            .padding(15.dp),
        content = content
    )
}

@Composable
fun EmptyCard(
    title: String,
    subtitle: String,
    card: Color,
    fg: Color,
    muted: Color
) {
    PanelCard(card, Modifier.fillMaxWidth()) {
        Text(
            title,
            color = fg,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            subtitle,
            color = muted,
            fontSize = 11.sp
        )
    }
}

@Composable
fun TodayScreen(
    tasks: List<Task>,
    habits: List<String>,
    checks: Set<String>,
    date: String,
    card: Color,
    fg: Color,
    muted: Color,
    onAdd: () -> Unit,
    onToggle: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onHabit: (String) -> Unit
) {
    val todays = tasks.filter { it.date == date }
    val completed = todays.count { it.done }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        item {
            Heading(
                "Today",
                "Make today count.",
                fg, muted
            )

            PanelCard(card, Modifier.fillMaxWidth()) {
                Text(
                    "DAILY PROGRESS",
                    color = muted,
                    fontSize = 9.sp,
                    letterSpacing = 2.sp
                )

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "$completed",
                        color = fg,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        " / ${todays.size} completed",
                        color = muted,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                LinearProgressIndicator(
                    progress = {
                        if (todays.isEmpty()) 0f
                        else completed.toFloat() / todays.size
                    },
                    modifier = Modifier.fillMaxWidth()
                        .height(5.dp).clip(CircleShape),
                    color = fg,
                    trackColor = CARD2
                )
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Your tasks",
                    color = fg,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    "+ ADD",
                    color = fg,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable {
                        onAdd()
                    }.padding(8.dp)
                )
            }
        }

        if (todays.isEmpty()) {
            item {
                EmptyCard(
                    "No tasks yet",
                    "Tap Add to create your first task.",
                    card, fg, muted
                )
            }
        } else {
            items(todays, key = { it.id }) { task ->
                TaskItem(
                    task, card, fg, muted,
                    onToggle, onEdit, onDelete
                )
            }
        }

        item {
            Text(
                "Habit checklist",
                color = fg,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (habits.isEmpty()) {
            item {
                EmptyCard(
                    "No habits added",
                    "Open More → Habits to add one.",
                    card, fg, muted
                )
            }
        } else {
            items(habits) { name ->
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(card)
                        .clickable {
                            onHabit(name)
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        name,
                        color = fg,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        if (name in checks) "DONE ✓" else "MARK",
                        color = muted,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
fun TaskItem(
    task: Task,
    card: Color,
    fg: Color,
    muted: Color,
    onToggle: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit
) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(card)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            task.done,
            {
                onToggle(task)
            }
        )

        Column(
            Modifier.weight(1f).clickable {
                onEdit(task)
            }
        ) {
            Text(
                task.title,
                color = fg,
                fontWeight = FontWeight.SemiBold
            )

            if (task.detail.isNotBlank()) {
                Text(
                    task.detail,
                    color = muted,
                    fontSize = 11.sp
                )
            }

            Text(
                task.date,
                color = muted,
                fontSize = 9.sp
            )
        }

        Text(
            "×",
            color = muted,
            fontSize = 21.sp,
            modifier = Modifier.clickable {
                onDelete(task)
            }.padding(7.dp)
        )
    }
}

@Composable
fun CalendarScreen(
    tasks: List<Task>,
    selected: String,
    card: Color,
    fg: Color,
    muted: Color,
    onDate: (String) -> Unit,
    onToggle: (Task) -> Unit,
    onAdd: () -> Unit
) {
    val base = runCatching {
        LocalDate.parse(selected)
    }.getOrDefault(LocalDate.now())

    val dates = (0..6).map {
        base.minusDays(
            (base.dayOfWeek.value - 1).toLong()
        ).plusDays(it.toLong())
    }

    val dayTasks = tasks.filter {
        it.date == selected
    }

    Column {
        Heading(
            "Calendar",
            "Your schedule, organised.",
            fg, muted
        )

        Row(
            Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            dates.forEach { d ->
                val key = d.toString()

                Column(
                    Modifier.weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (key == selected) fg else card
                        )
                        .clickable {
                            onDate(key)
                        }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        d.format(
                            DateTimeFormatter.ofPattern("EE")
                        ),
                        color = if (key == selected) BG else muted,
                        fontSize = 9.sp
                    )

                    Text(
                        "${d.dayOfMonth}",
                        color = if (key == selected) BG else fg,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                base.format(
                    DateTimeFormatter.ofPattern("MMMM yyyy")
                ),
                color = fg,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )

            Text(
                "+ ADD",
                color = fg,
                fontSize = 11.sp,
                modifier = Modifier.clickable {
                    onAdd()
                }.padding(8.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        if (dayTasks.isEmpty()) {
            EmptyCard(
                "Nothing planned",
                "Add a task for this date.",
                card, fg, muted
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(dayTasks, key = { it.id }) {
                    TaskItem(
                        it, card, fg, muted,
                        onToggle, {}, {}
                    )
                }
            }
        }
    }
}

@Composable
fun StatsScreen(
    tasks: List<Task>,
    mode: String,
    card: Color,
    fg: Color,
    muted: Color,
    onMode: (String) -> Unit
) {
    val days = when (mode) {
        "Day" -> 1
        "Month" -> 30
        else -> 7
    }

    val points = (days - 1 downTo 0).map { offset ->
        val date = LocalDate.now()
            .minusDays(offset.toLong()).toString()

        tasks.count {
            it.date == date && it.done
        }.toFloat()
    }

    val done = tasks.count { it.done }

    val rate = if (tasks.isEmpty()) 0
        else done * 100 / tasks.size

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Heading(
                "Statistics",
                "Measure your progress.",
                fg, muted
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatBox(
                    "DONE", "$done", card, fg, muted,
                    Modifier.weight(1f)
                )

                StatBox(
                    "TOTAL", "${tasks.size}", card, fg, muted,
                    Modifier.weight(1f)
                )

                StatBox(
                    "RATE", "$rate%", card, fg, muted,
                    Modifier.weight(1f)
                )
            }
        }

        item {
            PanelCard(card, Modifier.fillMaxWidth()) {
                Text(
                    "PROGRESS GRAPH",
                    color = muted,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf("Day", "Week", "Month").forEach { label ->
                        Box(
                            Modifier.weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (mode == label) fg else CARD2
                                )
                                .clickable {
                                    onMode(label)
                                }
                                .padding(9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (mode == label) BG else fg,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                Canvas(
                    Modifier.fillMaxWidth().height(155.dp)
                ) {
                    val max = (points.maxOrNull() ?: 1f)
                        .coerceAtLeast(1f)

                    val step = if (points.size > 1)
                        size.width / (points.size - 1)
                    else 0f

                    val coords = points.mapIndexed { i, value ->
                        Offset(
                            i * step,
                            size.height -
                                (value / max) *
                                (size.height - 10.dp.toPx())
                        )
                    }

                    for (i in 0 until coords.lastIndex) {
                        drawLine(
                            fg,
                            coords[i],
                            coords[i + 1],
                            3.dp.toPx()
                        )
                    }

                    coords.forEach {
                        drawCircle(
                            fg,
                            4.dp.toPx(),
                            it
                        )
                    }
                }

                Text(
                    when (mode) {
                        "Day" -> "TODAY"
                        "Month" -> "LAST 30 DAYS"
                        else -> "LAST 7 DAYS"
                    },
                    color = muted,
                    fontSize = 9.sp
                )

                Text(
                    "Completed tasks per day",
                    color = muted,
                    fontSize = 11.sp
                )
            }
        }

        item {
            PanelCard(card, Modifier.fillMaxWidth()) {
                Text(
                    "ALL-TIME COMPLETION",
                    color = muted,
                    fontSize = 10.sp
                )

                Text(
                    "$rate%",
                    color = fg,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )

                LinearProgressIndicator(
                    progress = {
                        rate / 100f
                    },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = fg,
                    trackColor = CARD2
                )
            }
        }
    }
}

@Composable
fun StatBox(
    title: String,
    value: String,
    card: Color,
    fg: Color,
    muted: Color,
    modifier: Modifier
) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp))
            .background(card)
            .padding(11.dp)
    ) {
        Text(
            title,
            color = muted,
            fontSize = 8.sp
        )

        Text(
            value,
            color = fg,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun MoreScreen(
    section: String,
    habits: List<String>,
    checks: Set<String>,
    notes: List<Note>,
    dark: Boolean,
    animations: Boolean,
    card: Color,
    fg: Color,
    muted: Color,
    onSelect: (String) -> Unit,
    onHabitAdd: () -> Unit,
    onHabitToggle: (String) -> Unit,
    onHabitDelete: (String) -> Unit,
    onNoteAdd: () -> Unit,
    onNoteEdit: (Note) -> Unit,
    onNoteDelete: (Note) -> Unit,
    onTheme: (Boolean) -> Unit,
    onAnimations: (Boolean) -> Unit
) {
    if (section == "More") {
        Column {
            Heading(
                "More",
                "Your personal workspace.",
                fg, muted
            )

            listOf(
                "Habits" to "Build consistent routines",
                "Notes" to "Capture thoughts and ideas",
                "Settings" to "Customise your SYSTEM"
            ).forEach { (name, description) ->
                Row(
                    Modifier.fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(card)
                        .clickable {
                            onSelect(name)
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            name,
                            color = fg,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            description,
                            color = muted,
                            fontSize = 11.sp
                        )
                    }

                    Text(
                        "›",
                        color = fg,
                        fontSize = 24.sp
                    )
                }
            }
        }
    } else {
        Column {
            Row(
                Modifier.fillMaxWidth()
                    .padding(top = 8.dp, bottom = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "‹",
                    color = fg,
                    fontSize = 27.sp,
                    modifier = Modifier.clickable {
                        onSelect("More")
                    }.padding(end = 12.dp)
                )

                Column {
                    Text(
                        section,
                        color = fg,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "SYSTEM workspace",
                        color = muted,
                        fontSize = 11.sp
                    )
                }
            }

            when (section) {
                "Habits" -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${checks.size} completed",
                            color = muted,
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            "+ ADD HABIT",
                            color = fg,
                            fontSize = 10.sp,
                            modifier = Modifier.clickable {
                                onHabitAdd()
                            }.padding(8.dp)
                        )
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        items(habits) { name ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(card)
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    name in checks,
                                    {
                                        onHabitToggle(name)
                                    }
                                )

                                Text(
                                    name,
                                    color = fg,
                                    modifier = Modifier.weight(1f)
                                )

                                Text(
                                    "×",
                                    color = muted,
                                    fontSize = 20.sp,
                                    modifier = Modifier.clickable {
                                        onHabitDelete(name)
                                    }.padding(6.dp)
                                )
                            }
                        }
                    }
                }

                "Notes" -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${notes.size} notes",
                            color = muted,
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            "+ NEW NOTE",
                            color = fg,
                            fontSize = 10.sp,
                            modifier = Modifier.clickable {
                                onNoteAdd()
                            }.padding(8.dp)
                        )
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        items(notes, key = { it.id }) { note ->
                            PanelCard(card, Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        Modifier.weight(1f).clickable {
                                            onNoteEdit(note)
                                        }
                                    ) {
                                        Text(
                                            note.title,
                                            color = fg,
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        Text(
                                            note.body,
                                            color = muted,
                                            fontSize = 11.sp,
                                            maxLines = 3
                                        )
                                    }

                                    Text(
                                        "×",
                                        color = muted,
                                        modifier = Modifier.clickable {
                                            onNoteDelete(note)
                                        }.padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                "Settings" -> {
                    PanelCard(card, Modifier.fillMaxWidth()) {
                        Text(
                            "APPEARANCE",
                            color = muted,
                            fontSize = 10.sp
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Dark theme",
                                color = fg,
                                modifier = Modifier.weight(1f)
                            )

                            Switch(dark, onTheme)
                        }

                        HorizontalDivider(color = CARD2)

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Page animations",
                                color = fg,
                                modifier = Modifier.weight(1f)
                            )

                            Switch(animations, onAnimations)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    PanelCard(card, Modifier.fillMaxWidth()) {
                        Text(
                            "SYSTEM 4.2",
                            color = fg,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Minimal. Monochrome. Yours.",
                            color = muted,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Dock(
    page: String,
    fg: Color,
    onPage: (String) -> Unit,
    onAdd: () -> Unit
) {
    val dockItems = listOf(
        "Today" to "⌂",
        "Calendar" to "▦",
        "Stats" to "◫",
        "More" to "☰"
    )

    Row(
        Modifier.fillMaxWidth()
            .padding(top = 8.dp, bottom = 7.dp)
            .navigationBarsPadding()
            .clip(RoundedCornerShape(25.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF3B3B3B),
                        Color(0xFF202020),
                        Color(0xFF111111)
                    )
                )
            )
            .border(
                1.dp,
                Color(0xFF555555),
                RoundedCornerShape(25.dp)
            )
            .padding(horizontal = 5.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        dockItems.take(2).forEach { (name, symbol) ->
            DockItem(
                name,
                symbol,
                page,
                onPage,
                Modifier.weight(1f)
            )
        }

        Box(
            Modifier.weight(1f).padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.size(43.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White,
                                Color(0xFF999999)
                            )
                        )
                    )
                    .clickable {
                        onAdd()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "+",
                    color = Color.Black,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light
                )
            }
        }

        dockItems.drop(2).forEach { (name, symbol) ->
            DockItem(
                name,
                symbol,
                page,
                onPage,
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun DockItem(
    name: String,
    symbol: String,
    page: String,
    onPage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.clickable {
            onPage(name)
        }.padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            symbol,
            color = if (page == name) FG else MUTED,
            fontSize = 19.sp
        )

        Text(
            name,
            color = if (page == name) FG else MUTED,
            fontSize = 8.sp
        )
    }
}

// ----------------------------------------------------
// NEW TASK EDITOR
// ----------------------------------------------------

@Composable
fun TaskEditor(
    task: Task?,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember(task) {
        mutableStateOf(task?.title ?: "")
    }

    var detail by remember(task) {
        mutableStateOf(task?.detail ?: "")
    }

    var date by remember(task) {
        mutableStateOf(task?.date ?: defaultDate)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            shape = RoundedCornerShape(27.dp),
            color = Color(0xFF171717),
            border = BorderStroke(
                1.dp,
                Color(0xFF333333)
            )
        ) {
            Column(
                Modifier.padding(21.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (task == null) "NEW TASK" else "EDIT TASK",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        Text(
                            "Make it happen.",
                            color = Color(0xFF888888),
                            fontSize = 12.sp
                        )
                    }

                    Text(
                        "×",
                        color = Color(0xFF999999),
                        fontSize = 27.sp,
                        modifier = Modifier.clickable {
                            onDismiss()
                        }.padding(5.dp)
                    )
                }

                HorizontalDivider(
                    color = Color(0xFF303030)
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        "TASK NAME",
                        color = Color(0xFF999999),
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                "What do you need to do?",
                                color = Color(0xFF777777)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color(0xFF383838),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color.White
                        )
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        "DETAILS",
                        color = Color(0xFF999999),
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp
                    )

                    OutlinedTextField(
                        value = detail,
                        onValueChange = {
                            detail = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                "Add a short task description...",
                                color = Color(0xFF777777)
                            )
                        },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color(0xFF383838),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color.White
                        )
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        "SCHEDULE",
                        color = Color(0xFF999999),
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp
                    )

                    OutlinedTextField(
                        value = date,
                        onValueChange = {
                            date = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text("YYYY-MM-DD")
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color(0xFF383838),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color.White
                        )
                    )
                }

                Spacer(Modifier.height(2.dp))

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier.weight(1f)
                            .height(49.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color(0xFF252525))
                            .clickable {
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "CANCEL",
                            color = Color(0xFFAAAAAA),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box(
                        Modifier.weight(1.3f)
                            .height(49.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color.White)
                            .clickable {
                                if (
                                    title.isNotBlank() &&
                                    runCatching {
                                        LocalDate.parse(date)
                                    }.isSuccess
                                ) {
                                    onSave(
                                        title.trim(),
                                        detail.trim(),
                                        date
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "SAVE TASK  →",
                            color = Color.Black,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// NEW NOTES EDITOR
// ----------------------------------------------------

@Composable
fun NoteEditor(
    note: Note?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember(note) {
        mutableStateOf(note?.title ?: "")
    }

    var body by remember(note) {
        mutableStateOf(note?.body ?: "")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            shape = RoundedCornerShape(27.dp),
            color = Color(0xFF171717),
            border = BorderStroke(
                1.dp,
                Color(0xFF333333)
            )
        ) {
            Column(
                Modifier.padding(21.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (note == null) "NEW NOTE" else "EDIT NOTE",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        Text(
                            "A place for your thoughts.",
                            color = Color(0xFF888888),
                            fontSize = 12.sp
                        )
                    }

                    Text(
                        "×",
                        color = Color(0xFF999999),
                        fontSize = 27.sp,
                        modifier = Modifier.clickable {
                            onDismiss()
                        }.padding(5.dp)
                    )
                }

                HorizontalDivider(
                    color = Color(0xFF303030)
                )

                Text(
                    "NOTE TITLE",
                    color = Color(0xFF999999),
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            "Give your note a title...",
                            color = Color(0xFF777777)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color(0xFF383838),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color.White
                    )
                )

                Text(
                    "YOUR WRITING",
                    color = Color(0xFF999999),
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp
                )

                OutlinedTextField(
                    value = body,
                    onValueChange = {
                        body = it
                    },
                    modifier = Modifier.fillMaxWidth()
                        .height(190.dp),
                    placeholder = {
                        Text(
                            "Start writing here...",
                            color = Color(0xFF777777)
                        )
                    },
                    shape = RoundedCornerShape(15.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color(0xFF383838),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color.White
                    )
                )

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier.weight(1f)
                            .height(49.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color(0xFF252525))
                            .clickable {
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "CANCEL",
                            color = Color(0xFFAAAAAA),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box(
                        Modifier.weight(1.3f)
                            .height(49.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color.White)
                            .clickable {
                                if (title.isNotBlank()) {
                                    onSave(
                                        title.trim(),
                                        body.trim()
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "SAVE NOTE  →",
                            color = Color.Black,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
