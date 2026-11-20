# Threading Model & Asynchronous Patterns

This guide describes the concurrency model of the Lightstreamer Java In-Process Adapter SDK v9+ and how to correctly use `CompletionStage` and `CompletableFuture` in your Adapter implementations.

## Synchronous vs. Asynchronous Methods

Although many Adapter methods return a `CompletionStage`, most of them are used **synchronously** by the Server. This means the Server invokes the method, then waits for the `CompletionStage` to complete before proceeding. The thread that initiated the call is held in a thread pool while waiting.

Only methods whose name ends with the **`Async` suffix** are truly handled asynchronously. For these methods, the Server does not block a thread waiting for completion — the calling thread is released immediately after invocation. These methods are expected to keep the calling thread engaged only for a short time (just long enough to set up the asynchronous operation and return the `CompletionStage`).

Even for `Async` methods, a thread pool is still associated with the call, but its role is different: it hosts **backpressure configuration** rather than blocking threads. For example, the pool may define a maximum number of concurrent invocations not yet completed, beyond which incoming requests are enqueued.

### Summary

| Category | Server Behavior | Thread Pool Role | Examples |
|----------|----------------|-----------------|----------|
| **Synchronous** (no `Async` suffix) | Waits for `CompletionStage` completion | Hosts the blocked thread while waiting | `newSubscription()`, `getItemManager()`, `subscribe()`, `unsubscribe()` |
| **Asynchronous** (`Async` suffix) | Returns immediately after invocation | Backpressure control (e.g., max pending invocations) | `loginAsync()`, `userMessageAsync()` |

## Thread Pools

Lightstreamer Server uses several thread pools for Adapter method invocations. For synchronous methods, the pool hosts the thread while it waits for completion. For `Async` methods, the pool manages backpressure (such as limiting the number of pending invocations).

| Thread Pool | Used For |
|-------------|----------|
| **AUTHENTICATION** | `MetadataAdapter.loginAsync()` |
| **SET** | Session-level callbacks (`SessionRequestHandler` methods) |
| **DATA** | Item-level callbacks (`ItemManager` methods, `DataAdapter.getItemManager()`) |
| **MSG** | `SessionRequestHandler.userMessageAsync()` |
| **MPN REQUESTS** | MPN-related methods (`newMpnActivation`, `newMpnReactivation`, `notifyMpnDeviceAccess`) |
| **SERVER** | Fallback pool; used when a more specific pool is not configured |

The pools are hierarchical: if a specific pool (e.g., DATA) is not configured, the next pool up (SET, then SERVER) is used. This is indicated in the Javadoc as "DATA (or SET (or SERVER))".

## Blocking vs. Non-Blocking Methods

Methods fall into several categories based on their expected behavior:

### Initialization Methods (may block startup)

These methods are called during Server startup or Adapter plugging (e.g., via JMX). They may take time if needed, but will delay startup or plugging operations until they return. This is acceptable:

| Method | Context |
|--------|---------|
| `DataAdapter.init()` | Server startup or Adapter plugging |
| `DataAdapter.start()` | Server startup or Adapter plugging |
| `MetadataAdapter.init()` | Server startup or Adapter plugging |
| `MetadataAdapter.start()` | Server startup or Adapter plugging |

### Non-Blocking Methods (must return quickly)

These methods should not perform I/O, wait on locks, or do heavy computation:

| Method | Reason |
|--------|--------|
| `MetadataAdapter.onDataAdapterAvailable()` | Delays Adapter plugging operations |
| `MetadataAdapter.onDataAdapterUnavailable()` | Delays Adapter plugging operations |
| `SessionRequestHandler.onStart()` | Should be fast |
| `SessionRequestHandler.onAbort()` | Should be fast |
| `SessionRequestHandler.onClose()` | Should be fast |
| `SubscriptionHandler.onStart()` | Should be fast |
| `SubscriptionHandler.onAbort()` | Should be fast |
| `SubscriptionHandler.onClose()` | Should be fast |
| `DataAdapter.shutdown()` | Invoked asynchronously, but should be fast |
| `MetadataAdapter.shutdown()` | Invoked asynchronously, but should be fast |

