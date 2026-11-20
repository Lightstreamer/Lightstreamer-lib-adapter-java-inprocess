# Data Adapter Development Guide

This guide covers the implementation of Data Adapters, which are responsible for feeding real-time data into Lightstreamer Server.

## Overview

A Data Adapter supplies data in a publish/subscribe model. The Server requests data by subscribing to Items, and the Data Adapter sends Update Events asynchronously through listeners. The main interfaces involved are:

- **`DataAdapter`** — the entry point, managing initialization and Item dispatch
- **`ItemManager`** — handles all requests for a specific Item (one instance per Item)
- **`ItemListener`** — the callback interface through which the Adapter sends data to the Server

## DataAdapter Lifecycle

The Server creates a single instance of each configured Data Adapter on startup and interacts with it through a well-defined sequence:

1. `init(params, configDir)` — configuration parameters from `adapters.xml`
2. `setStateListener(stateListener)` — provides a listener for health state notifications
3. `setEnforcingListener(enforcingListener)` — provides a listener for subscription enforcement
4. `start()` — signals that listeners can be used and requests will begin
5. `getItemManager(itemName)` — called repeatedly for each Item requested by clients
6. `shutdown()` — called on dynamic detach (not on system shutdown)

The following diagram shows the full lifecycle including Item subscription:

[![Data Adapter lifecycle](images/data-adapter-lifecycle.png)](images/data-adapter-lifecycle.png)

## Implementing DataAdapter

```java
public class MyDataAdapter implements DataAdapter {

    @Override
    public void init(Map<String, String> params, File configDir) throws InitException {
        // Non-blocking. Read configuration, set up connections.
        // Throwing InitException prevents Server startup.
    }

    @Override
    public CompletionStage<ItemManager> getItemManager(String itemName) {
        // Return an ItemManager for known Items, or null for unrecognized ones.
        // Should be non-blocking and asynchronous.
    }

    @Override
    public void shutdown() {
        // Release resources. Called on dynamic detach, not system shutdown.
    }
}
```

### Optional Methods

- **`setStateListener(StateListener)`** — override to capture the `StateListener` for health state reporting. The default implementation ignores it.
- **`setEnforcingListener(EnforcingListener)`** — override to capture the `EnforcingListener` for subscription enforcement. The default implementation ignores it.
- **`start()`** — override to perform actions once listeners are available (e.g., report `disabled()` state). The default implementation does nothing.

## ItemManager: Per-Item Handling

An `ItemManager` handles all the requests related to a specific Item. The Server ensures:

- Only one `ItemManager` exists for a given Item at any time (a new one is requested only after `dispose()` on the previous one).
- `subscribe()` and `unsubscribe()` calls are interleaved without redundant calls.
- If `subscribe()` fails with a SubscriptionException, no corresponding `unsubscribe()` is issued.

### Key Methods

| Method | When Called | Purpose |
|--------|-----------|---------|
| `getSupportedMode()` | Before subscription | Declares the publishing Mode for this Item |
| `isSnapshotAvailable()` | Before subscription | Whether snapshot Events will be sent |
| `getDistinctSnapshotLength()` | Before subscription (DISTINCT mode only) | Maximum snapshot buffer size |
| `getPrefilterFrequency()` | Before subscription (MERGE/DISTINCT only) | Minimum update frequency for prefiltering |
| `subscribe(ItemListener)` | On first client subscription to the Item | Begin sending data |
| `unsubscribe()` | When no more clients need the Item | Stop sending data |
| `dispose()` | After unsubscribe, when the ItemManager is no longer needed | Release resources |

## Publishing Modes

Each Item supports `RAW` mode plus optionally one additional mode:

### RAW
- No server-side filtering.
- All Events are forwarded as-is.
- Snapshots are not supported — if sent (for the sake of the additional mode), they are ignored.

### MERGE
- The Server maintains the current state of the Item by merging each update into the state.
- Updates can omit unchanged fields (missing fields are interpreted as unchanged).
- The Snapshot consists of at most one Event representing the current state - unless no Event is sent, `endOfSnapshot()` is redundant.

### DISTINCT
- Each Event is independent and significant (e.g., a trade, a log entry).
- The Server maintains a buffer of recent Events for the Snapshot.
- `getDistinctSnapshotLength()` determines the maximum buffer size.

### COMMAND
- The Item represents a collection of rows identified by keys.
- Each Event must include a `key` field and a `command` field (`ADD`, `UPDATE`, or `DELETE`).
- The Snapshot consists of one `ADD` Event per active key.

Use the constants defined in `ItemListener`:

```java
ItemListener.KEY_FIELD       // "key"
ItemListener.COMMAND_FIELD   // "command"
ItemListener.ADD_COMMAND     // "ADD"
ItemListener.UPDATE_COMMAND  // "UPDATE"
ItemListener.DELETE_COMMAND  // "DELETE"
```

