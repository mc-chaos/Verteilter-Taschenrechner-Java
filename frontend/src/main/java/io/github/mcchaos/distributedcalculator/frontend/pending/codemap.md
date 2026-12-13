# frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/pending/

## Responsibility
In-memory store of in-flight calculations keyed by correlation ID, with timeout handling and a grace period for resolved entries.

## Design
- `PendingResults`: Spring `@Component`.
- States as constants: `pending`, `done`, `error`, `timeout`; exposed through the immutable `Snapshot` record.
- Private `Entry` with synchronized state transitions (`resolve`, `expire`, `snapshot`), guarded by the entry monitor.
- Backed by a `ConcurrentHashMap` and a daemon single-thread `ScheduledExecutorService`.
- `arm(correlationId, onTimeout)` rejects duplicate IDs (`IllegalStateException`) instead of replacing an entry, preventing orphaned timeout tasks.
- Configurable durations via `calculator.reply-timeout` (default 4s) and `calculator.cleanup-grace` (default 60s); a periodic sweep removes resolved entries after the grace period.

## Flow
- `arm` → entry inserted, timeout task scheduled → on timeout `expire()` sets `timeout` and runs the callback.
- `complete(id, result, errorCode)` → `done` or `error`, timeout cancelled.
- `get(id)` → `Snapshot` or `null`; `remove(id)` → immediate drop (e.g. when the SOAP send failed).
- `@PreDestroy` shuts the scheduler down.

## Integration
- Used by `CalculationController` (arming/removal/polling) and `ReplyConsumer` (arming and completing entries).
- Pure in-memory: no persistence; state is lost on restart.