### Property-Getter Methods (must return immediately)

These methods return pre-determined values and must not perform any computation or I/O:

- `ItemManager.getSupportedMode()`
- `ItemManager.isSnapshotAvailable()`
- `ItemManager.getDistinctSnapshotLength()`
- `ItemManager.getPrefilterFrequency()`
- `SessionRequestHandler.getAllowedMaxBandwidth()`
- `SessionRequestHandler.getSessionTimeToLive()`
- `SubscriptionHandler.getDataAdapter()`
- `SubscriptionHandler.getFields()`
- `SubscriptionHandler.getItems()`
- `SubscribedItemConfiguration.getAllowedMaxItemFrequency()`
- `SubscribedItemConfiguration.getAllowedBufferSize()`
- `SubscribedItemConfiguration.getSelector()`
- `SubscribedItemConfiguration.getCustomizer()`

These values should be determined during object construction and simply returned.

### Methods Returning CompletionStage

These methods return `CompletionStage` and may complete asynchronously. However, as described above, the Server's handling differs based on whether the method has the `Async` suffix:

**Truly asynchronous** (`Async` suffix) — the Server does not block a thread while waiting; the calling thread is released immediately. The method should return quickly, delegating work to background tasks:

- `MetadataAdapter.loginAsync()` — may contact an external authentication server
- `SessionRequestHandler.userMessageAsync()` — may process a user command

**Synchronous with CompletionStage** (no `Async` suffix) — the Server blocks a thread pool thread until the `CompletionStage` completes. These methods may take time, but a thread is held for the duration:

- `SessionRequestHandler.newSubscription()` — may check authorization with an external service
- `DataAdapter.getItemManager()` — may set up connections to data sources
- `ItemManager.subscribe()` — may initiate data feed connections
- `ItemManager.unsubscribe()` — may tear down data feed connections

## CompletionStage / CompletableFuture Patterns

### Immediate Completion

For simple cases where the result is available synchronously:

```java
@Override
public CompletionStage<ItemManager> getItemManager(String itemName) {
    ItemManager manager = createManager(itemName);
    return CompletableFuture.completedFuture(manager);
}
```

### Immediate Failure

For synchronous validation failures, you can either throw directly or complete exceptionally:

```java
// Option 1: Throw directly (supported for documentation convenience)
@Override
public CompletionStage<SessionRequestHandler> loginAsync(LoginInfo loginInfo)
        throws AccessException {
    throw new AccessException("Invalid credentials");
}

// Option 2: Complete exceptionally
@Override
public CompletionStage<SessionRequestHandler> loginAsync(LoginInfo loginInfo) {
    CompletableFuture<SessionRequestHandler> future = new CompletableFuture<>();
    future.completeExceptionally(new AccessException("Invalid credentials"));
    return future;
}
```

### Deferred Completion

For truly asynchronous operations:

```java
@Override
public CompletionStage<SessionRequestHandler> loginAsync(LoginInfo loginInfo) {
    CompletableFuture<SessionRequestHandler> result = new CompletableFuture<>();

    // Validate asynchronously against an external service
    authService.validateAsync(loginInfo.getUser(), loginInfo.getPassword())
        .thenAccept(valid -> {
            if (valid) {
                result.complete(new MySessionHandler(loginInfo.getUser()));
            } else {
                result.completeExceptionally(new AccessException("Invalid credentials"));
            }
        })
        .exceptionally(ex -> {
            result.completeExceptionally(new AvailabilityException("Auth service unavailable"));
            return null;
        });

    return result;
}
```

### Chaining with External Async APIs

