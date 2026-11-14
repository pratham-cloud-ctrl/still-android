@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package app.still.focus

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.function.Consumer

internal val FocusBlack = Color(0xFF000000)
internal val FocusWhite = Color(0xFFFFFFFF)
internal val FocusAccent = Color(0xFFFFFFFF)
private val FocusGrey = Color(0xFFB8B8B8)
private val FocusPanel = Color(0xFF1A1A1A)
private val FocusError = Color(0xFFFFFFFF)
private val FocusShape = RoundedCornerShape(22.dp)

@Composable
internal fun AttentionToday(data: AppData, busy: Boolean, selectedList: TaskList, onSelectList: (TaskList) -> Unit, onEdit: (Task) -> Unit, onCheck: (Task) -> Unit,
    onQuickAdd: (String, String, (Boolean) -> Unit) -> Unit, onMovePlan: (Task) -> Unit,
    onApply: () -> Unit, onStudio: () -> Unit, onCheckIn: () -> Unit) {
    var filter by rememberSaveable(selectedList) { mutableStateOf(TaskFilter.ALL) }
    val listTasks = tasksForList(data, selectedList)
    var query by rememberSaveable(selectedList) { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var completedOpen by rememberSaveable(selectedList) { mutableStateOf<Boolean?>(null) }
    val filtered = matchingTasks(visibleTasks(listTasks, filter), query)
    val pending = focusTasks(filtered)
    val completed = filtered.filter { it.done }
    val showCompleted = query.isNotBlank() || (completedOpen ?: pending.isEmpty())
    val haptic = LocalHapticFeedback.current
    val appContext = LocalContext.current.applicationContext
    val controller = remember(appContext) { CheckInController.get(appContext) }
    val checkStatus by controller.status.collectAsStateWithLifecycle()
    val options by controller.options.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize().background(FocusBlack).testTag("task-list"),
        contentPadding = PaddingValues(24.dp, 12.dp, 24.dp, 110.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (selectedList == TaskList.DAY) "Make today count." else "Make room for the week.",
                        color = FocusWhite, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("${listTasks.count { !it.done }} left · ${listTasks.count { it.done }} complete", color = FocusGrey, fontSize = 12.sp)
                }
                TextButton(onClick = { searching = !searching; if (!searching) query = "" },
                    colors = ButtonDefaults.textButtonColors(contentColor = FocusWhite), modifier = Modifier.testTag("toggle-search")) {
                    Text(if (searching) "Close" else "Search")
                }
            }
            if (listTasks.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(progress = { listTasks.count { it.done }.toFloat() / listTasks.size },
                    modifier = Modifier.fillMaxWidth().height(3.dp).semantics { contentDescription = "${selectedList.label} progress" },
                    color = FocusWhite, trackColor = FocusPanel)
            }
        }
        item {
            TaskListChoices(selectedList, onSelectList, dark = true, tagPrefix = "plan")
        }
        if (searching) item {
            OutlinedTextField(query, onValueChange = { query = it.take(160) }, label = { Text("Search titles and private notes") },
                singleLine = true, modifier = Modifier.fillMaxWidth().testTag("task-search"),
                colors = darkFieldColors(), shape = RoundedCornerShape(16.dp))
            Text("Search stays in ${selectedList.label}. Notes remain private.", color = FocusGrey, fontSize = 11.sp,
                modifier = Modifier.padding(top = 6.dp))
        }
        item(key = "capture-${selectedList.name}") { QuickTaskCapture(selectedList, busy, onQuickAdd) }
        item {
            Surface(onClick = onCheckIn, color = FocusPanel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().testTag("open-check-in")) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).background(if (checkStatus.running) FocusAccent else FocusGrey, CircleShape))
                    Spacer(Modifier.width(10.dp))
                    Text("Unlock check-in", color = FocusWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(if (checkStatus.running && options.snoozedUntil > System.currentTimeMillis()) "Snoozed"
                        else if (checkStatus.running) "Active" else "Set up", color = FocusGrey, fontSize = 11.sp)
                    Spacer(Modifier.width(8.dp)); Text("→", color = FocusAccent, fontSize = 18.sp)
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TaskFilter.entries) { choice ->
                    FilterChip(filter == choice, onClick = { filter = choice }, label = { Text(choice.label) },
                        colors = FilterChipDefaults.filterChipColors(containerColor = FocusBlack, labelColor = FocusGrey,
                            selectedContainerColor = FocusAccent, selectedLabelColor = FocusBlack),
                        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = filter == choice, borderColor = FocusGrey.copy(alpha=.3f)))
                }
            }
        }
        if (filtered.isEmpty()) item {
            Column(Modifier.fillMaxWidth().clip(FocusShape).background(FocusPanel).padding(24.dp)) {
                Text(if (query.isNotBlank()) "NO MATCHES." else when (filter) { TaskFilter.FOCUS -> "PICK WHAT MATTERS."; TaskFilter.TODAY -> "NOTHING DUE TODAY."; TaskFilter.ALL -> "START WITH ONE THING." }, color = FocusWhite,
                    fontSize = 25.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text(if (query.isNotBlank()) "Try another word or check your other list." else when (filter) { TaskFilter.ALL -> "Capture a task above, or use + for notes and more options.";
                    TaskFilter.TODAY -> "Tasks due today or earlier will appear here.";
                    TaskFilter.FOCUS -> "Star a task in the editor to put it first." }, color = FocusGrey, fontSize = 13.sp, lineHeight = 20.sp)
            }
        }
        items(pending, key = { it.id }) { task ->
            val isPrimary = pending.firstOrNull()?.id == task.id
            AttentionTask(task, isPrimary, Modifier.animateItem(), onEdit = { onEdit(task) }, onMovePlan = { onMovePlan(task) }, onCheck = {
                haptic.performHapticFeedback(if (task.done) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                onCheck(task)
            })
        }
        if (completed.isNotEmpty()) {
            item {
                TextButton(onClick = { completedOpen = !showCompleted }, enabled = query.isBlank(), modifier = Modifier.testTag("completed-section"),
                    colors = ButtonDefaults.textButtonColors(contentColor = FocusGrey, disabledContentColor = FocusGrey)) {
                    Text("Completed · ${completed.size}${if (showCompleted) "  −" else "  +"}")
                }
            }
            if (showCompleted) items(completed, key = { it.id }) { task ->
                AttentionTask(task, false, Modifier.animateItem(), onEdit = { onEdit(task) }, onMovePlan = { onMovePlan(task) }, onCheck = { onCheck(task) })
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(FocusShape).background(FocusPanel).padding(18.dp)) {
                Text("TAKE THE LIST WITH YOU.", color = FocusAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.height(8.dp))
                Text("Show Today, This week, or both. Choose your wallpaper layout in Studio.", color = FocusGrey, fontSize = 13.sp, lineHeight = 19.sp)
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onApply, enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = FocusAccent, contentColor = FocusBlack)) { Text("Set wallpaper") }
                    TextButton(onClick = onStudio, colors = ButtonDefaults.textButtonColors(contentColor = FocusWhite)) { Text("Open Studio") }
                }
            }
        }
    }
}

