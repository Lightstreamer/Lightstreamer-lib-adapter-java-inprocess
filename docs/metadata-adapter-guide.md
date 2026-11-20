# Metadata Adapter Development Guide

This guide covers the implementation of Metadata Adapters, which handle authentication, session management, subscription authorization, and client message processing.

## Overview

A Metadata Adapter is consulted by Lightstreamer to manage client requests. Its responsibilities include:

- **Authentication** of users requesting to open a session
- **Authorization** of subscription requests within a session
- **Mapping** of client-supplied Item and Field names to real Adapter-level names
- **Resource control** (bandwidth, frequency, buffer sizes)
- **Client message handling**
- **Push Notification (MPN) management** (optional)

The main interfaces involved are:

- **`MetadataAdapter`** — entry point, handling initialization and authentication
- **`SessionRequestHandler`** — manages a single user session
- **`SubscriptionHandler`** — manages a single subscription within a session
- **`SubscribedItemConfiguration`** — per-item configuration within a subscription

## MetadataAdapter Lifecycle

1. `init(params, configDir)` — configuration parameters from `adapters.xml`
2. `setStateListener(stateListener)` — health state notifications (optional)
3. `start()` — signals that listeners can be used and requests will begin
4. `onDataAdapterAvailable(dataId, ref)` — called for each Data Adapter added to the Adapter Set
5. `loginAsync(loginInfo)` — called repeatedly for each client session request
6. `shutdown()` — called on dynamic detach

## Authentication Flow

Authentication is the entry point for all client interactions. The Server calls `loginAsync()` with a `LoginInfo` object containing the client's credentials and context:

```java
@Override
public CompletionStage<SessionRequestHandler> loginAsync(LoginInfo loginInfo)
        throws AccessException, CreditsException {

    String user = loginInfo.getUser();          // optional
    String password = loginInfo.getPassword();  // optional
    Map<String, String> headers = loginInfo.getHttpHeaders();
    Map<String, String> context = loginInfo.getClientContext();
    // context includes: REMOTE_IP, REMOTE_PORT, USER_AGENT,
    //                   FORWARDING_INFO, LOCAL_SERVER,
    //                   CLIENT_TYPE, CLIENT_VERSION

    // Validate credentials
    if (!isValid(user, password)) {
        throw new AccessException("Invalid credentials");
    }

    // Return a handler for this session
    return CompletableFuture.completedFuture(new MySessionHandler(user));
}
```

The following diagram shows the authentication flow including interaction with an external web application server:

[![Authentication](images/authentication.png)](images/authentication.png)

### Exception Types

| Exception | Meaning |
|-----------|---------|
| `AccessException` | User credentials are refused |
| `CreditsException` | User is known but not currently authorized to open a session |
| `AvailabilityException` | Login handling temporarily unavailable (client may retry) |

## Session Management with SessionRequestHandler

A `SessionRequestHandler` manages the lifecycle of a single user session. It is returned by `loginAsync()` and receives all session-related callbacks.

### Session Properties

These methods are called once at session startup and should return immediately:

```java
public class MySessionHandler implements SessionRequestHandler {

    @Override
    public Double getAllowedMaxBandwidth() {
        // Return max bandwidth in Kbit/sec, or null for unlimited
        return 100.0;
    }

    @Override
    public Duration getSessionTimeToLive() {
        // Return max session duration, or null for unlimited
        return Duration.ofHours(8);
    }
}
```

### Session Lifecycle

| Callback | When | Purpose |
|----------|------|---------|
| `onStart(SessionListener)` | Session successfully established | Provides the `SessionListener` for session control |
| `onAbort()` | Session establishment failed despite Adapter approval | Revert any side effects |
| `onClose()` | Session terminated normally | Clean up session resources |

Only one of `onAbort()` or `onClose()` will be called per session. After `onStart()`, only `onClose()` is possible.

### Using SessionListener