```java
@Override
public CompletionStage<Void> subscribe(ItemListener itemListener) {
    this.listener = itemListener;

    return dataFeed.connectAsync(itemName)
        .thenAccept(connection -> {
            // Send snapshot from the connection's cached state
            connection.getCurrentState().ifPresent(state ->
                itemListener.snapshot(state, null)
            );
            itemListener.endOfSnapshot();

            // Start receiving updates
            connection.onUpdate(update -> itemListener.update(update));
        });
}
```

### CompletableFuture Continuation Thread

When using `CompletableFuture` returned by Server-side methods (e.g., `SessionListener.forceSessionTerminationAsync()`, `EnforcingListener.forceSubscriptionAsync()`), continuations attached without explicitly providing an `Executor` will run in the corresponding Server thread pool. These continuations should execute fast.

```java
sessionListener.forceSessionTerminationAsync()
    .ifPresent(future -> future.thenAccept(v -> {
        // This runs in the SERVER thread pool — keep it fast
        log.info("Session terminated successfully");
    }));
```

## Call-Ordering Guarantees

The Server provides the following guarantees:

### ItemManager Subscribe/Unsubscribe

- `subscribe()` and `unsubscribe()` are strictly interleaved — no redundant calls.
- If `subscribe()` fails with a SubscriptionException, no corresponding `unsubscribe()` is issued.
- A new `ItemManager` for the same Item is only requested after `dispose()` on the previous one (but see `StateListener.restarted()`).

### SubscriptionHandler Lifecycle

- `onStart()` and `onClose()` are paired: if `onStart()` is called, `onClose()` will follow.
- `onAbort()` is only called if `onStart()` was never called.
- Exactly one of `onAbort()` or the `onStart()`/`onClose()` pair will occur.

### SessionRequestHandler Lifecycle

- Same as `SubscriptionHandler`: `onAbort()` is exclusive with the `onStart()`/`onClose()` pair.

### Trailing Invocations

After `shutdown()` is called on an Adapter, trailing invocations from concurrently in-flight client requests may still arrive. Adapters with stateful methods (e.g., `subscribe`, `newSubscription`) should check for shutdown to handle these correctly.

## Thread Safety Considerations

### Shared State

If multiple `ItemManager` or `SessionRequestHandler` instances share state (e.g., a connection pool, a user registry), that shared state must be thread-safe. Different instances may receive callbacks concurrently from different thread pool threads.

### ItemListener Thread Safety

`ItemListener` methods (`snapshot()`, `update()`, `endOfSnapshot()`, etc.) are thread-safe from the Server's perspective — the Server handles synchronization internally. However, the Adapter must ensure that Event objects (`Map` instances) passed to the listener are not modified after the call, as the Server may hold references to them.

### Selector and Customizer Thread Safety

Selectors (`Predicate<ItemEvent>`) and Customizers (`Consumer<CustomizableItemEvent>`) are invoked in the Server's inner loop and may be called concurrently for different updates. They must be thread-safe and stateless (or use proper synchronization for any shared state).

## Common Pitfalls

1. **Blocking in property-getter methods** — these are expected to return pre-computed values immediately. Database queries or network calls here will cause timeouts.

2. **Modifying Event Maps after passing them to `ItemListener`** — the Server may hold references. Create new Map instances for each event, or only reuse maps with identical content.

3. **Ignoring `shutdown()` in stateful methods** — after `shutdown()`, the Adapter should not process new requests with side effects. Trailing calls may still arrive.

4. **Heavy computation in Selectors/Customizers** — these run in the Server's inner loop for every update. Keep them lightweight.

5. **Forgetting about `restarted()` semantics** — after `StateListener.restarted()`, all existing `ItemManager`/`SessionRequestHandler` objects are implicitly dismissed. The Server will request new ones.

## Further Reading

- [Architecture Overview](architecture-overview.md) — the overall SDK structure
- [Data Adapter Guide](data-adapter-guide.md) — data provisioning details
- [Metadata Adapter Guide](metadata-adapter-guide.md) — authentication and authorization
- [API Reference](https://lightstreamer.com/api/ls-adapter-inprocess/9.0.0.alpha.1/) — full Javadoc
