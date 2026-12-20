package com.fogvale.orbitdesk.incident

import java.io.File
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class IncidentTest {
    private val raw = File("src/main/assets/incidents/cloudflare.json").readText()
    private val data = Incident.parse(raw)
    private val replay = Replay(data)
    private val end = replay.scrub(data.events.lastIndex)
    private fun at(time: String) = Instant.parse("2025-11-18T${time}Z")
    private fun rejects(json: String) = assertTrue(runCatching { Incident.parse(json) }.isFailure)

    @Test fun parsesAsset() {
        assertEquals(19, data.events.size)
        assertEquals(5, data.services.size)
        assertEquals(4, data.runbook.size)
        assertEquals("2026-12-19", data.retrieved.toString())
        assertEquals("https://blog.cloudflare.com/18-november-2025-outage/", data.source)
    }
    @Test fun flagsApproximateTimes() =
        assertEquals(listOf("E3", "E18"), data.events.filter { it.timeApprox }.map { it.id })
    @Test fun malformedJson() = rejects("{")
    @Test fun emptyAsset() = rejects("{}")
    @Test fun duplicateIds() = rejects(raw.replace("\"E2\"", "\"E1\""))
    @Test fun invalidTime() = rejects(raw.replace("11:05", "25:05"))
    @Test fun unordered() = rejects(raw.replace("11:05", "12:05"))
    @Test fun unknownService() = rejects(raw.replaceFirst("Dashboard", "Other"))
    @Test fun missingAttribution() = rejects(raw.replace("true", "false"))
    @Test fun initialTime() = assertEquals(at("11:05:00"), replay.clock)
    @Test fun paused() = assertEquals(replay, replay.play().pause().advance(2000))
    @Test fun normalSpeed() = assertEquals(at("11:05:02"), replay.play().advance(2000).clock)
    @Test fun tenSpeed() =
        assertEquals(at("11:05:20"), replay.play().copy(speed = Speed.Fast).advance(2000).clock)
    @Test fun minuteSpeed() =
        assertEquals(at("11:07:00"), replay.play().copy(speed = Speed.Minute).advance(2000).clock)
    @Test fun stopsAtEnd() = assertEquals(end, replay.play().advance(99999999))
    @Test fun restartAtEnd() = assertEquals(replay.play(), end.play())
    @Test fun scrubPauses() = assertFalse(replay.play().scrub(4).playing)
    @Test fun scrubLast() = assertEquals(at("17:06:00"), end.clock)
    @Test fun previousAtStart() = assertEquals(replay, replay.previous())
    @Test fun nextAtEnd() = assertEquals(end, end.next())
    @Test fun simultaneous() = assertEquals(3, replay.next().visible.size)
    @Test fun skipsTies() = assertEquals(at("11:28:00"), replay.next().next().clock)
    @Test fun previousSkipsTies() = assertEquals(replay, replay.next().previous())
    @Test fun previousBetweenEvents() = assertEquals(replay, replay.play().advance(1000).previous())
    @Test fun filteredLogs() = assertEquals(listOf("E9", "E8", "E7"),
        end.copy(selected = "Workers KV").logs.map { it.id })
    @Test fun hidesFuture() = assertTrue(replay.copy(selected = "Workers KV").logs.isEmpty())
    @Test fun newestFirst() = assertEquals("E19", end.logs.first().id)
    @Test fun unknownInitially() = assertTrue(replay.impacts.values.all { it == Impact.Unknown })
    @Test fun errorPersistsThroughInfo() =
        assertEquals(Impact.Affected, replay.scrub(5).impacts["Core proxy"])
    @Test fun partialRecovery() = assertEquals(Impact.Improving, replay.scrub(8).impacts["Access"])
    @Test fun relapse() {
        assertEquals(Impact.Restored, replay.scrub(15).impacts["Dashboard"])
        assertEquals(Impact.Affected, replay.scrub(16).impacts["Dashboard"])
    }
    @Test fun globalRecovery() = assertTrue(end.impacts.values.all { it == Impact.Restored })

    @Test fun rollbackRanksFirst() = assertEquals(listOf("E1", "E14"), end.hypotheses().first().evidence)
    @Test fun serviceScopesTriage() {
        val ranked = end.copy(selected = "Access").hypotheses()
        assertTrue(ranked.isNotEmpty())
        assertTrue(ranked.all { h -> end.logs.any { it.service == "Access" && it.id in h.evidence } })
    }
    @Test fun missingSection() = rejects(raw.replace("The outage · Access", " "))
    @Test fun invalidTag() = rejects(raw.replace("config-change", "unknown"))
    @Test fun excessiveQuote() = rejects(raw.replace("Database access control change deployed.", "word ".repeat(26)))
    @Test fun sourceOnlyReceivesVisibleEvents() {
        replay.hypotheses { assertEquals(listOf(data.events.first()), it); emptyList() }
    }
    @Test fun emptyChecklist() = assertTrue(Checklist.decode(null, 4).isEmpty())
    @Test fun ignoresStaleItems() = assertEquals(setOf(1), Checklist.decode("1,1,-1,4,bad", 4))
    @Test fun roundTrip() = assertEquals(setOf(3, 0), Checklist.decode(Checklist.encode(setOf(3, 0)), 4))
    @Test fun shortSourceLabels() {
        assertEquals("Source: Cloudflare postmortem", data.sourceLabel())
        val aws = Incident.parse(File("src/main/assets/incidents/aws-us-east-1-2025-10.json").readText())
        assertEquals("Source: AWS postmortem", aws.sourceLabel())
        assertEquals("Source: status.example.com postmortem",
            data.copy(source = "https://www.status.example.com/2026").sourceLabel())
    }
}
