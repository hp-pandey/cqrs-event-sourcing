# cqrs-event-sourcing

A full **CQRS + Event Sourcing** reference implementation using a banking domain (accounts, deposits, withdrawals). Commands mutate an **immutable event store**, projections rebuild **read models** from Kafka domain events. The two sides are entirely decoupled.

## Architecture

```
                   COMMAND SIDE                        QUERY SIDE
                  ┌─────────────┐                   ┌──────────────┐
POST /commands    │  Command    │                   │    Query     │ GET /queries
─────────────────►│  Handler   │                   │  Controller  │◄──────────────
                  └──────┬──────┘                   └──────┬───────┘
                         │                                  │
                         │ append(events, expectedVersion)  │ SELECT
                         ▼                                  ▼
                  ┌─────────────┐    Kafka           ┌──────────────┐
                  │  Event Store│───domain.events───►│ AccountView  │
                  │ (PostgreSQL)│                    │  (read model)│
                  └─────────────┘                    └──────────────┘
                  append-only                    rebuilt by AccountProjection
```

**Key design decisions:**

| Decision | Why |
|----------|-----|
| **Append-only event store** | Complete audit trail; no data is ever overwritten or deleted |
| **Optimistic concurrency** | Unique constraint on `(aggregate_id, version)` prevents concurrent command races without pessimistic locks |
| **Kafka-driven projections** | Read models can be rebuilt from scratch by replaying the topic — zero downtime schema changes |
| **Separate command / query endpoints** | Enforces the CQRS boundary at the API level — callers can't mix concerns |
| **Sealed interface for events** | Exhaustive pattern matching ensures every event type is handled |

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Java 21 |
| Framework | Spring Boot 3.2 |
| Event bus | Kafka |
| Database | PostgreSQL 16 (JPA / Hibernate) |
| Container | Docker / Docker Compose |

## Running locally

```bash
docker compose up
```

### Open an account

```bash
curl -X POST http://localhost:8080/commands/accounts \
  -H "Content-Type: application/json" \
  -d '{"owner":"Alice","initialDeposit":"1000"}'
# {"accountId":"a1b2-..."}
```

### Deposit

```bash
curl -X POST http://localhost:8080/commands/accounts/{id}/deposit \
  -H "Content-Type: application/json" \
  -d '{"amount":"250"}'
```

### Query current balance (read model)

```bash
curl http://localhost:8080/queries/accounts/{id}
```

### Query full event history

```bash
curl http://localhost:8080/queries/accounts/{id}/history
```

## Running tests

```bash
mvn test
```

## Project structure

```
src/main/java/com/hppandey/cqrs/
├── account/
│   ├── api/              # Command and Query REST controllers (strictly separated)
│   ├── command/          # AccountCommandHandler
│   ├── domain/           # Account aggregate + AccountEvent sealed interface
│   └── projection/       # AccountView read model + Kafka projection listener
└── eventstore/           # EventStore, StoredEvent, DomainEvent, ConcurrencyException
```