The `SessionListener` received via `onStart()` provides:

```java
@Override
public void onStart(SessionListener sessionListener) {
    this.sessionListener = sessionListener;

    // Get the session ID (for logging, JMX integration, etc.)
    String sessionId = sessionListener.getSessionId();

    // Force session termination if needed later:
    // sessionListener.forceSessionTerminationAsync();
    // sessionListener.forceSessionTerminationAsync(-1, "Kicked by admin");
}
```

## Subscription Authorization

When a client sends a subscription request, the Server calls `newSubscription()` on the session's `SessionRequestHandler`:

```java
@Override
public CompletionStage<SubscriptionHandler> newSubscription(SubscriptionInfo subscr)
        throws CreditsException {

    // Access request details
    List<String> itemRefs = subscr.getItemRefs();       // client-supplied item names
    List<String> fieldRefs = subscr.getFieldRefs();     // client-supplied field names
    String dataAdapterRef = subscr.getDataAdapterRef(); // target Data Adapter
    Mode mode = subscr.getMode();                       // requested publishing mode
    String selector = subscr.getSelector();             // optional selector name

    // Authorize and return a handler
    return CompletableFuture.completedFuture(new SubscriptionHandler(subscr));
}
```

### Exception Types for Subscription

| Exception | Meaning |
|-----------|---------|
| `CreditsException` | User not currently authorized for this subscription |
| `ItemsException` | Issues with the requested Items |
| `FieldsException` | Issues with the requested Fields |
| `DataAdapterException` | Issues with the referenced Data Adapter |
| `ModeException` | Issues with the requested publishing Mode |
| `SelectorException` | Issues with the requested Selector |

The following diagram illustrates the full subscription workflow from client request through authorization to data delivery:

[![Typical subscription workflow](images/typical-subscription-workflow-high-level-view.png)](images/typical-subscription-workflow-high-level-view.png)

See also the [full subscription workflow diagram](images/typical-subscription-workflow.png) for an expanded view.

## SubscriptionHandler: Mapping and Configuration

The `SubscriptionHandler` is a class with default implementations that you can extend. It maps client-supplied references to real Adapter-level names and configures each subscribed Item.

### Mapping Item Names

Override `getItems()` to map client-supplied item references to real item names known by the Data Adapter:

```java
public class MySubscriptionHandler extends SubscriptionHandler {

    public MySubscriptionHandler(SubscriptionInfo info) {
        super(info);
    }

    @Override
    public List<SubscribedItemConfiguration> getItems() {
        // Map each client reference to a real item name
        return getSubscriptionInfo().getItemRefs().stream()
            .map(ref -> new SubscribedItemConfiguration("real_" + ref))
            .collect(Collectors.toList());
    }
}
```

### Mapping Field Names

Override `getFields()` to map client-supplied field references to real field names:

```java
@Override
public List<String> getFields() {
    // Map each client field reference to a real field name
    return getSubscriptionInfo().getFieldRefs().stream()
        .map(ref -> "real_" + ref)
        .collect(Collectors.toList());
}
```

### Mapping the Data Adapter

Override `getDataAdapter()` to route the subscription to a specific Data Adapter:

```java
@Override
public String getDataAdapter() {
    // Route to a specific Data Adapter based on item content
    return "MARKET_DATA";
}
```

The default implementation keeps all client references unchanged.

### Subscription Lifecycle

| Callback | When | Purpose |
|----------|------|---------|
| `onStart(SubscriptionListener)` | Subscription successfully initiated | Provides control over the subscription |
| `onAbort()` | Subscription failed despite Adapter approval | Revert side effects |
| `onClose(List<SubscriptionStatistics>)` | Subscription terminated | Receive push statistics, clean up |

The `SubscriptionListener` received via `onStart()` provides:

- `getSubId()` — progressive subscription index within the session
- `forceUnsubscriptionAsync()` — force-terminate the subscription from server side

