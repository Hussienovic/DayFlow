package com.dayflow.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.YearMonth

private val Background = Color(0xFF090A0C)
private val SurfaceDark = Color(0xCC211B38)
private val SurfaceRaised = Color(0xCC30264C)
private val PrimaryText = Color(0xFFF5F5F7)
private val SecondaryText = Color(0xFF92949D)
private val Accent = Color(0xFFB5C7FF)

class MainActivity : ComponentActivity() {
    private val requestPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TaskData.ensureFreshDay(this)
        TaskData.scheduleNextReset(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        DayflowNotifications.refresh(this)
        setContent { DayflowApp() }
    }

    override fun onResume() {
        super.onResume()
        TaskData.ensureFreshDay(this)
        DayflowNotifications.refresh(this)
    }
}

@Composable
fun DayflowApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val today = TaskData.logicalDate()
    val currentIndex = remember(refresh) { TaskData.currentIndex(context) }
    val completed = remember(refresh) { TaskData.completedCount(context) }
    val skipped = remember(refresh) { TaskData.skippedCount(context) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent, onPrimary = Color(0xFF11141C),
            background = Background, surface = SurfaceDark,
            onBackground = PrimaryText, onSurface = PrimaryText
        )
    ) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF111216), contentColor = PrimaryText) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.Home, contentDescription = "Today") },
                        label = { Text("Today") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Accent, selectedTextColor = Accent,
                            indicatorColor = Color(0xFF303544), unselectedIconColor = SecondaryText,
                            unselectedTextColor = SecondaryText
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Rounded.GridView, contentDescription = "Tracker") },
                        label = { Text("Tracker") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Accent, selectedTextColor = Accent,
                            indicatorColor = Color(0xFF303544), unselectedIconColor = SecondaryText,
                            unselectedTextColor = SecondaryText
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Rounded.Tune, contentDescription = "My tasks") },
                        label = { Text("My tasks") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Accent, selectedTextColor = Accent,
                            indicatorColor = Color(0xFF303544), unselectedIconColor = SecondaryText,
                            unselectedTextColor = SecondaryText
                        )
                    )
                }
            }
        ) { padding ->
            if (selectedTab == 0) {
                TodayScreen(
                    modifier = Modifier.padding(padding),
                    refresh = refresh,
                    currentIndex = currentIndex,
                    completed = completed,
                    skipped = skipped,
                    onAction = { index, status ->
                        TaskData.setStatus(context, index, status)
                        DayflowNotifications.refresh(context)
                        refresh++
                    }
                )
            } else if (selectedTab == 1) {
                TrackerScreen(
                    modifier = Modifier.padding(padding),
                    refresh = refresh
                )
            } else {
                CustomizeScreen(
                    modifier = Modifier.padding(padding),
                    onChanged = { refresh++; DayflowNotifications.refresh(context) }
                )
            }
        }
    }
}