## Sending Data via ItemListener

When `subscribe()` is called, the Server provides an `ItemListener` to receive Events. The expected Event sequence depends on whether snapshots are available:

```
if isSnapshotAvailable == true:
    SNAP* [EOS] UPD*
else:
    UPD*
```

Where:
- `SNAP` = `itemListener.snapshot(event, eventTime)`
- `EOS` = `itemListener.endOfSnapshot()`
- `UPD` = `itemListener.update(event)`

### Snapshot Events

```java
@Override
public CompletionStage<Void> subscribe(ItemListener itemListener) {
    // Send snapshot
    itemListener.snapshot(
        Map.of("bid", "5.78", "ask", "5.79"),
        Instant.now()  // optional event time
    );
    itemListener.endOfSnapshot();

    // Start feeding real-time updates...
    this.listener = itemListener;
    return CompletableFuture.completedFuture(null);
}
```

### Real-Time Updates

```java
// Send an update (only changed fields for MERGE mode)
listener.update(Map.of("bid", "5.80"));
```

### Clearing Snapshot

```java
// Clear the entire Item state (MERGE: all fields null, DISTINCT: cleanup the buffer of recent Events, COMMAND: delete all keys)
listener.clearSnapshot();
```

### End of Snapshot

Calling `endOfSnapshot()` is optional but recommended for DISTINCT and COMMAND mode. Without it, the Server may delay forwarding the Snapshot to clients until the first real-time update arrives.

### Multiple Subscriptions to the Same Item

When multiple clients subscribe to the same Item, the Server issues only one `subscribe()` call to the Data Adapter. The Server handles fan-out to all subscribed clients and constructs snapshots from the maintained state for late-joining clients.

[![Double subscription](images/double-subscription.png)](images/double-subscription.png)

## Field Diff Support

For bandwidth optimization, the Server can compute differences between consecutive field values and send only the diff to clients. You can control the preferred diff algorithms per field:

```java
@Override
public CompletionStage<Void> subscribe(ItemListener itemListener) {
    // Declare diff algorithms before sending any events
    itemListener.declareFieldDiffOrder(Map.of(
        "jsonData", new DiffAlgorithm[] { DiffAlgorithm.JSONPATCH }
    ));

    // Then send events...
}
```

The declaration is static and must be done before any updates for the declared fields. Once a field is used in an update, its diff order can no longer be changed.

## Stale and Resume Notifications

If the data feed becomes temporarily unavailable, you can notify the Server:

```java
// Data feed lost
listener.notifyStale();

// Data feed restored, 3 updates were lost
listener.notifyResume(3);

// Data feed restored, unknown number of updates lost
listener.notifyResume(null);
```

These notifications are independent from the `StateListener` disabled/resumed mechanism and can be used while the Adapter is in any state. Note that stale/resume notifications are ignored during snapshot delivery.

## Subscription Enforcement via EnforcingListener

The `EnforcingListener` allows the Data Adapter to force or unforce subscriptions to Items regardless of client activity:

```java
@Override
public void setEnforcingListener(EnforcingListener enforcingListener) {
    this.enforcingListener = enforcingListener;
}

@Override
public void start() {
    // Force subscription to an Item at startup
    enforcingListener.forceSubscriptionAsync("alwaysActiveItem");
}
```

Use cases include:
- Items that must be subscribed from startup (e.g., connection to a data feed must be established early).
- Preventing unsubscription of critical Items during transient periods of no client interest.

## Health State Management via StateListener

The `StateListener` lets the Adapter report its health to the Server:

| Method | Effect |
|--------|--------|
| `disabled()` | Server stops sending requests to the Adapter; existing listeners remain active |
| `resumed()` | Server resumes normal request flow |
| `restarted()` | Server resumes requests but considers all existing `ItemManager` instances as dismissed; new ones will be requested |

```java
@Override
public void setStateListener(StateListener stateListener) {
    this.stateListener = stateListener;
}

// When the back-end connection is lost:
stateListener.disabled();

// When it's restored:
stateListener.resumed();

// When the back-end restarted from scratch:
stateListener.restarted();
```

After `restarted()`, all existing `ItemListener` instances become inactive. The Server will call `getItemManager()` again for Items that still need to be subscribed.

## Further Reading

- [Architecture Overview](architecture-overview.md) — the overall SDK structure
- [Metadata Adapter Guide](metadata-adapter-guide.md) — the authorization counterpart
- [Threading and Async](threading-and-async.md) — concurrency model
- [API Reference](https://lightstreamer.com/api/ls-adapter-inprocess/9.0.0.alpha.1/) — full Javadoc