@Composable private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = FocusWhite, unfocusedTextColor = FocusWhite, cursorColor = FocusWhite,
    focusedBorderColor = FocusWhite, unfocusedBorderColor = FocusGrey.copy(alpha = .45f),
    focusedLabelColor = FocusWhite, unfocusedLabelColor = FocusGrey,
    focusedContainerColor = FocusBlack, unfocusedContainerColor = FocusBlack,
    focusedPlaceholderColor = FocusGrey, unfocusedPlaceholderColor = FocusGrey)

@Composable private fun QuickTaskCapture(list: TaskList, busy: Boolean,
    onAdd: (String, String, (Boolean) -> Unit) -> Unit) {
    var text by rememberSaveable(list) { mutableStateOf("") }
    var date by rememberSaveable(list) { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val submit = {
        if (text.isNotBlank() && !saving && !busy) {
            saving = true; error = false
            onAdd(text.trim(), date) { success ->
                saving = false
                if (success) { text = ""; date = "" } else error = true
            }
        }
    }
    Column {
        OutlinedTextField(text, onValueChange = { if (!saving) { text = it.replace('\n', ' ').take(160); error = false } },
            modifier = Modifier.fillMaxWidth().testTag("quick-task"), singleLine = true,
            placeholder = { Text(if (list == TaskList.DAY) "Add a task for today…" else "Capture something for the week…", fontSize = 13.sp) },
            colors = darkFieldColors(), shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { submit() }),
            trailingIcon = {
                TextButton(onClick = submit, enabled = text.isNotBlank() && !saving && !busy,
                    modifier = Modifier.testTag("quick-add"), colors = ButtonDefaults.textButtonColors(
                        contentColor = FocusWhite, disabledContentColor = FocusGrey.copy(alpha = .5f))) {
                    Text(if (saving) "Saving…" else "Add")
                }
            })
        if (text.isNotBlank()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("No date" to "", "Today" to LocalDate.now().toString(), "Tomorrow" to LocalDate.now().plusDays(1).toString()).forEach { (label, value) ->
                    FilterChip(selected = date == value, onClick = { if (!saving) date = value }, label = { Text(label, fontSize = 11.sp) },
                        modifier = Modifier.testTag("quick-date-${label.lowercase().replace(' ', '-')}"),
                        colors = FilterChipDefaults.filterChipColors(containerColor = FocusBlack, labelColor = FocusGrey,
                            selectedContainerColor = FocusWhite, selectedLabelColor = FocusBlack))
                }
            }
        }
        if (error) Text("Couldn't save. Your words are still here—tap Add to retry.", color = FocusWhite, fontSize = 11.sp)
    }
}

