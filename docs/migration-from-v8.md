# Migration Guide: v8 to v9+

This guide helps developers migrate existing Lightstreamer Java In-Process Adapters from SDK v8 to the redesigned v9+ interface.

## Paradigm Shift

The v9+ SDK replaces the **callback-based** approach with an **object-based** approach:

| v8 | v9+ |
|----|-----|
| A few large interfaces (`MetadataProvider`, `DataProvider`) receive all callbacks | A hierarchy of scoped objects, each handling a specific concern (session, subscription, item) |
| Callback scopes are identified by opaque strings in parameters | Each scope is represented by a dedicated object whose lifecycle is managed explicitly |
| Synchronous methods with exceptions | Asynchronous methods returning `CompletionStage` |

> **Lifecycle**: Both `MetadataAdapter` and `DataAdapter` now require a `shutdown()` method. Any threads started during initialization or callbacks must be stopped in `shutdown()`. Avoid using static objects when involved in shutdown, to allow for multiple (parallel or sequential) instantiations of the Adapter.

> **Failure behavior**: The Server behavior upon Adapter failure can be configured, but note that the default behavior is not the Server shutdown as with older Adapters, but the shutdown of the single Adapter involved.

## Package Changes

| v8 Package | v9+ Package |
|-----------|------------|
| `com.lightstreamer.interfaces.metadata` | `com.lightstreamer.adapter.metadata` |
| `com.lightstreamer.interfaces.data` | `com.lightstreamer.adapter.data` |
| *(no common package)* | `com.lightstreamer.adapter.common` |
| *(MPN in metadata package)* | `com.lightstreamer.adapter.metadata.mpn` |

## Key Interface Mappings

### Metadata Adapter

| v8 | v9+ | Notes |
|----|-----|-------|
| `MetadataProvider` | `MetadataAdapter` | Main entry point |
| `MetadataProvider.init()` | `MetadataAdapter.init()` | Similar signature |
| `MetadataProvider.notifyUser()` | `MetadataAdapter.loginAsync()` | Was `CompletableFuture<Void>`, now returns `CompletionStage<SessionRequestHandler>` |
| `MetadataProvider.notifyNewTables()` | `SessionRequestHandler.newSubscription()` | Returns `CompletionStage<SubscriptionHandler>` |
| `MetadataProvider.getItems()` | `SubscriptionHandler.getItems()` | Returns `List<SubscribedItemConfiguration>` instead of `String[]` |
| `MetadataProvider.getSchema()` | `SubscriptionHandler.getFields()` | Returns `List<String>` instead of `String[]` |
| `MetadataProvider.getAllowedMaxBandwidth()` | `SessionRequestHandler.getAllowedMaxBandwidth()` | Now scoped to a session object |
| `MetadataProvider.getAllowedMaxItemFrequency()` | `SubscribedItemConfiguration.getAllowedMaxItemFrequency()` | Now scoped per-item per-subscription |
| `MetadataProvider.getAllowedBufferSize()` | `SubscribedItemConfiguration.getAllowedBufferSize()` | Now scoped per-item per-subscription |
| `MetadataProvider.notifyUserMessage()` | `SessionRequestHandler.userMessageAsync()` | Was `CompletableFuture<String>`, Now `CompletionStage<String>` |
| `MetadataProvider.notifyNewSession()` | `SessionRequestHandler.onStart()` | Session ID available via `SessionListener.getSessionId()` |
| `MetadataProvider.notifySessionClose()` | `SessionRequestHandler.onClose()` | |
| `MetadataProvider.wantsTablesNotification()` | *(removed)* | Lifecycle notifications are always provided, no overhead |
| `MetadataProviderException` | `InitException` | Unified with `DataProviderException` in `com.lightstreamer.adapter.common` |
| `NotificationException` | `MessageException` | In `userMessageAsync`; for other contexts, use unchecked exceptions |
| `CreditsException` | *(constructor change)* | 3-arg constructor is `(String message, int code, String clientMsg)` — `String message` is **first**. 2-arg remains `(int code, String clientMsg)` |
| `ConflictingSessionException` | *(removed)* | Use `CreditsException` instead; to terminate another session, use `SessionListener.forceSessionTerminationAsync()` |

> **Session ID in v9+**: There is no session ID passed to `loginAsync()`. The session ID is only available later via `SessionListener.getSessionId()` when `SessionRequestHandler.onStart(SessionListener)` is called. Move `notifyNewSession` logic to `onStart`, gathering any login information from `loginAsync`. However, if `notifyNewSession` can throw exceptions, the exception-related part should be moved to `loginAsync`.

> **Splitting `notifyNewTables`**: Move the main logic of `notifyNewTables` to `SessionRequestHandler.newSubscription(SubscriptionInfo)`. However, any part that issues side-effects to be undone later should be moved to `SubscriptionHandler.onStart(SubscriptionListener)`, paired with cleanup in `SubscriptionHandler.onClose(List<SubscriptionStatistics>)`.

### Data Adapter

