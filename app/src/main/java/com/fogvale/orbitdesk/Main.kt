package com.fogvale.orbitdesk

import androidx.compose.ui.unit.dp
import com.fogvale.orbitdesk.desk.DESK_ID
import com.fogvale.orbitdesk.desk.DeskPage
import com.fogvale.orbitdesk.desk.DeskState
import com.fogvale.orbitdesk.incident.IncidentPanel
import com.fogvale.orbitdesk.incident.Panel
import com.fogvale.orbitdesk.desk.NOTES_ID
import com.fogvale.orbitdesk.desk.NotesPage
import com.fogvale.orbitdesk.desk.TIMER_ID
import com.fogvale.orbitdesk.desk.TimerPage
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.Form
import com.pico.spatial.ui.foundation.dsl.Placement
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.WindowContainer
import com.pico.spatial.ui.foundation.dsl.WindowContainerSize

fun mainApp(scope: SpatialAppScope) =
    with(scope) {
        // The launch window; its id "Desk" is set in AndroidManifest.xml.
        DefaultWindowContainer {
            PicoTheme { DeskPage() }
        }
        Panel.entries.forEach { panel ->
            WindowContainer(
                id = panel.name,
                form = Form.Planar,
                defaultSize = if (panel == Panel.Triage) WindowContainerSize(width = 960.dp, height = 240.dp)
                    else WindowContainerSize(width = 334.dp, height = 620.dp),
                placement = {
                    val desk = containers.firstOrNull { it.id == DESK_ID }
                    when {
                        desk == null -> Placement.none()
                        panel == Panel.Logs -> Placement.left(desk, offset = 24.dp)
                        panel == Panel.Runbook -> Placement.right(desk, offset = 24.dp)
                        else -> Placement.top(desk, offset = 24.dp)
                    }
                },
            ) {
                PicoTheme { IncidentPanel(panel, DeskState.room) }
            }
        }
        WindowContainer(
            id = NOTES_ID,
            form = Form.Planar,
            defaultSize = WindowContainerSize(width = 334.dp, height = 520.dp),
            placement = {
                val desk = containers.firstOrNull { it.id == DESK_ID }
                val timer = containers.firstOrNull { it.id == TIMER_ID }
                when {
                    timer != null -> Placement.right(timer, offset = 24.dp)
                    desk != null -> Placement.bottom(desk, offset = 24.dp)
                    else -> Placement.none()
                }
            },
        ) {
            PicoTheme { NotesPage() }
        }
        WindowContainer(
            id = TIMER_ID,
            form = Form.Planar,
            defaultSize = WindowContainerSize(width = 334.dp, height = 360.dp),
            placement = {
                val desk = containers.firstOrNull { it.id == DESK_ID }
                val notes = containers.firstOrNull { it.id == NOTES_ID }
                when {
                    notes != null -> Placement.left(notes, offset = 24.dp)
                    desk != null -> Placement.bottom(desk, offset = 24.dp)
                    else -> Placement.none()
                }
            },
        ) {
            PicoTheme { TimerPage() }
        }
    }