@Composable private fun AttentionTask(task: Task, primary: Boolean, modifier: Modifier, onEdit: () -> Unit, onCheck: () -> Unit, onMovePlan: () -> Unit) {
    Column(modifier.fillMaxWidth().clip(FocusShape).background(FocusPanel).animateContentSize().padding(16.dp)) {
        val foreground = if (task.done) FocusGrey else FocusWhite
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (primary) "NOW" else if (task.done) "DONE" else if (task.focus) "FOCUS" else "NEXT", color = foreground,
                fontSize = 10.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onMovePlan, modifier = Modifier.testTag("move-plan-${task.id}"),
                colors = ButtonDefaults.textButtonColors(contentColor = foreground)) {
                Text(if (task.list == TaskList.WEEK) "Do today" else "To week", fontSize = 11.sp)
            }
            IconButton(onClick = onEdit, modifier = Modifier.semantics { contentDescription = "Edit ${task.title}" }) {
                Mark(if (task.focus) "star" else "dots", modifier = Modifier.size(21.dp), color = foreground)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).semantics {
                contentDescription = if (task.done) "Reopen ${task.title}" else "Complete ${task.title}"
                stateDescription = if (task.done) "Completed" else "Not completed"
            }.toggleable(value = task.done, role = Role.Checkbox, onValueChange = { onCheck() }), contentAlignment = Alignment.Center) {
                Box(Modifier.size(24.dp).border(2.dp, foreground, CircleShape), contentAlignment = Alignment.Center) {
                    if (task.done) Mark("check", modifier = Modifier.size(16.dp), color = foreground)
                }
            }
            Text(task.title, Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Edit task", onClick = onEdit).padding(vertical = 8.dp),
                color = foreground, fontSize = if (primary) 28.sp else 18.sp, lineHeight = if (primary) 33.sp else 25.sp,
                fontWeight = if (primary) FontWeight.Bold else FontWeight.Medium, maxLines = if (primary) 4 else 3,
                overflow = TextOverflow.Ellipsis, textDecoration = if (task.done) TextDecoration.LineThrough else null)
        }
        if (task.due.isNotEmpty() || task.note.isNotEmpty()) {
            Text(if (task.due.isNotEmpty()) {
                val today = LocalDate.now().toString()
                when { task.due < today && !task.done -> "OVERDUE · ${attentionDateLabel(task.due)}"; task.due == today -> "DUE TODAY"; else -> "DUE ${attentionDateLabel(task.due)}" }
            } else "PRIVATE NOTE", modifier = Modifier.padding(start = 48.dp, top = 6.dp),
                color = if (!primary && !task.done && task.due.isNotEmpty() && task.due < LocalDate.now().toString()) FocusError else foreground,
                fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun attentionDateLabel(value: String): String = runCatching {
    val date = LocalDate.parse(value)
    val pattern = if (date.year == LocalDate.now().year) "d MMM" else "d MMM yyyy"
    date.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault())).uppercase(Locale.getDefault())
}.getOrDefault(value)