| v8 | v9+ | Notes |
|----|-----|-------|
| `DataProvider` | `DataAdapter` | Main entry point |
| `DataProvider.init()` | `DataAdapter.init()` | Similar signature |
| `DataProvider.subscribe(String, boolean)` | `DataAdapter.getItemManager()` + `ItemManager.subscribe()` | Two-step: first get an ItemManager, then subscribe |
| `DataProvider.unsubscribe(String)` | `ItemManager.unsubscribe()` | Called on the ItemManager instance |
| `DataProvider.isSnapshotAvailable(String)` | `ItemManager.isSnapshotAvailable()` | Now scoped to the ItemManager |
| `ItemEventListener.update(String, Map, boolean)` | `ItemListener.snapshot()` / `ItemListener.update()` | Snapshot and update are separate methods; no item name parameter — `ItemListener` is scoped to the item via `ItemManager` |
| `ItemEventListener.endOfSnapshot(String)` | `ItemListener.endOfSnapshot()` | No item name parameter; scoped to the ItemManager |
| `ItemEventListener.clearSnapshot(String)` | `ItemListener.clearSnapshot()` | No item name parameter |
| `ItemEventListener.forceSubscription(String)` | `EnforcingListener.forceSubscriptionAsync(String)` | Moved to a separate listener, now asynchronous |
| `ItemEventListener.unforceSubscription(String)` | `EnforcingListener.unforceSubscriptionAsync(String)` | Moved to a separate listener, now asynchronous |
| `DataProviderException` | `InitException` | Unified with `MetadataProviderException` in `com.lightstreamer.adapter.common` |
| `ResourceUnavailableException` | `AvailabilityException` | From `com.lightstreamer.adapter.common` |

> **`snapshot()` requires an `Instant` parameter**: The signature is `snapshot(Map<String,String>, Instant)`. Pass `null` if no timestamp is available.

### Methods Moved from Metadata to Data Adapter

Three methods that were part of `MetadataProvider` are now handled by `ItemManager` (part of the Data Adapter):

| v8 (MetadataProvider) | v9+ (ItemManager) |
|----------------------|-------------------|
| `getMinSourceFrequency()` | `getPrefilterFrequency()` |
| `getDistinctSnapshotLength()` | `getDistinctSnapshotLength()` |
| `modeMayBeAllowed()` | `getSupportedMode()` — **must implement** |

> **Important**: If your v8 Metadata Adapter used these methods, upgrading requires changes to both the Metadata Adapter and the associated Data Adapters.

## Migration Steps

### 1. Update Dependencies

Replace the v8 dependency with the v9+ one:

```xml
<dependency>
    <groupId>com.lightstreamer</groupId>
    <artifactId>ls-adapter-inprocess</artifactId>
    <version>9.0.0-alpha1</version>
    <classifier>v9plus</classifier>
</dependency>
```

> The `v9plus` classifier makes the switch to the v9+ library explicit. The same library is also published as the main artifact (without classifier), so the `<classifier>` element can also be omitted.

> **JDK requirement**: The prebuilt library JAR targets Java 17, so compiling against it requires **JDK 17 or later**.
>
> For **legacy environments** that still use Java 8 language features, you can set `source`/`target` to `1.8` in your build configuration; at runtime, the Lightstreamer Server already runs on Java 17+, so the resulting adapter classes load without issues. If JDK 17+ is not available for the build either, you can compile the SDK from source (the source code is Java 8 compatible) and use **JDK 8** for the entire build.

### 2. Convert MetadataProvider to MetadataAdapter

**Before (v8):**
```java
public class MyMetadata implements MetadataProvider {
    public CompletableFuture<Void> notifyUser(String user, String password, Map httpHeaders)
            throws AccessException, CreditsException {
        // authenticate
        return CompletableFuture.completedFuture(null);
    }

    public void notifyNewTables(String user, String sessionID, TableInfo[] tables)
            throws CreditsException, NotificationException {
        // authorize subscriptions
    }

    public String[] getItems(String user, String sessionID, String groupID) {
        return new String[] { groupID };  // expand group to items
    }

    public String[] getSchema(String user, String sessionID, String groupID, String schemaName) {
        return new String[] { "field1", "field2" };  // expand schema to fields
    }

    public CompletableFuture<String> notifyUserMessage(String user, String sessionID, String message)
            throws CreditsException, NotificationException {
        // handle client message
        return CompletableFuture.completedFuture(null);
    }
}
```

**After (v9+):**
```java
public class MyMetadata implements MetadataAdapter {
    public CompletionStage<SessionRequestHandler> loginAsync(LoginInfo loginInfo)
            throws AccessException, CreditsException {
        // authenticate using loginInfo.getUser(), loginInfo.getPassword()
        return CompletableFuture.completedFuture(new MySessionHandler());
    }

    // shutdown() is now required
    public void shutdown() { }
}

public class MySessionHandler implements SessionRequestHandler {
    public CompletionStage<SubscriptionHandler> newSubscription(SubscriptionInfo subscr)
            throws CreditsException {
        // Items and fields are now received as lists, not group/schema names
        // Override getItems() / getFields() only if mapping is needed
        return CompletableFuture.completedFuture(new SubscriptionHandler(subscr));
    }

    public CompletionStage<String> userMessageAsync(String message) {
        return CompletableFuture.completedFuture(null);
    }
}
```

