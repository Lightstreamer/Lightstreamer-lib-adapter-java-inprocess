# Push Notifications (MPN) Guide

This guide covers the implementation of Mobile Push Notifications (MPN) support in the Metadata Adapter. MPN allows Lightstreamer to deliver data updates as push notifications to mobile and web clients via platform-specific services (APNs for Apple, FCM for Google).

> **Edition Note:** Push Notifications is an optional feature, available depending on Edition and License Type.

## Overview

MPN support is built on top of the Metadata Adapter's session management. The `SessionRequestHandler` receives MPN-related requests, which follow a flow similar to regular subscription authorization but with additional steps for device access and notification configuration.

The main interfaces involved are:

- **`MPNDeviceInfo`** — identifies a target device and application
- **`MPNActivationInfo`** — details of a new MPN subscription request
- **`MPNActivationHandler`** — authorizes and configures a new MPN subscription
- **`MPNReactivationInfo`** — details of an existing MPN subscription to reactivate
- **`MPNReactivationHandler`** — authorizes and reconfigures an existing MPN subscription
- **`MPNSubscriptionInfo`** — notification format and trigger expression
- **`MPNItemConfiguration`** — per-item frequency and buffer settings
- **`MPNPlatformType`** — enum: `APPLE` or `GOOGLE`

All MPN types are in the `com.lightstreamer.adapter.metadata.mpn` package.

## Enabling MPN Support

By default, all MPN methods on `SessionRequestHandler` throw `CreditsException("Unsupported feature")`, effectively disabling MPN. To enable MPN, override the relevant methods.

The minimum set of methods to override:

1. **`notifyMpnDeviceAccess(MPNDeviceInfo)`** — prerequisite for all MPN operations
2. **`newMpnActivation(MPNActivationInfo)`** — authorize new MPN subscriptions
3. **`notifyMpnSubscriptionActivation(MPNSubscriptionInfo)`** — on the returned handler, authorize the actual push notification

## Device Access Authorization

Before any MPN operation can proceed, the Server calls `notifyMpnDeviceAccess()` to verify that the user is allowed to use the specified device:

```java
@Override
public CompletionStage<Void> notifyMpnDeviceAccess(MPNDeviceInfo device)
        throws CreditsException, MPNDataException {

    MPNPlatformType platform = device.getType();        // APPLE or GOOGLE
    String appId = device.getApplicationId();            // bundle ID or package name
    String token = device.getDeviceToken();              // platform registration token

    // Validate device access
    if (!isDeviceAllowed(platform, appId, token)) {
        throw new CreditsException(0, "Device not authorized");
    }

    return CompletableFuture.completedFuture(null);
}
```

A device is uniquely identified by the combination of platform type, application ID, and device token. The same physical device used by two different applications is treated as two different MPN devices.

This method is a prerequisite for all MPN operations: activation, deactivation, and token changes.

### Device Token Changes

When a device token is updated (e.g., after an OS-level token refresh), the Server calls `notifyMpnDeviceTokenChange()`:

```java
@Override
public CompletionStage<Void> notifyMpnDeviceTokenChange(MPNDeviceInfo device, String newDeviceToken)
        throws CreditsException, MPNDataException {

    // Validate the new token
    if (!isTokenValid(newDeviceToken)) {
        throw new MPNDataException("Invalid device token");
    }

    return CompletableFuture.completedFuture(null);
}
```

## MPN Subscription Activation

When a client requests a new MPN subscription, the Server calls `newMpnActivation()` on the `SessionRequestHandler`. This works similarly to `newSubscription()` for regular subscriptions:

```java
@Override
public CompletionStage<MPNActivationHandler> newMpnActivation(MPNActivationInfo subscr)
        throws CreditsException, ItemsException {

    // Access request details (similar to SubscriptionInfo)
    List<String> itemRefs = subscr.getItemRefs();
    List<String> fieldRefs = subscr.getFieldRefs();
    String dataAdapterRef = subscr.getDataAdapterRef();
    Mode mode = subscr.getMode();

    return CompletableFuture.completedFuture(new MyMPNActivationHandler(subscr));
}
```

### Implementing MPNActivationHandler

`MPNActivationHandler` is an abstract class similar in purpose to `SubscriptionHandler` — it maps client references to real names and configures items. It also adds a callback for authorizing the push notification itself:

```java
public class MyMPNActivationHandler extends MPNActivationHandler {

    public MyMPNActivationHandler(MPNActivationInfo info) {
        super(info);
    }

    // Optional: map item references to real names (default keeps them unchanged)
    @Override
    public List<MPNItemConfiguration> getItems() {
        return getActivationInfo().getItemRefs().stream()
            .map(ref -> new MPNItemConfiguration("real_" + ref))
            .collect(Collectors.toList());
    }

    // Optional: map field references to real names (default keeps them unchanged)
    @Override
    public List<String> getFields() {
        return getActivationInfo().getFieldRefs();
    }

    // Optional: route to a specific Data Adapter (default keeps the reference unchanged)
    @Override
    public String getDataAdapter() {
        return getActivationInfo().getDataAdapterRef();
    }

    // Required: authorize the push notification
    @Override
    public CompletionStage<Void> notifyMpnSubscriptionActivation(MPNSubscriptionInfo mpnSubscription)
            throws CreditsException, MPNDataException {

        MPNDeviceInfo device = mpnSubscription.getDevice();
        String format = mpnSubscription.getNotificationFormat();  // JSON format descriptor
        String trigger = mpnSubscription.getTrigger();            // optional trigger expression

        // Validate the trigger expression if present
        if (trigger != null && !isTriggerSafe(trigger)) {
            throw new MPNDataException("Invalid trigger expression");
        }

        return CompletableFuture.completedFuture(null);
    }
}
```

