# Architecture Overview

This document describes the architecture and key concepts of the Lightstreamer Java In-Process Adapter SDK v9+.

## Adapter Sets

Every Lightstreamer deployment is built around **Adapter Sets**. An Adapter Set groups together:

- **One Metadata Adapter** — handles authentication, session management, and subscription authorization.
- **One or more Data Adapters** — supply the real-time data to be pushed to clients.

Multiple Adapter Sets can be plugged into a single Lightstreamer Server instance (also referred to as Lightstreamer Broker from a high-level architectural viewpoint). Each Adapter Set is defined in an `adapters.xml` configuration file placed in a dedicated subfolder under the Server's `/adapters` directory.

[![architecture](images/architecture.png)](images/architecture.png)

## Object-Based Design (v9+)

Since version 9, the Java interface follows an **object-based** approach rather than the previous callback-based approach. Instead of a few monolithic interfaces receiving all callbacks, the SDK defines a hierarchy of objects, each responsible for a specific scope:

- A **session** is handled by a dedicated object.
- A **subscription** within a session is handled by another dedicated object.
- An **item** being subscribed to is handled by yet another dedicated object.

This design provides natural scoping of state and clear lifecycle boundaries.

## Package Structure

The SDK is organized into four packages:

| Package | Purpose |
|---------|---------|
| `com.lightstreamer.adapter.common` | Shared types: `Mode`, `StateListener`, exceptions |
| `com.lightstreamer.adapter.data` | Data Adapter interfaces: `DataAdapter`, `ItemManager`, `ItemListener` |
| `com.lightstreamer.adapter.metadata` | Metadata Adapter interfaces: `MetadataAdapter`, `SessionRequestHandler`, `SubscriptionHandler`, etc. |
| `com.lightstreamer.adapter.metadata.mpn` | Mobile/Web Push Notification support classes |

## Core Interface Relationships

### Data Adapter Side

```
DataAdapter
  │
  ├── init(params, configDir)          // initialization
  ├── setStateListener(stateListener)  // health state notifications
  ├── setEnforcingListener(listener)   // subscription enforcement
  ├── start()                          // ready to receive requests
  │
  ├── getItemManager(itemName)  ──────►  ItemManager (one per Item)
  │                                        │
  │                                        ├── getSupportedMode()
  │                                        ├── isSnapshotAvailable()
  │                                        ├── subscribe(itemListener)  ──►  ItemListener
  │                                        │                                   │
  │                                        │                                   ├── snapshot(event, time)
  │                                        │                                   ├── endOfSnapshot()
  │                                        │                                   ├── update(event)
  │                                        │                                   ├── clearSnapshot()
  │                                        │                                   ├── notifyStale()
  │                                        │                                   └── notifyResume(lostCount)
  │                                        │
  │                                        ├── unsubscribe()
  │                                        └── dispose()
  │
  └── shutdown()
```

The Server calls `getItemManager()` to obtain an `ItemManager` for each Item requested by clients. The `ItemManager` receives `subscribe`/`unsubscribe` calls and sends data back through the `ItemListener` provided at subscription time.

See the [Data Adapter lifecycle diagram](images/data-adapter-lifecycle.png) for the full interaction sequence.

### Metadata Adapter Side

```
MetadataAdapter
  │
  ├── init(params, configDir)            // initialization
  ├── setStateListener(stateListener)    // health state notifications
  ├── start()                            // ready to receive requests
  ├── onDataAdapterAvailable(dataId, ref)
  │
  ├── loginAsync(loginInfo)  ──► SessionRequestHandler (per Session)
  │                                │
  │                                ├── getAllowedMaxBandwidth()
  │                                ├── getSessionTimeToLive()
  │                                ├── onStart(sessionListener) ──► SessionListener
  │                                │
  │                                ├── newSubscription(info) ──► SubscriptionHandler
  │                                │                               │
  │                                │                               ├── getDataAdapter()
  │                                │                               ├── getFields()
  │                                │                               ├── getItems() ──► SubscribedItemConfiguration[]
  │                                │                               ├── onStart(subscriptionListener)
  │                                │                               └── onClose(statistics)
  │                                │
  │                                ├── userMessageAsync(message)
  │                                ├── newMpnActivation(...)   // push notifications
  │                                │
  │                                └── onClose()
  │
  └── shutdown()
```

The Server calls `loginAsync()` for each client session request. If authentication succeeds, a `SessionRequestHandler` is returned and manages that session's lifecycle. Subscription requests within the session produce `SubscriptionHandler` objects, which in turn produce `SubscribedItemConfiguration` objects for each item.

See the [typical subscription workflow](images/typical-subscription-workflow.png) for the full interaction sequences.

### Common Interfaces

- **`Mode`** — Enum defining Item publishing modes: `RAW`, `MERGE`, `DISTINCT`, `COMMAND`. The mode determines how the Server interprets snapshots and updates for an Item.
- **`StateListener`** — Allows an Adapter to notify the Server about its health state (`disabled`, `resumed`, `restarted`, `failed`). Both Data Adapters and Metadata Adapters can use this mechanism. The Server behavior upon Adapter failure can be configured, but note that the default behavior is not the Server shutdown as with older Adapters, but the shutdown of the single Adapter involved.

## Lifecycle Overview

1. **Startup**: The Server creates a single instance of each configured Adapter (via its no-arg constructor), calls `init()` with configuration parameters, sets up listeners, and calls `start()`.
2. **Normal operation**: The Server issues requests (authentication, subscription, etc.) and the Adapter responds asynchronously via `CompletionStage` results.
3. **Shutdown**: The Server calls `shutdown()` upon dynamic detach of the Adapter. System shutdown does not trigger this method — use JVM shutdown hooks for cleanup in that case.

## Further Reading

- [Getting Started](getting-started.md) — set up your first adapter
- [Data Adapter Guide](data-adapter-guide.md) — deep dive into data provisioning
- [Metadata Adapter Guide](metadata-adapter-guide.md) — deep dive into authentication and authorization
- [Push Notifications (MPN) Guide](mpn-guide.md) — device authorization, subscription activation, notification format
- [Threading and Async](threading-and-async.md) — concurrency model and async patterns
- [Migration from v8](migration-from-v8.md) — upgrading from the previous SDK version
- [API Reference](https://lightstreamer.com/api/ls-adapter-inprocess/9.0.0.alpha.1/) — full Javadoc
