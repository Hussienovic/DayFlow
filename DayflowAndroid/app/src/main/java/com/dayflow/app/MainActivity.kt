package com.dayflow.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val Ink = Color(0xFF20232A)
private val Muted = Color(0xFF858A96)
private val Blue = Color(0xFF3978F6)
private val Canvas = Color(0xFFF4F5F8)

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
    val index = remember(refresh) { TaskData.currentIndex(context) }
    val done = remember(refresh) { TaskData.completedCount(context) }
    val skipped = remember(refresh) { TaskData.skippedCount(context) }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Blue, background = Canvas, surface = Color.White,
            onBackground = Ink, onSurface = Ink
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = Canvas) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("DAYFLOW", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Text("Your day, in flow.", fontSize = 29.sp, fontWeight = FontWeight.Bold, color = Ink)
                        }
                        Surface(shape = RoundedCornerShape(50), color = Color.White) {
                            Text("  6:00 AM reset  ", Modifier.padding(vertical = 10.dp), color = Muted, fontSize = 11.sp)
                        }
                    }
                }
                item {
                    Surface(shape = RoundedCornerShape(28.dp), color = Color.White, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("TODAY'S PROGRESS", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.weight(1f))
                                Text("$done / ${TaskData.tasks.size} completed", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            LinearProgressIndicator(
                                progress = { done.toFloat() / TaskData.tasks.size },
                                modifier = Modifier.fillMaxWidth().height(7.dp),
                                color = Blue, trackColor = Color(0xFFE9ECF2)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                Text("✓ $done completed", color = Color(0xFF31856A), fontSize = 12.sp)
                                Text("↗ $skipped skipped", color = Muted, fontSize = 12.sp)
                                Text("${TaskData.tasks.size - done - skipped} pending", color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
                item {
                    Text("YOUR ROUTINE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                }
                items(count = TaskData.tasks.size) { i ->
                    val task = TaskData.tasks[i]
                    val status = remember(refresh, i) { TaskData.status(context, i) }
                    val isCurrent = i == index
                    Surface(
                        shape = RoundedCornerShape(23.dp),
                        color = if (isCurrent) Color(0xFFEAF0FF) else Color.White,
                        border = if (isCurrent) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD5E1FF)) else null,
                        modifier = Modifier.fillMaxWidth().animateContentSize()
                    ) {
                        Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(task.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${task.duration}  ·  ${task.detail}", fontSize = 12.sp, color = Muted)
                                }
                                StatusPill(status, isCurrent)
                            }
                            if (status == TaskStatus.PENDING && i == index) {
                                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    Button(
                                        onClick = {
                                            TaskData.setStatus(context, i, TaskStatus.COMPLETED)
                                            DayflowNotifications.refresh(context); refresh++
                                        },
                                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, null, Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp)); Text("Complete")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            TaskData.setStatus(context, i, TaskStatus.SKIPPED)
                                            DayflowNotifications.refresh(context); refresh++
                                        },
                                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.SkipNext, null, Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp)); Text("Skip")
                                    }
                                }
                            } else if (isCurrent) {
                                Text("This is your current task", color = Blue, fontSize = 12.sp)
                            }
                        }
                    }
                }
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("A gentle reminder", fontWeight = FontWeight.SemiBold)
                            Text("You don't need to follow a clock. Just move to the next task when you're ready.", color = Muted, fontSize = 13.sp)
                        }
                    }
                }
                item {
                    Text("Your progress is stored on this device.", color = Muted, fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun StatusPill(status: TaskStatus, current: Boolean) {
    val (label, color, bg) = when (status) {
        TaskStatus.COMPLETED -> Triple("Completed", Color(0xFF278567), Color(0xFFE6F5EF))
        TaskStatus.SKIPPED -> Triple("Skipped", Muted, Color(0xFFF0F1F4))
        TaskStatus.PENDING -> if (current) Triple("Now", Blue, Color(0xFFDCE7FF)) else Triple("Upcoming", Muted, Color(0xFFF1F2F5))
    }
    Surface(color = bg, shape = RoundedCornerShape(30.dp)) {
        Text(label, Modifier.padding(horizontal = 11.dp, vertical = 6.dp), color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