@Composable
internal fun UnlockFocusScreen(data: AppData, onComplete: (String) -> Unit, onBoldWallpaper: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val controller = remember(context) { CheckInController.get(context) }
    val options by controller.options.collectAsStateWithLifecycle()
    val status by controller.status.collectAsStateWithLifecycle()
    var granted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var notifications by remember { mutableStateOf(Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) }
    var localError by remember { mutableStateOf<String?>(null) }
    var preview by rememberSaveable { mutableStateOf(false) }
    val notificationRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        notifications = allowed
        controller.start()
    }
    DisposableEffect(lifecycle, controller) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) {
            granted = Settings.canDrawOverlays(context)
            if (granted) localError = null
            notifications = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            controller.refreshPermission()
        } }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LazyColumn(Modifier.fillMaxSize().background(FocusBlack).testTag("focus-settings"), contentPadding = PaddingValues(24.dp, 12.dp, 24.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        item {
            Text("STOP. SEE YOUR PRIORITIES.", color = FocusAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            Spacer(Modifier.height(12.dp))
            Text("BEFORE\nYOU SCROLL.", color = FocusWhite, fontSize = 38.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(12.dp))
            Text("Your Today list in the bottom 40% of your screen. Scroll your priorities, check one off, or continue to your phone. Weekly tasks stay in This week.", color = FocusGrey, fontSize = 14.sp, lineHeight = 21.sp)
        }
        item {
            Column(Modifier.fillMaxWidth().clip(FocusShape).background(FocusPanel).padding(18.dp)) {
                Text(when { status.running && options.snoozedUntil > System.currentTimeMillis() -> "SNOOZED"; status.running -> "CHECK-IN IS ACTIVE"; options.enabled -> "CHECK-IN NEEDS RESTART"; else -> "CHECK-IN IS OFF" },
                    color = if (status.running) FocusAccent else FocusWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(10.dp))
                Text("Optional. Acknowledge the list in one tap. No countdown, no sound, and no replacement for your lock screen.", color = FocusGrey, fontSize = 12.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { preview = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("preview-check-in"),
                    border = BorderStroke(1.dp, FocusAccent), colors = ButtonDefaults.outlinedButtonColors(contentColor = FocusAccent)) { Text("Preview the check-in") }
                Text("Preview uses your pending tasks; checking one off completes it. If your list is empty or done, examples are shown.",
                    modifier = Modifier.padding(top = 8.dp), color = FocusGrey, fontSize = 11.sp, lineHeight = 17.sp)
            }
        }
        item {
            Text("HOW OFTEN?", color = FocusWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Every unlock", 15 to "15 min", 30 to "30 min").forEach { (minutes, label) ->
                    FilterChip(options.intervalMinutes == minutes, onClick = { controller.setIntervalMinutes(minutes) }, label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(containerColor = FocusPanel, labelColor = FocusGrey,
                            selectedContainerColor = FocusAccent, selectedLabelColor = FocusBlack))
                }
            }
            Text("A cooldown skips repeat check-ins within that time. Nothing appears when all tasks are done.", color = FocusGrey, fontSize = 12.sp, lineHeight = 18.sp)
        }
        item {
            Text("SET UP ONCE", color = FocusWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(12.dp))
            Text(if (granted) "✓ Display over other apps is allowed" else "1. Allow display over other apps", color = if (granted) FocusAccent else FocusWhite, fontSize = 15.sp)
            Spacer(Modifier.height(6.dp))
            Text("This lets Still show your task card after unlock. It never asks for your PIN, password, or accessibility access.", color = FocusGrey, fontSize = 12.sp, lineHeight = 18.sp)
            if (!granted) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = {
                    localError = null
                    try { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))) }
                    catch (_: android.content.ActivityNotFoundException) { localError = "Open Android Settings → Apps → Special app access → Display over other apps → Still." }
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("grant-overlay"), border = BorderStroke(1.dp, FocusGrey),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FocusWhite)) { Text("Open Android permission settings") }
            }
            Spacer(Modifier.height(18.dp))
            Button(onClick = {
                if (status.running) controller.stop()
                else if (Build.VERSION.SDK_INT >= 33 && !notifications) notificationRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
                else controller.start()
            }, enabled = status.running || granted, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("toggle-check-in"),
                colors = ButtonDefaults.buttonColors(containerColor = FocusAccent, contentColor = FocusBlack,
                    disabledContainerColor = FocusPanel, disabledContentColor = FocusGrey)) {
                Text(if (status.running) "Turn off check-ins" else "Enable unlock check-ins", fontWeight = FontWeight.Bold)
            }
            if (!notifications) Text("Allow notifications to keep a visible Stop control in your notification shade. If denied, you can still stop check-ins here.",
                Modifier.padding(top = 10.dp), color = FocusGrey, fontSize = 11.sp, lineHeight = 17.sp)
            if (status.running) {
                TextButton(onClick = { if (options.snoozedUntil > System.currentTimeMillis()) controller.resume() else controller.snooze() },
                    modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.textButtonColors(contentColor = FocusWhite)) {
                    Text(if (options.snoozedUntil > System.currentTimeMillis()) "Resume check-ins now" else "Snooze for 15 minutes")
                }
            }
            (localError ?: status.lastError)?.let { Text(it, color = FocusError, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp)) }
        }
        item {
            Text("WALLPAPER THAT SPEAKS UP", color = FocusAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("High contrast. One dominant task. Two supporting priorities. Your previous editorial design stays available.", color = FocusGrey, fontSize = 13.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onBoldWallpaper, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("use-focus-wallpaper"),
                border = BorderStroke(1.dp, FocusGrey), colors = ButtonDefaults.outlinedButtonColors(contentColor = FocusWhite)) { Text("Use bold Focus layout in Studio") }
        }
        item {
            Text("Check-ins run only after you enable them. They stay hidden while locked, during detected call audio, and while Still is open. Android can restart an enabled listener after ordinary process cleanup. After a restart, force-stop, or update, open Still to reconnect your saved choice. Turn off keeps them off. On Android 9–11, a call starting after the card appears may need you to dismiss it. Your phone's background restrictions can affect delivery.",
                color = FocusGrey, fontSize = 11.sp, lineHeight = 18.sp)
        }
    }
    if (preview) {
        val sample = remember { sampleTasks() }
        var demoDone by remember { mutableStateOf(emptySet<String>()) }
        val isSample = remember { tasksForList(data, TaskList.DAY).none { !it.done } }
        val previewData = if (isSample) data.copy(tasks = sample.map { it.copy(done = it.id in demoDone) }) else data
        val configuration = LocalConfiguration.current
        val density = LocalDensity.current
        val availableHeight = if (Build.VERSION.SDK_INT >= 30) {
            val metrics = context.getSystemService(android.view.WindowManager::class.java).currentWindowMetrics
            val bars = metrics.windowInsets.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.systemBars())
            metrics.bounds.height() - bars.top - bars.bottom
        } else with(density) { configuration.screenHeightDp.dp.roundToPx() }
        val panelHeight = with(density) { CheckInPanelGeometry.height(availableHeight).toDp() }
        Dialog(onDismissRequest = { preview = false }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)) {
            val dialogView = LocalView.current
            SideEffect {
                val window = (dialogView.parent as? DialogWindowProvider)?.window
                if (window != null) {
                    window.setGravity(android.view.Gravity.BOTTOM)
                    window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = false
                        isAppearanceLightNavigationBars = false
                    }
                }
            }
            DisposableEffect(dialogView) {
                val window = (dialogView.parent as? DialogWindowProvider)?.window
                val manager = context.getSystemService(android.view.WindowManager::class.java)
                var active = true
                fun updateBackdrop(enabled: Boolean) {
                    if (!active || window == null) return
                    val params = window.attributes
                    CheckInBackdrop.apply(params, context.resources.displayMetrics.density, enabled)
                    window.attributes = params
                }
                updateBackdrop(Build.VERSION.SDK_INT >= 31 && runCatching { manager.isCrossWindowBlurEnabled }.getOrDefault(false))
                val listener = if (Build.VERSION.SDK_INT >= 31 && window != null) {
                    Consumer<Boolean> { enabled -> updateBackdrop(enabled) }.also {
                        runCatching { manager.addCrossWindowBlurEnabledListener(context.mainExecutor, it) }
                    }
                } else null
                onDispose {
                    active = false
                    if (Build.VERSION.SDK_INT >= 31 && listener != null) {
                        runCatching { manager.removeCrossWindowBlurEnabledListener(listener) }
                    }
                }
            }
            AndroidView(factory = { viewContext -> CheckInCardView(viewContext,
                onComplete = { id -> if (isSample) demoDone = demoDone + id else onComplete(id) },
                onContinue = { preview = false }, onSnooze = { preview = false }, onDisable = { preview = false }) },
                update = { it.update(previewData) }, modifier = Modifier.fillMaxWidth().height(panelHeight).testTag("check-in-preview"))
        }
    }
}
