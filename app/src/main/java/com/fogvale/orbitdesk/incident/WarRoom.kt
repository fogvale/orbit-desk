package com.fogvale.orbitdesk.incident

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Panel { Logs, Runbook, Triage }

data class RoomState(val replay: Replay, val done: Set<Int>)

class Room(context: Context) {
    // Retain the original preferences file so existing Cloudflare progress survives upgrades.
    private val prefs = context.getSharedPreferences("cloudflare-2025", Context.MODE_PRIVATE)
    val incidents = listOf("cloudflare", "aws-us-east-1-2025-10").map { name ->
        context.assets.open("incidents/$name.json").bufferedReader().use { Incident.parse(it.readText()) }
    }

    private fun loadDone(incident: Incident): Set<Int> {
        val legacy = if (incident == incidents.first()) prefs.getString("done", null) else null
        return Checklist.decode(prefs.getString(Checklist.key(incident), legacy), incident.runbook.size)
    }

    private fun initialReplay(incident: Incident): Replay =
        if (incident == incidents.first()) Replay(incident, speed = Speed.Minute).next().play()
        else Replay(incident, speed = Speed.Minute)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observers = 0
    private var tickerJob: Job? = null
    private var pulseJob: Job? = null

    private var anchor = initialReplay(incidents.first())
    private var since: Long? = null
    var state by mutableStateOf(RoomState(anchor, loadDone(anchor.incident)))
        private set
    val replay: Replay get() = state.replay
    val done: Set<Int> get() = state.done

    var pulseAlpha by mutableFloatStateOf(.14f)
        private set

    var openPanels by mutableStateOf(emptySet<Panel>())
        private set

    fun panelOpened(panel: Panel) {
        openPanels = openPanels + panel
    }

    fun panelClosed(panel: Panel) {
        openPanels = openPanels - panel
    }

    fun attachObserver() {
        observers++
        syncJobs()
    }

    fun detachObserver() {
        observers = (observers - 1).coerceAtLeast(0)
        syncJobs()
    }

    private fun syncJobs() {
        if (observers > 0 && state.replay.playing) {
            if (tickerJob?.isActive != true) {
                tickerJob = scope.launch {
                    while (state.replay.playing) {
                        tick()
                        delay(250)
                    }
                }
            }
        } else {
            tickerJob?.cancel()
            tickerJob = null
        }
        val hasAffected = state.replay.impacts.values.any { it == Impact.Affected }
        if (observers > 0 && hasAffected) {
            if (pulseJob?.isActive != true) {
                pulseJob = scope.launch {
                    while (true) {
                        val phase = SystemClock.elapsedRealtime() % 1800 / 900f
                        pulseAlpha = .12f + .2f * kotlin.math.abs(phase - 1f)
                        delay(50)
                    }
                }
            }
        } else {
            pulseJob?.cancel()
            pulseJob = null
            pulseAlpha = .14f
        }
    }

    fun select(incident: Incident) {
        if (incident == state.replay.incident) return
        val next = initialReplay(incident)
        anchor = next
        since = SystemClock.elapsedRealtime()
        state = RoomState(next, loadDone(incident))
        syncJobs()
    }

    // All windows share one monotonic origin and one ticker coroutine.
    fun tick() {
        val now = SystemClock.elapsedRealtime()
        if (since == null) since = now
        val next = anchor.advance(now - requireNotNull(since))
        if (anchor.playing && !next.playing) {
            anchor = next
            since = now
        }
        state = state.copy(replay = next)
        syncJobs()
    }

    fun change(action: (Replay) -> Replay) {
        tick()
        anchor = action(state.replay)
        since = SystemClock.elapsedRealtime()
        state = state.copy(replay = anchor)
        syncJobs()
    }

    fun toggle(index: Int) {
        val incident = state.replay.incident
        if (index !in incident.runbook.indices) return
        val nextDone = if (index in state.done) state.done - index else state.done + index
        state = state.copy(done = nextDone)
        prefs.edit().putString(Checklist.key(incident), Checklist.encode(nextDone)).apply()
    }
}