### MPNItemConfiguration

Each `MPNItemConfiguration` provides per-item settings for the MPN subscription, similar to `SubscribedItemConfiguration` but without selector and customizer support:

```java
public class MyMPNItemConfig extends MPNItemConfiguration {

    public MyMPNItemConfig(String itemName) {
        super(itemName);
    }

    @Override
    public Double getAllowedMaxItemFrequency() {
        // Max update frequency in Updates/sec, or null for unlimited.
        // For push notifications, a low frequency is recommended.
        return 1.0;
    }

    @Override
    public Integer getAllowedBufferSize() {
        // Max buffer size for queued updates, or null for unlimited
        return 5;
    }
}
```

## MPN Subscription Reactivation

When a client modifies an existing MPN subscription (e.g., changes the notification format or trigger), the Server calls `newMpnReactivation()`. The items, fields, and data adapter of the subscription cannot change — only notification properties can be modified:

```java
@Override
public CompletionStage<MPNReactivationHandler> newMpnReactivation(MPNReactivationInfo subscr)
        throws CreditsException {

    // These are the actual names (not references), determined during initial activation
    List<String> itemNames = subscr.getItemNames();
    List<String> fields = subscr.getFields();
    String dataAdapter = subscr.getDataAdapter();
    Mode mode = subscr.getMode();

    return CompletableFuture.completedFuture(new MyMPNReactivationHandler(subscr));
}
```

### Implementing MPNReactivationHandler

`MPNReactivationHandler` is similar to `MPNActivationHandler` but only allows updating item configurations and re-authorizing the notification:

```java
public class MyMPNReactivationHandler extends MPNReactivationHandler {

    public MyMPNReactivationHandler(MPNReactivationInfo info) {
        super(info);
    }

    // Optional: provide updated item configurations (default uses defaults)
    @Override
    public List<MPNItemConfiguration> getItems() {
        return getReactivationInfo().getItemNames().stream()
            .map(MPNItemConfiguration::new)
            .collect(Collectors.toList());
    }

    // Required: re-authorize the push notification
    @Override
    public CompletionStage<Void> notifyMpnSubscriptionActivation(MPNSubscriptionInfo mpnSubscription)
            throws CreditsException, MPNDataException {

        String trigger = mpnSubscription.getTrigger();
        if (trigger != null && !isTriggerSafe(trigger)) {
            throw new MPNDataException("Invalid trigger expression");
        }

        return CompletableFuture.completedFuture(null);
    }
}
```

### Key Differences: Activation vs. Reactivation

| Aspect | MPNActivationHandler | MPNReactivationHandler |
|--------|---------------------|----------------------|
| Info interface | `MPNActivationInfo` | `MPNReactivationInfo` |
| Item names | References (can be mapped) | Actual names (already resolved) |
| Fields | References (can be mapped) | Actual names (already resolved) |
| Data Adapter | Reference (can be mapped) | Actual name (already resolved) |
| `getItems()` | Maps references to `MPNItemConfiguration` | Provides updated `MPNItemConfiguration` |
| `getFields()` | Available for mapping | Not available (already resolved) |
| `getDataAdapter()` | Available for mapping | Not available (already resolved) |

## MPN Subscription Lifecycle

MPN subscriptions are **not tied to user sessions**. Once activated, they persist across session boundaries until explicitly deactivated. Key points:

- Activation is authorized within a session, but the subscription outlives the session
- Deactivation can happen in a different session which is allowed to access the same device
- Deactivation does not currently require authorization by the Metadata Adapter
- The `dispose()` callback on the handler signals that it will no longer receive callbacks

## Trigger Expressions

The trigger expression (`MPNSubscriptionInfo.getTrigger()`) is a Java boolean expression that determines when a push notification should fire. When set, at most one notification is sent — for the first update where the expression evaluates to `true`.
In fact, the expression may include references to subscribed fields, so the actual value can vary with each update.

> **Security Note:** The trigger is interpreted as Java source code. Always validate trigger expressions carefully, as they may contain maliciously crafted code. The MPN notifiers configuration file provides a first-line validation mechanism based on regular expressions.

## Notification Format

The notification format (`MPNSubscriptionInfo.getNotificationFormat()`) is a JSON descriptor whose structure depends on the platform type:

- **APNs** (Apple): follows the APNs payload structure
- **FCM** (Google): follows the FCM message structure

The format may include references to subscribed fields, so the actual notification content can vary with each update.

## Exception Types

| Exception | When to Use |
|-----------|-------------|
| `CreditsException` | User not authorized for MPN operations |
| `MPNDataException` | Invalid parameters (device info, trigger expression, etc.) |
| `ItemsException` | Issues with requested items (including selector/customizer requirements, which are unsupported in MPN) |
| `FieldsException` | Issues with requested fields |
| `DataAdapterException` | Issues with the referenced Data Adapter |
| `ModeException` | Issues with the requested publishing mode |

## Further Reading

- [Metadata Adapter Guide](metadata-adapter-guide.md) — authentication, authorization, session management
- [Threading and Async](threading-and-async.md) — concurrency model
- [API Reference](https://lightstreamer.com/api/ls-adapter-inprocess/9.0.0.alpha.1/) — full Javadoc
