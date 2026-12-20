package com.fogvale.orbitdesk.desk

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.fogvale.orbitdesk.incident.DeskAction
import com.fogvale.orbitdesk.incident.DeskBody
import com.fogvale.orbitdesk.incident.IncidentDesk
import com.fogvale.orbitdesk.incident.Room
import com.fogvale.orbitdesk.incident.deskHeadingStyle
import com.fogvale.orbitdesk.incident.focusOutline
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import kotlinx.coroutines.delay

const val DESK_ID = "Desk"
const val NOTES_ID = "Notes"
const val TIMER_ID = "Timer"

/** State shared by all windows: they live in one process, so a plain holder is enough. */
object DeskState {
    lateinit var room: Room
        private set
    private const val NOTE_KEY = "note"
    private const val TIMER_KEY = "timer"
    private var prefs: SharedPreferences? = null

    var note by mutableStateOf("")
        private set
    var timer by mutableStateOf(FocusTimer())
        private set

    /** Loads the saved note and timer; call once from Application.onCreate before any window opens. */
    fun restore(context: Context) {
        room = Room(context)
        val stored = context.getSharedPreferences("desk", Context.MODE_PRIVATE)
        prefs = stored
        note = stored.getString(NOTE_KEY, "") ?: ""
        val savedTimer = stored.getString(TIMER_KEY, null)
        val restored = FocusTimer.decode(savedTimer, System.currentTimeMillis())
        timer = restored
        if (savedTimer != null && savedTimer != restored.encode()) {
            stored.edit().putString(TIMER_KEY, restored.encode()).apply()
        }
    }

    /** Updates the note and saves it, so it survives closing the window and restarting the app. */
    fun updateNote(text: String) {
        note = text
        prefs?.edit()?.putString(NOTE_KEY, text)?.apply()
    }

    /** Updates the timer and saves it; a running timer keeps its end time, so it counts on across restarts. */
    fun updateTimer(next: FocusTimer) {
        timer = next
        prefs?.edit()?.putString(TIMER_KEY, next.encode())?.apply()
    }

    /** Resets an expired or out-of-range countdown back to idle and persists the clean state. */
    fun syncTimer(nowMillis: Long) {
        val reconciled = timer.reconcile(nowMillis)
        if (reconciled != timer) updateTimer(reconciled)
    }
}

/** Wall-clock time that refreshes while the timer runs, so each open window redraws on its own. */
@Composable
private fun rememberClock(timer: FocusTimer): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timer) {
        now = System.currentTimeMillis()
        while (timer.running(now)) {
            delay(250)
            now = System.currentTimeMillis()
        }
        DeskState.syncTimer(now)
    }
    return now
}

/** The launch window: hosts the incident war room and a compact Tools drawer. */
@Composable
fun DeskPage() {
    val navigator = LocalSpatialNavigator.current
    val timer = DeskState.timer
    val now = rememberClock(timer)
    var toolsOpen by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().focusOutline().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IncidentDesk(DeskState.room)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DeskAction(if (toolsOpen) "Hide tools" else "Tools") { toolsOpen = !toolsOpen }
            if (!timer.isIdle) {
                Text("Timer: ${timer.label(now)}", style = deskHeadingStyle())
            }
        }
        if (toolsOpen) {
            ToolRow("Notes", "A scratchpad below the desk", NOTES_ID, navigator::openWindowContainer, navigator::closeWindowContainer)
            ToolRow("Focus timer", "25-minute countdown", TIMER_ID, navigator::openWindowContainer, navigator::closeWindowContainer)
        }
    }
}

@Composable
private fun ToolRow(
    title: String,
    hint: String,
    id: String,
    open: (String, String?, android.os.Bundle?) -> Unit,
    close: (String, String?) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = deskHeadingStyle())
            DeskBody(hint)
        }
        DeskAction("Open") { open(id, null, null) }
        DeskAction("Close") { close(id, null) }
    }
}

@Composable
fun NotesPage() {
    Column(Modifier.fillMaxSize().focusOutline().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Notes", style = PicoTheme.typography.titleMedium)
        TextField(
            value = DeskState.note,
            onValueChange = DeskState::updateNote,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Type a note") },
        )
        Text("${DeskState.note.length} characters", color = PicoTheme.colorScheme.labelSecondary)
    }
}

@Composable
fun TimerPage() {
    val timer = DeskState.timer
    val now = rememberClock(timer)
    Column(Modifier.fillMaxSize().focusOutline().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Focus timer", style = PicoTheme.typography.titleMedium)
        Text(timer.label(now), style = PicoTheme.typography.titleLarge)
        if (timer.finished(now)) Text("Done. Take a break.")
        // Keep both controls on the inner right edge for forward controller ray reach.
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (timer.running(now)) {
                Button(onClick = { DeskState.updateTimer(timer.pause(System.currentTimeMillis())) }) { Text("Pause") }
            } else {
                Button(
                    onClick = { DeskState.updateTimer(timer.start(System.currentTimeMillis())) },
                    enabled = !timer.finished(now),
                ) { Text("Start") }
            }
            Button(onClick = { DeskState.updateTimer(timer.reset()) }) { Text("Reset") }
        }
    }
}