private val time = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneOffset.UTC)

@Composable
fun Modifier.focusOutline(): Modifier =
    if (LocalWindowInfo.current.isWindowFocused) {
        border(4.dp, Color(0xFF00699D), RoundedCornerShape(28.dp))
    } else this

@Composable
private fun Room.observe(): Replay {
    DisposableEffect(this) {
        attachObserver()
        onDispose { detachObserver() }
    }
    return replay
}

@Composable
private fun Body(label: String, color: Color = PicoTheme.colorScheme.labelSecondary) {
    Text(label, style = PicoTheme.typography.bodyMedium, color = color)
}

@Composable
private fun Action(label: String, click: () -> Unit) {
    Button(onClick = click, size = ButtonDefaults.Small) {
        Text(label, style = PicoTheme.typography.bodyMedium)
    }
}

private val deskButtonPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)

@Composable
fun deskHeadingStyle(): TextStyle =
    PicoTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp)

@Composable
private fun deskTileTitleStyle(): TextStyle =
    PicoTheme.typography.titleMedium.copy(fontSize = 21.sp, lineHeight = 26.sp)

@Composable
fun DeskBody(label: String, color: Color = PicoTheme.colorScheme.labelSecondary) {
    Text(label, style = PicoTheme.typography.bodyLarge.copy(fontSize = 21.sp, lineHeight = 26.sp), color = color)
}

@Composable
fun DeskAction(label: String, click: () -> Unit) {
    Button(onClick = click, size = ButtonDefaults.Regular, contentPadding = deskButtonPadding) {
        Text(label, style = PicoTheme.typography.labelLarge.copy(fontSize = 21.sp, lineHeight = 24.sp))
    }
}

@Composable
fun IncidentDesk(room: Room) {
    val state = room.observe()
    val nav = LocalSpatialNavigator.current
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                room.incidents.forEach { incident ->
                    val prefix = if (incident == state.incident) "✓ " else ""
                    DeskAction(prefix + incident.title) { room.select(incident) }
                }
            }
            DeskBody(state.incident.sourceLabel())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (room.openPanels.size < Panel.entries.size) {
                DeskAction("Open war room") {
                    Panel.entries.forEach { panel ->
                        if (panel !in room.openPanels) nav.openWindowContainer(panel.name, null, null)
                    }
                }
            }
            if (room.openPanels.isNotEmpty()) {
                DeskAction("Close war room") {
                    room.openPanels.toList().forEach { panel ->
                        nav.closeWindowContainer(panel.name, null)
                    }
                }
            }
        }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        DeskBody("Replay")
        Text("${time.format(state.clock)} UTC", style = deskHeadingStyle())
        DeskAction("Previous") { room.change { it.previous() } }
        DeskAction(if (state.playing) "Pause" else "Play") {
            room.change { if (it.playing) it.pause() else it.play() }
        }
        DeskAction("Next") { room.change { it.next() } }
        DeskAction("×${state.speed.factor}") {
            room.change { it.copy(speed = Speed.entries[(it.speed.ordinal + 1) % Speed.entries.size]) }
        }
        DeskAction("All services") { room.change { it.copy(selected = null) } }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        state.impacts.forEach { (name, impact) ->
            key(name) {
                ServiceTile(name, impact, state.selected == name, room.pulseAlpha, Modifier.weight(1f)) {
                    room.change { it.copy(selected = if (name == it.selected) null else name) }
                }
            }
        }
    }
    val last = state.logs.firstOrNull()
    DeskBody(last?.let { "${it.stamp()}   ${it.service}   ·   ${it.text}" }
        ?: "No events yet for ${state.selected}")
}