@Composable
private fun TodayScreen(
    modifier: Modifier,
    refresh: Int,
    currentIndex: Int,
    completed: Int,
    skipped: Int,
    onAction: (Int, TaskStatus) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val date = TaskData.logicalDate()
    LazyColumn(
        modifier = modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF100C20), Color(0xFF17112B), Color(0xFF090A0C)))),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 25.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        item {
            Text(date.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM")).uppercase(),
                color = SecondaryText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(9.dp))
            Text("Your day,\nin flow.", color = PrimaryText, fontSize = 35.sp, lineHeight = 39.sp,
                fontWeight = FontWeight.Bold, letterSpacing = (-1.1).sp)
            Spacer(Modifier.height(6.dp))
            Text("One thing at a time.", color = SecondaryText, fontSize = 15.sp)
        }
        item {
            Surface(color = SurfaceDark, shape = RoundedCornerShape(25.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(19.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("DAILY PROGRESS", color = SecondaryText, fontSize = 10.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, modifier = Modifier.weight(1f))
                        Text("$completed / ${TaskData.activeTasks(context).size}", color = Accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    LinearProgressIndicator(
                        progress = { if (TaskData.activeTasks(context).isEmpty()) 0f else completed.toFloat() / TaskData.activeTasks(context).size },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = Accent, trackColor = Color(0xFF353740)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                        Text("$completed done", color = Color(0xFF8FD2B1), fontSize = 11.sp)
                        Text("$skipped skipped", color = SecondaryText, fontSize = 11.sp)
                        Text("${(TaskData.activeTasks(context).size - completed - skipped).coerceAtLeast(0)} left", color = SecondaryText, fontSize = 11.sp)
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("YOUR ROUTINE", color = SecondaryText, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.weight(1f))
                Text("Resets at 6:00 AM", color = SecondaryText, fontSize = 10.sp)
            }
        }
        items(TaskData.activeTasks(context).size) { i ->
            val task = TaskData.activeTasks(context)[i]
            val status = remember(refresh, i) { TaskData.status(context, task.id) }
            val isCurrent = i == currentIndex
            Surface(
                color = if (isCurrent) Color(0xFF242A38) else SurfaceDark,
                shape = RoundedCornerShape(22.dp),
                border = if (isCurrent) BorderStroke(1.dp, Color(0xFF53658F)) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).background(Color(task.color).copy(alpha = 0.17f), CircleShape),
                            contentAlignment = Alignment.Center) {
                            Text(task.title.take(1), color = Color(task.color), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(task.title, color = PrimaryText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(task.duration, color = SecondaryText, fontSize = 12.sp)
                        }
                        TaskStatusLabel(status, isCurrent)
                    }
                    Text(task.detail, color = SecondaryText, fontSize = 12.sp, lineHeight = 17.sp)
                    if (isCurrent) {
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            Button(
                                onClick = { onAction(i, TaskStatus.COMPLETED) },
                                modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF171A22))
                            ) {
                                Icon(Icons.Rounded.Check, null, Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp)); Text("Complete", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { onAction(i, TaskStatus.SKIPPED) },
                                modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp),
                                border = BorderStroke(1.dp, Color(0xFF4A4C55))
                            ) {
                                Icon(Icons.Rounded.SkipNext, null, Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp)); Text("Skip", color = PrimaryText)
                            }
                        }
                    }
                }
            }
        }
        item {
            Surface(color = SurfaceDark, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Keep your own pace.", color = PrimaryText, fontWeight = FontWeight.SemiBold)
                    Text("No fixed timetable. Finish a task, then move on when you're ready. Your progress stays on this device.",
                        color = SecondaryText, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}


@Composable
private fun CustomizeScreen(modifier: Modifier, onChanged: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<DayTask?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    val tasks = remember(refresh) { TaskData.tasks(context) }
    LazyColumn(modifier = modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF100C20), Color(0xFF17112B), Color(0xFF090A0C)))), contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("MAKE IT YOURS", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(8.dp))
            Text("Your tasks", color = PrimaryText, fontSize = 31.sp, fontWeight = FontWeight.Bold)
            Text("Only track what matters to you.", color = SecondaryText, fontSize = 14.sp)
        }
        item {
            Button(onClick = { editing = null; showEditor = true }, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Create a task")
            }
        }
        items(tasks, key = { it.id }) { task ->
            Surface(color = SurfaceDark, shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).background(Color(task.color).copy(alpha = .18f), CircleShape), contentAlignment = Alignment.Center) {
                        Text(task.title.take(1).uppercase(), color = Color(task.color), fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(task.title, color = PrimaryText, fontWeight = FontWeight.SemiBold)
                        Text(task.duration, color = SecondaryText, fontSize = 11.sp)
                        if (!task.enabled) Text("Hidden from daily routine", color = SecondaryText, fontSize = 10.sp)
                    }
                    Switch(checked = task.enabled, onCheckedChange = {
                        TaskData.updateTask(context, task.copy(enabled = it)); refresh++; onChanged()
                    })
                    IconButton(onClick = { editing = task; showEditor = true }) {
                        Icon(Icons.Rounded.Edit, "Edit task", tint = Accent)
                    }
                    IconButton(onClick = { TaskData.deleteTask(context, task.id); refresh++; onChanged() }) {
                        Icon(Icons.Rounded.Delete, "Delete task", tint = Color(0xFFE58D9B))
                    }
                }
            }
        }
        item {
            Text("Changes are saved on this device. Disabling a task hides it from your daily routine without deleting its past history.",
                color = SecondaryText, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
    if (showEditor) {
        TaskEditorDialog(
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { title, detail, duration ->
                if (editing == null) TaskData.addTask(context, title, detail, duration, 0xFF9B85E8)
                else TaskData.updateTask(context, editing!!.copy(title = title, detail = detail, duration = duration))
                showEditor = false; refresh++; onChanged()
            }
        )
    }
}

@Composable
private fun TaskEditorDialog(
    initial: DayTask?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var detail by remember(initial) { mutableStateOf(initial?.detail ?: "") }
    var duration by remember(initial) { mutableStateOf(initial?.duration ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create task" else "Edit task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task name") }, singleLine = true)
                OutlinedTextField(value = detail, onValueChange = { detail = it }, label = { Text("Description") }, minLines = 2)
                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Duration") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (title.isNotBlank()) onSave(title.trim(), detail.trim(), duration.trim()) },
                enabled = title.isNotBlank()) { Text("Save", color = Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun TaskStatusLabel(status: TaskStatus, current: Boolean) {
    val label = when (status) {
        TaskStatus.COMPLETED -> "Done"
        TaskStatus.SKIPPED -> "Skipped"
        TaskStatus.PENDING -> if (current) "Now" else "Next"
    }
    val tint = when (status) {
        TaskStatus.COMPLETED -> Color(0xFF8FD2B1)
        TaskStatus.SKIPPED -> SecondaryText
        TaskStatus.PENDING -> if (current) Accent else SecondaryText
    }
    Surface(color = tint.copy(alpha = 0.12f), shape = RoundedCornerShape(30.dp)) {
        Text(label, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = tint,
            fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TrackerScreen(modifier: Modifier, refresh: Int) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var month by remember { mutableStateOf(YearMonth.from(TaskData.logicalDate())) }
    val days = month.lengthOfMonth()
    val today = TaskData.logicalDate()
    val monthCompleted = (1..days).sumOf { day ->
        val date = month.atDay(day)
        TaskData.completedCount(context, date)
    }
    val possible = days * TaskData.activeTasks(context).size
    LazyColumn(
        modifier = modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF100C20), Color(0xFF17112B), Color(0xFF090A0C)))),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        item {
            Text("YOUR HISTORY", color = SecondaryText, fontSize = 10.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(8.dp))
            Text("Monthly tracker", color = PrimaryText, fontSize = 30.sp,
                fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp)
            Text("Small steps add up.", color = SecondaryText, fontSize = 14.sp)
        }
        item {
            Surface(color = SurfaceDark, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(month.month.name.lowercase().replaceFirstChar { it.uppercase() } + " ${month.year}",
                            color = PrimaryText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { month = month.minusMonths(1) }) { Text("‹", color = Accent, fontSize = 22.sp) }
                        TextButton(onClick = { month = month.plusMonths(1) }) { Text("›", color = Accent, fontSize = 22.sp) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonthStat("Completed", monthCompleted.toString(), Color(0xFF8FD2B1), Modifier.weight(1f))
                        MonthStat("Daily average", String.format("%.1f", monthCompleted.toFloat() / days), Accent, Modifier.weight(1f))
                        MonthStat("Possible", possible.toString(), SecondaryText, Modifier.weight(1f))
                    }
                    Text("DAILY COMPLETIONS", color = SecondaryText, fontSize = 9.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("M","T","W","T","F","S","S").forEach {
                            Text(it, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                                color = SecondaryText, fontSize = 10.sp)
                        }
                    }
                    val offset = month.atDay(1).dayOfWeek.value - 1
                    val cellCount = ((offset + days + 6) / 7) * 7
                    for (weekStart in 0 until cellCount step 7) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (cell in weekStart until weekStart + 7) {
                                val day = cell - offset + 1
                                if (day in 1..days) {
                                    val date = month.atDay(day)
                                    val count = TaskData.completedCount(context, date)
                                    val intensity = if (TaskData.activeTasks(context).isEmpty()) 0f else count.toFloat() / TaskData.activeTasks(context).size
                                    val bg = when {
                                        count == 0 -> Color(0xFF303139)
                                        intensity < 0.35f -> Color(0xFF46516D)
                                        intensity < 0.7f -> Color(0xFF687FAF)
                                        else -> Color(0xFFB5C7FF)
                                    }
                                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.fillMaxWidth().aspectRatio(1f)
                                            .background(bg, RoundedCornerShape(7.dp)),
                                            contentAlignment = Alignment.Center) {
                                            Text(day.toString(), color = if (intensity >= 0.7f) Color(0xFF151923) else PrimaryText,
                                                fontSize = 10.sp, fontWeight = if (date == today) FontWeight.Bold else FontWeight.Normal)
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Less", color = SecondaryText, fontSize = 10.sp)
                        listOf(Color(0xFF303139), Color(0xFF46516D), Color(0xFF687FAF), Color(0xFFB5C7FF)).forEach {
                            Box(Modifier.size(12.dp).background(it, RoundedCornerShape(3.dp)))
                        }
                        Text("More", color = SecondaryText, fontSize = 10.sp)
                    }
                }
            }
        }
        item {
            Text("HABIT HISTORY", color = SecondaryText, fontSize = 10.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        }
        items(TaskData.activeTasks(context).size) { i ->
            val task = TaskData.activeTasks(context)[i]
            val count = (1..days).count { day ->
                TaskData.status(context, task.id, month.atDay(day)) == TaskStatus.COMPLETED
            }
            Surface(color = SurfaceDark, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(task.title, color = PrimaryText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f))
                        Text("$count / $days days", color = Accent, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (day in 1..days) {
                            val status = TaskData.status(context, task.id, month.atDay(day))
                            val color = when (status) {
                                TaskStatus.COMPLETED -> Color(task.color)
                                TaskStatus.SKIPPED -> Color(0xFF55565E)
                                TaskStatus.PENDING -> Color(0xFF303139)
                            }
                            Box(Modifier.weight(1f).height(13.dp).background(color, RoundedCornerShape(3.dp)))
                        }
                    }
                }
            }
        }
        item {
            Text("History is saved locally and remains available when a new day begins.",
                color = SecondaryText, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun MonthStat(label: String, value: String, tint: Color, modifier: Modifier) {
    Column(modifier.background(SurfaceRaised, RoundedCornerShape(14.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, color = tint, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(label, color = SecondaryText, fontSize = 9.sp, maxLines = 1)
    }
}
