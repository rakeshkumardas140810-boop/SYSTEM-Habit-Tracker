
package com.system.habittracker

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DarkBg = Color(0xFF101014)
private val CardBg = Color(0xFF1B1B23)
private val Purple = Color(0xFF9B7BFF)
private val Muted = Color(0xFF9995A5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SystemApp(this) }
    }
}

@Composable
fun SystemApp(context: Context) {
    val prefs = remember {
        context.getSharedPreferences("system_v2", Context.MODE_PRIVATE)
    }

    var habits by remember {
        mutableStateOf(
            prefs.getString("habits", "Study|Exercise|Read")!!
                .split("|").filter { it.isNotBlank() }
        )
    }

    val today = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    var completed by remember {
        mutableStateOf(
            prefs.getStringSet("completed_$today", emptySet())?.toSet()
                ?: emptySet()
        )
    }

    var mood by remember { mutableFloatStateOf(prefs.getFloat("mood", 3f)) }
    var productivity by remember {
        mutableFloatStateOf(prefs.getFloat("productivity", 50f))
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var darkMode by remember { mutableStateOf(prefs.getBoolean("dark", true)) }
    var accentChoice by remember { mutableIntStateOf(prefs.getInt("accent", 0)) }

    val accents = listOf(
        Color(0xFF9B7BFF),
        Color(0xFF55B8FF),
        Color(0xFF52D6A5),
        Color(0xFFFFA45B),
        Color(0xFFFF78A8)
    )
    val accent = accents[accentChoice.coerceIn(0, 4)]

    fun saveHabits(list: List<String>) {
        habits = list
        prefs.edit().putString("habits", list.joinToString("|")).apply()
    }

    fun toggleHabit(name: String) {
        completed = if (name in completed) completed - name else completed + name
        prefs.edit().putStringSet("completed_$today", completed).apply()
    }

    MaterialTheme(
        colorScheme = if (darkMode) {
            darkColorScheme(
                primary = accent,
                background = DarkBg,
                surface = CardBg
            )
        } else {
            lightColorScheme(
                primary = accent,
                background = Color(0xFFF5F3FA),
                surface = Color.White
            )
        }
    ) {
        val bg = if (darkMode) DarkBg else Color(0xFFF5F3FA)
        val card = if (darkMode) CardBg else Color.White
        val textColor = if (darkMode) Color.White else Color(0xFF24212D)

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = bg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            "SYSTEM",
                            color = textColor,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Build your better self.",
                            color = Muted,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date()),
                        color = Muted,
                        fontSize = 13.sp
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> HomeScreen(
                            habits, completed, mood, productivity,
                            accent, card, textColor,
                            onToggle = { toggleHabit(it) },
                            onAdd = { showAdd = true }
                        )
                        1 -> HabitsScreen(
                            habits, completed, accent, card, textColor,
                            onToggle = { toggleHabit(it) },
                            onDelete = { saveHabits(habits - it) },
                            onAdd = { showAdd = true }
                        )
                        2 -> InsightsScreen(
                            habits, completed, mood, productivity,
                            accent, card, textColor,
                            onMoodChange = {
                                mood = it
                                prefs.edit().putFloat("mood", it).apply()
                            },
                            onProductivityChange = {
                                productivity = it
                                prefs.edit().putFloat("productivity", it).apply()
                            }
                        )
                        3 -> SettingsScreen(
                            darkMode, accentChoice, card, textColor,
                            onThemeChange = {
                                darkMode = it
                                prefs.edit().putBoolean("dark", it).apply()
                            },
                            onAccentChange = {
                                accentChoice = it
                                prefs.edit().putInt("accent", it).apply()
                            }
                        )
                    }
                }

                NavigationBar(
                    containerColor = card,
                    contentColor = accent
                ) {
                    val labels = listOf("Home", "Habits", "Insights", "Settings")
                    val icons = listOf(
                        Icons.Outlined.Home,
                        Icons.Outlined.CheckCircle,
                        Icons.Outlined.ShowChart,
                        Icons.Outlined.Settings
                    )
                    labels.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(icons[index], contentDescription = label) },
                            label = { Text(label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = accent,
                                selectedTextColor = accent,
                                indicatorColor = accent.copy(alpha = 0.15f),
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        }

        if (showAdd) {
            AddHabitDialog(
                onDismiss = { showAdd = false },
                onAdd = {
                    if (it.isNotBlank() && it !in habits) saveHabits(habits + it)
                    showAdd = false
                }
            )
        }
    }
}