The `SubscriptionStatistics` received via `onClose()` provides per-item statistics:

- `getTotRealTime()` — real-time updates sent
- `getTotLost()` — updates lost due to buffer restrictions
- `getTotFiltered()` — updates filtered out by server-side resampling or selectors

## SubscribedItemConfiguration: Per-Item Settings

Each `SubscribedItemConfiguration` specifies the properties and service level for a single subscribed Item:

```java
public class MyItemConfig extends SubscribedItemConfiguration {

    public MyItemConfig(String itemName) {
        super(itemName);
    }

    @Override
    public Double getAllowedMaxItemFrequency() {
        // Max update frequency in Updates/sec, or null for unlimited
        return 5.0;
    }

    @Override
    public Integer getAllowedBufferSize() {
        // Max buffer size for queued updates, or null for unlimited
        return 10;
    }

    @Override
    public Predicate<ItemEvent> getSelector() {
        // Optional: filter updates based on field values
        return event -> !"HIDDEN".equals(event.getValue("status"));
    }

    @Override
    public Consumer<CustomizableItemEvent> getCustomizer() {
        // Optional: modify field values per-user before delivery
        return event -> {
            event.setValue("personalizedField", "value-for-" + userId);
        };
    }
}
```

### Selector vs. Customizer

- A **Selector** (`Predicate<ItemEvent>`) determines whether an update should reach the client. It runs before the customizer.
- A **Customizer** (`Consumer<CustomizableItemEvent>`) modifies field values in an update before delivery. It can add, modify, or remove fields.

Both should be very fast, as they run in the Server's inner loop.

## Client Message Handling

The `SessionRequestHandler` can receive and process messages from clients:

```java
@Override
public CompletionStage<String> userMessageAsync(String message)
        throws CreditsException, MessageException {

    // Process the message and optionally return a response
    if (message.startsWith("ORDER|")) {
        processOrder(message);
        return CompletableFuture.completedFuture("OK");
    }
    throw new MessageException("Unknown message format");
}
```

## Data Adapter Notifications

The Metadata Adapter is notified when Data Adapters are added or removed from the Adapter Set:

```java
@Override
public void onDataAdapterAvailable(String dataId, Object ref) {
    // A Data Adapter has been added. 'ref' can be cast to DataAdapter
    // if it's a Java in-process adapter based on this SDK.
}

@Override
public void onDataAdapterUnavailable(String dataId) {
    // A Data Adapter has been removed.
}
```

## Push Notifications (MPN)

MPN support is optional and allows Lightstreamer to deliver data updates as push notifications to mobile and web clients via APNs (Apple) and FCM (Google). The default implementations of all MPN methods throw `CreditsException`, effectively disabling MPN.

For full details on device authorization, subscription activation and reactivation, notification format, trigger expressions, and all MPN interfaces, see the dedicated [Push Notifications (MPN) Guide](mpn-guide.md).

## Health State Management

Like the Data Adapter, the Metadata Adapter can report its health via `StateListener`:

```java
@Override
public void setStateListener(StateListener stateListener) {
    this.stateListener = stateListener;
}
```

- `stateListener.disabled()` — stop receiving requests (existing sessions remain)
- `stateListener.resumed()` — resume normal operation
- `stateListener.restarted()` — resume, but all existing `SessionRequestHandler` instances are considered dismissed (implicit `onAbort`/`onClose`)

## Further Reading

- [Architecture Overview](architecture-overview.md) — the overall SDK structure
- [Data Adapter Guide](data-adapter-guide.md) — the data provisioning counterpart
- [Push Notifications (MPN) Guide](mpn-guide.md) — device authorization, subscription activation, notification format
- [Threading and Async](threading-and-async.md) — concurrency model
- [API Reference](https://lightstreamer.com/api/ls-adapter-inprocess/9.0.0.alpha.1/) — full Javadoc
