package com.hppandey.cqrs.eventstore;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Immutable event record. Once written, never updated — the event store is append-only.
 * The version field enables optimistic concurrency: two concurrent commands on the same
 * aggregate will fail with a unique constraint violation on (aggregate_id, version).
 */
@Entity
@Table(name = "events",
       uniqueConstraints = @UniqueConstraint(columnNames = {"aggregate_id", "version"}))
@Data
@NoArgsConstructor
public class StoredEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String aggregateId;

    @Column(nullable = false)
    private String aggregateType;  // e.g. "Account"

    @Column(nullable = false)
    private String eventType;      // e.g. "MoneyDeposited"

    @Column(nullable = false)
    private long version;          // monotonically increasing per aggregate

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;        // JSON

    @Column(nullable = false, updatable = false)
    private Instant occurredAt = Instant.now();
}
