
package com.system.habittracker

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("system_data", Context.MODE_PRIVATE)

        setContent {
            var dark by remember {
                mutableStateOf(prefs.getBoolean("dark", true))
            }

            MaterialTheme(
                colorScheme = if (dark) darkColorScheme() else lightColorScheme()
            ) {
                SystemApp(prefs, dark) {
                    dark = !dark
                    prefs.edit().putBoolean("dark", dark).apply()
                }
            }
        }
    }
}

@Composable
fun SystemApp(
    prefs: android.content.SharedPreferences,
    dark: Boolean,
    toggleTheme: () -> Unit
) {
    val habits = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getString("habits", "Study,Exercise,Reading,Planning")!!.split("|"))
        }
    }

    val checked = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getStringSet("checked", emptySet()) ?: emptySet())
        }
    }

    var newHabit by remember { mutableStateOf("") }
    var mood by remember {
        mutableStateOf(prefs.getString("mood", "Good") ?: "Good")
    }
    var minutes by remember {
        mutableStateOf(prefs.getString("minutes", "0") ?: "0")
    }

    val completed = habits.count { checked.contains(it) }
    val progress = if (habits.isEmpty()) 0f
        else completed.toFloat() / habits.size

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("SYSTEM", style = MaterialTheme.typography.headlineLarge)
                    Text("YOUR DAILY DASHBOARD")
                }
                TextButton(onClick = toggleTheme) {
                    Text(if (dark) "LIGHT ☀" else "DARK ☾")
                }
            }

            Spacer(Modifier.height(24.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("TODAY'S PROGRESS")
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "$completed / ${habits.size} habits completed",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Text("DAILY HABITS", style = MaterialTheme.typography.titleLarge)

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(habits) { habit ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked.contains(habit),
                            onCheckedChange = { value ->
                                if (value) checked.add(habit)
                                else checked.remove(habit)

                                prefs.edit()
                                    .putStringSet("checked", checked.toSet())
                                    .apply()
                            }
                        )
                        Text(habit)
                    }
                }

                item {
                    OutlinedTextField(
                        value = newHabit,
                        onValueChange = { newHabit = it },
                        label = { Text("Add a new habit") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            val name = newHabit.trim()
                            if (name.isNotEmpty() && !habits.contains(name)) {
                                habits.add(name)
                                prefs.edit()
                                    .putString("habits", habits.joinToString("|"))
                                    .apply()
                                newHabit = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ADD HABIT +")
                    }
                }

                item {
                    Spacer(Modifier.height(12.dp))
                    Text("HOW ARE YOU FEELING?",
                        style = MaterialTheme.typography.titleLarge)

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("Great", "Good", "Okay", "Low").forEach {
                            FilterChip(
                                selected = mood == it,
                                onClick = {
                                    mood = it
                                    prefs.edit().putString("mood", it).apply()
                                },
                                label = { Text(it) }
                            )
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(16.dp))
                    Text("PRODUCTIVITY",
                        style = MaterialTheme.typography.titleLarge)

                    OutlinedTextField(
                        value = minutes,
                        onValueChange = {
                            minutes = it.filter { c -> c.isDigit() }
                            prefs.edit().putString("minutes", minutes).apply()
                        },
                        label = { Text("Productive minutes today") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    Spacer(Modifier.height(20.dp))
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp)) {
                            Text("DAILY ANALYSIS",
                                style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(12.dp))
                            Text("Habits completed: $completed/${habits.size}")
                            Text("Mood: $mood")
                            Text("Productive time: $minutes minutes")
                            Text(
                                "Completion: ${(progress * 100).toInt()}%"
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        "SYSTEM  •  BUILD YOUR DAY",
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }
}
