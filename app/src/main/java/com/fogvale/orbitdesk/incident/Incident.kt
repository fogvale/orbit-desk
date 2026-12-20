package com.fogvale.orbitdesk.incident

import java.net.URI
import java.time.Instant
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

enum class Impact { Unknown, Affected, Improving, Restored }
enum class Severity { Info, Warning, Error, Recovery }

enum class Tag(val label: String) {
    Change("config-change"), Error("error-spike"), Detection("detection"), Response("response"),
    Dependency("dependency"), Mitigation("mitigation"), Rollback("rollback"), Recovery("recovery"),
}

data class Event(
    val id: String,
    val utc: Instant,
    val service: String,
    val severity: Severity,
    val text: String,
    val timeApprox: Boolean,
    val impact: Impact?,
    val allRestored: Boolean,
    val section: String,
    val tags: Set<Tag>,
    val quote: String? = null,
    val dependsOn: String? = null,
)

data class Incident(
    val title: String,
    val source: String,
    val retrieved: LocalDate,
    val services: List<String>,
    val events: List<Event>,
    val runbook: List<String>,
    val runbookSection: String,
) {
    fun sourceLabel(): String {
        val host = runCatching { URI(source).host }.getOrNull()?.lowercase()?.removePrefix("www.")
            ?: return "Source: $source"
        val provider = when {
            "cloudflare" in host -> "Cloudflare"
            host == "aws.amazon.com" || host.endsWith(".aws.amazon.com") -> "AWS"
            else -> host
        }
        return "Source: $provider postmortem"
    }

    companion object {
        private fun JSONArray.labels() = List(length()) { getString(it) }.also {
            require(it.isNotEmpty() && it.all(String::isNotBlank) && it.distinct() == it)
        }

        fun parse(json: String): Incident {
            val root = JSONObject(json)
            val services = root.getJSONArray("services").labels()
            val rows = root.getJSONArray("events")
            val events = List(rows.length()) { index ->
                val row = rows.getJSONObject(index)
                require(row.getBoolean("paraphrase"))
                Event(
                    row.getString("id"), Instant.parse(row.getString("utc")),
                    row.getString("service"), Severity.valueOf(row.getString("severity")),
                    row.getString("text"), row.getBoolean("timeApprox"),
                    if (row.has("impact")) Impact.valueOf(row.getString("impact")) else null,
                    row.optBoolean("allRestored"), row.getString("section"),
                    row.getJSONArray("tags").labels().map { label ->
                        Tag.entries.single { it.label == label }
                    }.toSet(),
                    if (row.has("quote")) row.getString("quote") else null,
                    if (row.has("dependsOn")) row.getString("dependsOn") else null,
                )
            }
            require(events.isNotEmpty() && events.zipWithNext().all { (a, b) -> a.utc <= b.utc })
            require(events.distinctBy { it.id }.size == events.size)
            require(events.all { it.id.isNotBlank() && it.service in services && it.text.isNotBlank() })
            for (event in events) {
                require(event.section.isNotBlank())
                require((Tag.Dependency in event.tags) == (event.dependsOn != null))
                require(event.dependsOn == null || event.dependsOn in services && event.dependsOn != event.service)
            }
            val quotes = events.mapNotNull { it.quote }
            require(quotes.size <= 2 && quotes.all(String::isNotBlank))
            require(quotes.sumOf { it.trim().split(Regex("\\s+")).size } <= 25)
            return Incident(
                root.getString("title"), root.getString("source"),
                LocalDate.parse(root.getString("retrieved")), services, events,
                root.getJSONArray("runbook").labels(), root.getString("runbookSection"),
            )
        }
    }
}

enum class Speed(val factor: Int) { Normal(1), Fast(10), Minute(60) }

data class Replay(
    val incident: Incident,
    val clock: Instant = incident.events.first().utc,
    val playing: Boolean = false,
    val speed: Speed = Speed.Normal,
    val selected: String? = null,
) {
    val visible = incident.events.takeWhile { it.utc <= clock }
    val logs = visible.asReversed().filter { selected == null || it.service == selected }
    val impacts = incident.services.associateWith { service ->
        val last = visible.lastOrNull { it.allRestored || (it.service == service && it.impact != null) }
        if (last?.allRestored == true) Impact.Restored else last?.impact ?: Impact.Unknown
    }

    private val end get() = incident.events.last().utc
    fun play() = copy(playing = true, clock = if (clock == end) incident.events.first().utc else clock)
    fun pause() = copy(playing = false)
    fun advance(elapsedMillis: Long): Replay {
        require(elapsedMillis >= 0)
        if (!playing) return this
        val next = clock.plusMillis(elapsedMillis * speed.factor).coerceAtMost(end)
        return copy(clock = next, playing = next < end)
    }

    // Simultaneous events become visible together.
    fun scrub(index: Int) = copy(clock = incident.events[index].utc, playing = false)
    fun previous() = scrub(incident.events.indexOfLast { it.utc < clock }.coerceAtLeast(0))
    fun next() = scrub(visible.size.coerceAtMost(incident.events.lastIndex))

    fun hypotheses(source: HypothesisSource = TriageRules) =
        source.rank(visible).filter { h ->
            selected == null || visible.any { it.service == selected && it.id in h.evidence }
        }

    fun evidenceLabels(hypothesis: Hypothesis): List<String> {
        val byId = visible.associateBy { it.id }
        return hypothesis.evidence.map { id ->
            val event = byId[id]
            if (selected != null && event != null && event.service != selected) {
                "$id (${event.service})"
            } else {
                id
            }
        }
    }
}

data class Hypothesis(val text: String, val evidence: List<String>)

fun interface HypothesisSource {
    fun rank(visible: List<Event>): List<Hypothesis>
}

object Checklist {
    fun key(incident: Incident) = "done:${incident.source}"
    fun encode(done: Set<Int>) = done.sorted().joinToString(",")
    fun decode(raw: String?, size: Int) = raw.orEmpty().split(',')
        .mapNotNull { it.toIntOrNull() }.filter { it in 0 until size }.toSet()
}