### 3. Convert DataProvider to DataAdapter

**Before (v8):**
```java
public class MyData implements DataProvider {
    private ItemEventListener listener;

    public void setListener(ItemEventListener listener) {
        this.listener = listener;
    }

    public void subscribe(String itemName, boolean needsIterator)
            throws SubscriptionException, FailureException {
        // start feeding data
        listener.update(itemName, Map.of("field1", "value1"), true);  // isSnapshot=true
        listener.endOfSnapshot(itemName);
    }

    public void unsubscribe(String itemName) {
        // stop feeding data
    }

    public boolean isSnapshotAvailable(String itemName) {
        return true;
    }
}
```

**After (v9+):**
```java
public class MyData implements DataAdapter {
    private EnforcingListener enforcingListener;

    public void init(Map<String, String> params, File configDir) { }

    // Override to receive the EnforcingListener for forcing/unforcing subscriptions
    @Override
    public void setEnforcingListener(EnforcingListener enforcingListener) {
        this.enforcingListener = enforcingListener;
    }

    public CompletionStage<ItemManager> getItemManager(String itemName) {
        return CompletableFuture.completedFuture(new MyItemManager());
    }

    public void shutdown() { }
}

public class MyItemManager implements ItemManager {
    private ItemListener listener;

    public Mode getSupportedMode() { return Mode.MERGE; }
    public boolean isSnapshotAvailable() { return true; }

    public CompletionStage<Void> subscribe(ItemListener itemListener) {
        this.listener = itemListener;
        itemListener.snapshot(Map.of("field1", "value1"), null);
        itemListener.endOfSnapshot();
        return CompletableFuture.completedFuture(null);
    }

    public CompletionStage<Void> unsubscribe() {
        this.listener = null;
        return CompletableFuture.completedFuture(null);
    }
}
```

### 4. Update adapters.xml

The `adapters.xml` structure remains the same — just update the class names to point to your new implementations:

```xml
<adapters_conf id="MY_SET">
    <metadata_provider>
        <adapter_class>com.example.MyMetadata</adapter_class>
    </metadata_provider>
    <data_provider name="MY_DATA">
        <adapter_class>com.example.MyData</adapter_class>
    </data_provider>
</adapters_conf>
```

### 5. Client Compatibility

If a Metadata Adapter uses the v9+ SDK, the Server will only accept interactions from clients based on **TLCP version 2.6.0 or above**. This means clients must use recent versions of the Lightstreamer Client SDKs. This restriction does not apply to Data Adapters.

This restriction can be relieved on a per-Adapter basis through a compatibility flag in `adapters.xml`, subject to further conditions specified in the `adapters.xml` documentation.

## Discontinued Features

The following features from v8 are no longer available in v9+:

| Feature | Details |
|---------|---------|
| **Group IDs / Schema names** | Clients must now specify item and field names as explicit lists. The Metadata Adapter receives and can modify these lists, but the concept of "expanding" a group ID or schema name is gone. |
| **LiteralBasedProvider** | The ready-made minimal Metadata Adapter is no longer provided in this SDK. Most methods have default implementations. For a ready-made adapter, see the [Reusable Metadata Adapter](https://github.com/Lightstreamer/Lightstreamer-example-ReusableMetadata-adapter-java) project. |
| **byte[] field values** | Only `String` objects can be supplied as field values. The support for `byte[]` as ISO-Latin string representations has been dropped. |
| **Alternative Event structures** | Only `Map` objects can be used for Update Events. `IndexedItemEvent` and similar structures are no longer supported. |
| **Multiple subscription authorization** | `notifyNewTables` previously could receive an array of `TableInfo` objects. `newSubscription()` handles one subscription at a time. |
| **Subscription notification opt-out** | `wantsTablesNotification()` is removed. Lifecycle notifications are always provided without overhead. |
| **ConflictingSessionException** | Removed. Use `CreditsException` in `loginAsync()` instead. To terminate another session, use `SessionListener.forceSessionTerminationAsync()` from the session's handler. |
| **Min/max subscription parameters** | The submission of `min` and `max` attributes for subscription authorization has been discontinued. |

## Further Reading

- [Architecture Overview](architecture-overview.md) — understand the v9+ object model
- [Getting Started](getting-started.md) — build a new adapter from scratch
- [Data Adapter Guide](data-adapter-guide.md) — deep dive into the new data interface
- [Metadata Adapter Guide](metadata-adapter-guide.md) — deep dive into the new metadata interface
- [API Reference](https://lightstreamer.com/api/ls-adapter-inprocess/9.0.0-alpha1/) — full Javadoc
