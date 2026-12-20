package com.fogvale.orbitdesk.incident

import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class TriageRulesTest {
    private fun event(second: Long, vararg tags: Tag, service: String = "Search", upstream: String? = null) =
        Event("row-$second-$service", Instant.ofEpochSecond(second), service, Severity.Info,
            "Synthetic", false, null, false, "Test", tags.toSet(), dependsOn = upstream)

    private fun rank(vararg rows: Event) = TriageRules.rank(rows.sortedBy { it.utc })
    private fun only(vararg rows: Event) = assertEquals(rows.map { it.id }, rank(*rows).single().evidence)
    private fun none(vararg rows: Event) = assertTrue(rank(*rows).isEmpty())

    @Test fun changePrecedesErrors() {
        val change = event(2, Tag.Change)
        only(change, event(3, Tag.Error, service = "Cart"))
        none(change, event(1, Tag.Error))
        none(change, event(2, Tag.Error, service = "Cart"))
        none(change, event(3, Tag.Detection))
    }

    @Test fun dependencyMustAlreadyHaveErrors() {
        val failure = event(2, Tag.Error, service = "Cache")
        val downstream = event(3, Tag.Error, Tag.Dependency, upstream = "Cache")
        only(failure, downstream)
        only(failure, downstream.copy(utc = failure.utc))
        none(failure, downstream.copy(dependsOn = "Storage"))
        none(failure, downstream.copy(utc = Instant.EPOCH))
        none(failure, event(3, Tag.Error))
    }

    @Test fun mitigationBetweenFailureAndRecoveryOnOneService() {
        val failure = event(1, Tag.Error)
        val fix = event(2, Tag.Mitigation)
        val recovery = event(3, Tag.Recovery)
        only(failure, fix, recovery)
        only(failure, event(2, Tag.Mitigation, Tag.Recovery))
        none(failure, recovery)
        none(failure, fix)
        none(failure, fix.copy(service = "Cache"), recovery)
        none(failure, event(4, Tag.Mitigation), recovery)
        none(fix, recovery)
    }

    @Test fun successfulRollbackRequiresPriorChangeOnSameService() {
        val change = event(2, Tag.Change)
        val result = event(3, Tag.Rollback, Tag.Recovery)
        only(change, result)
        none(change, event(3, Tag.Rollback))
        none(change, event(3, Tag.Recovery))
        none(change, result.copy(service = "Cache"))
        none(event(4, Tag.Change), result)
    }
}
