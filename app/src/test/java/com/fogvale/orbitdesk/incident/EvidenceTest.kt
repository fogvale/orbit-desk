package com.fogvale.orbitdesk.incident

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class EvidenceTest {
    private val assets = File("src/main/assets/incidents")
    private fun load(name: String) = Incident.parse(assets.resolve("$name.json").readText())

    @Test fun evidenceLimitsForEveryFile() {
        val files = assets.listFiles()!!.filter { it.extension == "json" }
        assertTrue(files.size >= 2)
        for (file in files) {
            val incident = load(file.nameWithoutExtension)
            assertTrue(incident.runbookSection.isNotBlank())
            assertTrue(incident.events.size in 15..40)
            assertTrue(incident.events.all { it.section.isNotBlank() && it.tags.isNotEmpty() })
            val quotes = incident.events.mapNotNull { it.quote }
            assertTrue(quotes.size <= 2)
            assertTrue(quotes.sumOf { it.split(Regex("\\s+")).size } <= 25)
        }
    }

    @Test fun checklistKeysSurviveTitleEditsAndIsolateIncidents() {
        val first = load("cloudflare")
        val second = load("aws-us-east-1-2025-10")
        val saved = mapOf(Checklist.key(first) to Checklist.encode(setOf(0, 3)),
            Checklist.key(second) to Checklist.encode(setOf(1)))
        fun restore(incident: Incident) = Checklist.decode(saved[Checklist.key(incident)], incident.runbook.size)
        assertEquals(setOf(0, 3), restore(first.copy(title = "Updated title")))
        assertEquals(setOf(1), restore(second))
    }

    @Test fun topEvidenceAtThreePointsPerReplay() {
        fun verify(name: String, vararg points: Pair<String, List<String>>) {
            val replay = Replay(load(name))
            for ((time, ids) in points) {
                val state = replay.scrub(replay.incident.events.indexOfFirst { it.utc.toString().contains("T$time:") })
                assertEquals("$name $time", ids, state.hypotheses().first().evidence)
            }
        }
        verify("cloudflare", "11:20" to listOf("E2", "E3"), "13:05" to listOf("E3", "E10"),
            "14:24" to listOf("E1", "E14"))
        verify("aws-us-east-1-2025-10", "06:48" to listOf("A1", "A2"), "08:15" to listOf("A1", "A4"),
            "12:28" to listOf("A6", "A9", "A10"))
    }

    @Test fun cloudflareDashboardDependencyFiresForWorkersKv() {
        val replay = Replay(load("cloudflare"))
        val at1132 = replay.scrub(replay.incident.events.indexOfFirst { it.id == "E7" })
            .copy(selected = "Dashboard")
        val hypotheses = at1132.hypotheses()
        assertTrue(
            "Expected Workers KV -> Dashboard dependency hypothesis",
            hypotheses.any { it.evidence == listOf("E7", "E5") && "Workers KV" in it.text && "Dashboard" in it.text },
        )
    }

    @Test fun awsMitigationNeverCitesPreRelapseRecoveryForEc2() {
        val replay = Replay(load("aws-us-east-1-2025-10"))
        val at1736 = replay.scrub(replay.incident.events.indexOfFirst { it.id == "A16" })
            .copy(selected = "EC2")
        assertFalse(
            "Stale pre-relapse EC2 mitigation A6/A9/A10 should not appear after relapse A13",
            at1736.hypotheses().any { it.evidence == listOf("A6", "A9", "A10") },
        )
        val at2050 = replay.scrub(replay.incident.events.indexOfFirst { it.id == "A18" })
            .copy(selected = "EC2")
        assertTrue(
            "Fresh post-relapse EC2 mitigation A13/A17/A18 should appear at 20:50",
            at2050.hypotheses().any { it.evidence == listOf("A13", "A17", "A18") },
        )
    }

    @Test fun filteredEvidenceMarksCrossServiceIds() {
        val cf = Replay(load("cloudflare"))
        val kvAt1132 = cf.scrub(cf.incident.events.indexOfFirst { it.id == "E7" })
            .copy(selected = "Workers KV")
        val logIds = kvAt1132.logs.map { it.id }.toSet()
        val hypotheses = kvAt1132.hypotheses()
        assertTrue(hypotheses.isNotEmpty())
        for (h in hypotheses) {
            val labels = kvAt1132.evidenceLabels(h)
            assertEquals(h.evidence.size, labels.size)
            h.evidence.zip(labels).forEach { (id, label) ->
                if (id in logIds) {
                    assertEquals(id, label)
                } else {
                    val event = kvAt1132.visible.single { it.id == id }
                    assertEquals("$id (${event.service})", label)
                }
            }
        }
        val dep = hypotheses.single { it.evidence == listOf("E4", "E7") }
        assertEquals(listOf("E4 (Core proxy)", "E7"), kvAt1132.evidenceLabels(dep))

        val unfiltered = kvAt1132.copy(selected = null)
        assertEquals(listOf("E4", "E7"), unfiltered.evidenceLabels(dep))
    }
}