@Composable
private fun ServiceTile(
    name: String,
    impact: Impact,
    selected: Boolean,
    pulseAlpha: Float,
    modifier: Modifier,
    click: () -> Unit,
) {
    val tint = when (impact) {
        Impact.Unknown -> Color(0xFF364659)
        Impact.Affected -> Color(0xFF821D12)
        Impact.Improving -> Color(0xFF714400)
        Impact.Restored -> Color(0xFF005339)
    }
    val alpha = if (impact == Impact.Affected) pulseAlpha else .14f
    val shape = RoundedCornerShape(20.dp)
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val outline = when {
        selected -> Color(0xFF004D90)
        hovered -> Color(0xFF00786E)
        else -> tint.copy(alpha = .4f)
    }
    Column(
        modifier.clip(shape).background(Color.White).background(tint.copy(alpha = alpha))
            .border(if (selected || hovered) 3.dp else 1.dp, outline, shape)
            .hoverable(interactions)
            .spatialHoverEffect().clickable(onClick = click).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(name, color = Color.Black, style = deskTileTitleStyle())
        DeskBody(impact.name, tint)
    }
}

private fun Event.stamp() = (if (timeApprox) "≈" else "") + time.format(utc)

@Composable
fun IncidentPanel(panel: Panel, room: Room) {
    DisposableEffect(panel) {
        room.panelOpened(panel)
        onDispose { room.panelClosed(panel) }
    }
    val state = room.observe()
    val focus = state.selected ?: "All services"
    val impact = state.selected?.let { " · ${state.impacts[it]}" }.orEmpty()
    val nav = LocalSpatialNavigator.current
    val close = { nav.closeWindowContainer(panel.name, null) }
    Column(Modifier.fillMaxSize().focusOutline().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Keep side-panel controls within the forward controller ray's reach.
            if (panel == Panel.Runbook) Action("Close", close)
            Text(if (panel == Panel.Triage) "Triage · Rule-based" else panel.name,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp), style = PicoTheme.typography.titleLarge)
            if (panel != Panel.Runbook) Action("Close", close)
        }
        Body("${time.format(state.clock)} UTC   /   $focus$impact")
        key(state.incident.source, state.selected) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                when (panel) {
                    Panel.Logs -> {
                        if (state.logs.isEmpty()) Body("No events yet for $focus")
                        state.logs.forEach { event ->
                            Column {
                                Body("${event.id}   ${event.stamp()}   ·   ${event.severity}   ·   ${event.service}")
                                Text(event.text, style = PicoTheme.typography.bodyMedium)
                                Body(event.section)
                                event.quote?.let { Body("“$it”") }
                            }
                        }
                    }
                    Panel.Runbook -> {
                        Body(state.logs.firstOrNull()?.let { "Latest · ${it.id}  ${it.text}" }
                            ?: "No events yet for $focus")
                        Body("Incident follow-up   ·   ${room.done.size} of ${state.incident.runbook.size} complete")
                        state.incident.runbook.forEachIndexed { index, item ->
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                val done = index in room.done
                                Action(if (done) "Undo" else "Done") { room.toggle(index) }
                                Text(if (done) "✓  $item" else item,
                                    modifier = Modifier.weight(1f), style = PicoTheme.typography.bodyMedium)
                            }
                        }
                    }
                    Panel.Triage -> {
                        val ranked = state.hypotheses()
                        if (ranked.isEmpty()) Body("No matching evidence yet. Advance the clock or select All services.")
                        ranked.forEachIndexed { index, h ->
                            Column {
                                Text("${index + 1}. ${h.text}", style = PicoTheme.typography.bodyMedium)
                                Body("Evidence in Logs   ·   ${state.evidenceLabels(h).joinToString()}")
                            }
                        }
                    }
                }
            }
        }
        when (panel) {
            Panel.Logs -> Body("Reconstructed from the public postmortem: ${state.incident.source}")
            Panel.Runbook -> Body("${state.incident.runbookSection} (paraphrased)\n${state.incident.source}")
            Panel.Triage -> Body("Select All services on Desk to see cross-service evidence in Logs.")
        }
    }
}
