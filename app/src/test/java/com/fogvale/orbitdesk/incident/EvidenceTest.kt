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
}
