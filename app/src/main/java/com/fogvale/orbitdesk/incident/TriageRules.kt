package com.fogvale.orbitdesk.incident

// Rank successful reversals above mitigation, dependency and timing evidence.
// Within each tier keep the newest match per service. Input is chronological.
object TriageRules : HypothesisSource {
    override fun rank(visible: List<Event>): List<Hypothesis> {
        val newest = visible.asReversed()
        val errors = newest.filter { Tag.Error in it.tags }
        val recoveries = newest.filter { Tag.Recovery in it.tags }

        fun matches(events: List<Event>, rule: (Event) -> Hypothesis?) =
            events.mapNotNull { event -> rule(event)?.let { event.service to it } }
                .distinctBy { it.first }.map { it.second }

        fun suggest(text: String, vararg events: Event) =
            Hypothesis(text, events.map { it.id }.distinct())

        val rollback = matches(recoveries) { recovery ->
            if (Tag.Rollback !in recovery.tags) return@matches null
            val change = newest.firstOrNull {
                Tag.Change in it.tags && it.service == recovery.service && it.utc < recovery.utc
            } ?: return@matches null
            suggest("Rollback success points to a configuration issue in ${change.service}.", change, recovery)
        }
        val mitigation = matches(recoveries) { recovery ->
            val service = recovery.service
            val error = errors.firstOrNull { it.service == service && it.utc < recovery.utc }
                ?: return@matches null
            val action = newest.firstOrNull {
                Tag.Mitigation in it.tags && it.service == service &&
                    error.utc < it.utc && it.utc <= recovery.utc
            } ?: return@matches null
            suggest("Mitigation may explain the improvement in $service.", error, action, recovery)
        }
        val dependency = matches(errors.filter { Tag.Dependency in it.tags }) { error ->
            val upstream = errors.firstOrNull {
                it.service == error.dependsOn && it.utc <= error.utc
            } ?: return@matches null
            suggest("${upstream.service} failures may explain errors in ${error.service}.", upstream, error)
        }
        // For each change, flag only the first subsequent error.
        val timing = matches(newest.filter { Tag.Change in it.tags }) { change ->
            val error = errors.lastOrNull { it.utc > change.utc } ?: return@matches null
            suggest("Check whether the ${change.service} change contributed to ${error.service} errors.", change, error)
        }
        return rollback + mitigation + dependency + timing
    }
}
