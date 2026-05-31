package com.hppandey.cqrs.eventstore;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
interface StoredEventRepository extends JpaRepository<StoredEvent, Long> {
    List<StoredEvent> findByAggregateIdOrderByVersionAsc(String aggregateId);
    long countByAggregateId(String aggregateId);
}

@Service
@RequiredArgsConstructor
public class EventStore {

    private final StoredEventRepository repo;
    private final KafkaTemplate<String, String> kafka;

    /**
     * Appends events to the store with optimistic concurrency control.
     * expectedVersion must equal the current max version for the aggregate,
     * otherwise a ConcurrencyException is thrown.
     */
    @Transactional
    public void append(String aggregateId, String aggregateType, List<DomainEvent> events, long expectedVersion) {
        long currentVersion = repo.countByAggregateId(aggregateId);
        if (currentVersion != expectedVersion) {
            throw new ConcurrencyException(
                "Aggregate " + aggregateId + " at version " + currentVersion + ", expected " + expectedVersion);
        }
        long version = currentVersion;
        for (DomainEvent event : events) {
            StoredEvent se = new StoredEvent();
            se.setAggregateId(aggregateId);
            se.setAggregateType(aggregateType);
            se.setEventType(event.getClass().getSimpleName());
            se.setVersion(++version);
            se.setPayload(event.toJson());
            try {
                repo.save(se);
            } catch (DataIntegrityViolationException e) {
                throw new ConcurrencyException("Concurrent write detected for aggregate " + aggregateId);
            }
            kafka.send("domain.events", aggregateId, se.getPayload());
        }
    }

    public List<StoredEvent> load(String aggregateId) {
        return repo.findByAggregateIdOrderByVersionAsc(aggregateId);
    }
}