@Composable
fun HomeScreen(
    habits: List<String>,
    completed: Set<String>,
    mood: Float,
    productivity: Float,
    accent: Color,
    card: Color,
    textColor: Color,
    onToggle: (String) -> Unit,
    onAdd: () -> Unit
) {
    val progress = if (habits.isEmpty()) 0f
        else completed.size.toFloat() / habits.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Overview", color = textColor, fontSize = 23.sp,
                fontWeight = FontWeight.Bold)
            Text("Your daily progress at a glance.", color = Muted, fontSize = 13.sp)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = card),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("DAILY PROGRESS", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${(progress * 100).toInt()}%",
                        color = accent,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = accent,
                        trackColor = Muted.copy(alpha = 0.2f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("${completed.size} of ${habits.size} habits completed",
                        color = Muted, fontSize = 12.sp)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Habits", "${habits.size}", card, textColor, Modifier.weight(1f))
                StatCard("Completed", "${completed.size}", card, textColor, Modifier.weight(1f))
            }
        }

        item {
            Text("Today's habits", color = textColor, fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold)
        }

        if (habits.isEmpty()) {
            item { Text("No habits yet. Add your first habit.", color = Muted) }
        }

        items(habits) { habit ->
            HabitRow(habit, habit in completed, accent, card, textColor) {
                onToggle(habit)
            }
        }

        item {
            OutlinedButton(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Add a habit")
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    card: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = card),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Text(value, color = textColor, fontSize = 25.sp,
                fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun HabitRow(
    name: String,
    isDone: Boolean,
    accent: Color,
    card: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = card),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (isDone) Icons.Outlined.CheckCircle else Icons.Outlined.Circle,
                contentDescription = null,
                tint = if (isDone) accent else Muted
            )
            Spacer(Modifier.width(12.dp))
            Text(
                name,
                color = textColor,
                modifier = Modifier.weight(1f),
                fontSize = 15.sp
            )
            Text(
                if (isDone) "DONE" else "MARK",
                color = if (isDone) accent else Muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun HabitsScreen(
    habits: List<String>,
    completed: Set<String>,
    accent: Color,
    card: Color,
    textColor: Color,
    onToggle: (String) -> Unit,
    onDelete: (String) -> Unit,
    onAdd: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("Your habits", color = textColor, fontSize = 24.sp,
            fontWeight = FontWeight.Bold)
        Text("Create consistency, one day at a time.", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))

        Button(
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Add new habit")
        }

        Spacer(Modifier.height(14.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(habits) { habit ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = card),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = habit in completed,
                            onCheckedChange = { onToggle(habit) },
                            colors = CheckboxDefaults.colors(checkedColor = accent)
                        )
                        Text(habit, color = textColor, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDelete(habit) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete habit",
                                tint = Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InsightsScreen(
    habits: List<String>,
    completed: Set<String>,
    mood: Float,
    productivity: Float,
    accent: Color,
    card: Color,
    textColor: Color,
    onMoodChange: (Float) -> Unit,
    onProductivityChange: (Float) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Insights", color = textColor, fontSize = 24.sp,
                fontWeight = FontWeight.Bold)
            Text("Understand your day.", color = Muted, fontSize = 13.sp)
        }

        item {
            StatCard(
                "Today's completion",
                if (habits.isEmpty()) "0%" else
                    "${(completed.size * 100 / habits.size)}%",
                card, textColor, Modifier.fillMaxWidth()
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = card),
                shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("How is your mood?", color = textColor,
                        fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        listOf("Very low", "Low", "Okay", "Good", "Great")
                            [mood.toInt().coerceIn(1, 5) - 1],
                        color = accent
                    )
                    Slider(
                        value = mood,
                        onValueChange = onMoodChange,
                        valueRange = 1f..5f,
                        steps = 3,
                        colors = SliderDefaults.colors(thumbColor = accent,
                            activeTrackColor = accent)
                    )
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = card),
                shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Productivity", color = textColor,
                        fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text("${productivity.toInt()}%", color = accent,
                        fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = productivity,
                        onValueChange = onProductivityChange,
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = accent,
                            activeTrackColor = accent)
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    darkMode: Boolean,
    accentChoice: Int,
    card: Color,
    textColor: Color,
    onThemeChange: (Boolean) -> Unit,
    onAccentChange: (Int) -> Unit
) {
    val colors = listOf(
        Color(0xFF9B7BFF),
        Color(0xFF55B8FF),
        Color(0xFF52D6A5),
        Color(0xFFFFA45B),
        Color(0xFFFF78A8)
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", color = textColor, fontSize = 24.sp,
            fontWeight = FontWeight.Bold)
        Text("Make SYSTEM yours.", color = Muted, fontSize = 13.sp)

        Card(colors = CardDefaults.cardColors(containerColor = card),
            shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text("Appearance", color = textColor, fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark theme", color = textColor, modifier = Modifier.weight(1f))
                    Switch(checked = darkMode, onCheckedChange = onThemeChange)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = card),
            shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text("Accent colour", color = textColor, fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    colors.forEachIndexed { index, color ->
                        Surface(
                            onClick = { onAccentChange(index) },
                            shape = RoundedCornerShape(50),
                            color = color,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (accentChoice == index) {
                                    Icon(Icons.Outlined.Check, contentDescription = null,
                                        tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = card),
            shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text("About SYSTEM", color = textColor, fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text("SYSTEM 2.0", color = Muted)
                Text("Your personal habit and productivity tracker.",
                    color = Muted, fontSize = 12.sp)
                Text("Offline storage", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun AddHabitDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New habit") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Habit name") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { onAdd(name.trim()) }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
         
