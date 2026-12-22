# Getting Started

This guide walks you through setting up and running your first Lightstreamer Adapter using the Java In-Process Adapter SDK v9+.

## Prerequisites

- **JDK 17** or later
- **Maven** (or another build tool like Gradle)
- **Lightstreamer Server 8.0** or later — [download](https://lightstreamer.com/download/)

## Add the Maven Dependency

Add the following to your `pom.xml`:

```xml
<dependency>
    <groupId>com.lightstreamer</groupId>
    <artifactId>ls-adapter-inprocess</artifactId>
    <version>9.0.0-alpha1</version>
    <classifier>v9plus</classifier>
</dependency>
```

> The `v9plus` classifier distinguishes v9+ artifacts from earlier SDK versions. The same library is also published as the main artifact (without classifier), so the `<classifier>` element can also be omitted.

## Implement a Minimal Data Adapter

A Data Adapter feeds real-time data to Lightstreamer. At minimum, you need to implement the `DataAdapter` interface and provide an `ItemManager` for each Item.

```java
package com.example;

import com.lightstreamer.adapter.common.Mode;
import com.lightstreamer.adapter.data.*;

import java.io.File;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public class MyDataAdapter implements DataAdapter {

    @Override
    public void init(Map<String, String> params, File configDir) {
        // Read configuration parameters if needed
    }

    @Override
    public CompletionStage<ItemManager> getItemManager(String itemName) {
        if ("greetings".equals(itemName)) {
            return CompletableFuture.completedFuture(new GreetingsItemManager());
        }
        // Return null for unrecognized items
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public void shutdown() {
        // Release resources
    }
}
```

```java
package com.example;

import com.lightstreamer.adapter.common.Mode;
import com.lightstreamer.adapter.data.*;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public class GreetingsItemManager implements ItemManager {

    private volatile ItemListener listener;

    @Override
    public Mode getSupportedMode() {
        return Mode.DISTINCT;
    }

    @Override
    public boolean isSnapshotAvailable() {
        return true;
    }

    @Override
    public CompletionStage<Void> subscribe(ItemListener itemListener) {
        this.listener = itemListener;

        // Send a snapshot event
        itemListener.snapshot(
            Map.of("message", "Hello, World!", "timestamp", String.valueOf(System.currentTimeMillis())),
            null
        );
        itemListener.endOfSnapshot();

        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletionStage<Void> unsubscribe() {
        this.listener = null;
        return CompletableFuture.completedFuture(null);
    }
}
```

## Implement a Minimal Metadata Adapter

A Metadata Adapter handles authentication and subscription authorization. A minimal implementation accepts all users and allows all subscriptions:

```java
package com.example;

import com.lightstreamer.adapter.common.AvailabilityException;
import com.lightstreamer.adapter.metadata.*;

import java.io.File;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public class MyMetadataAdapter implements MetadataAdapter {

    @Override
    public void init(Map<String, String> params, File configDir) {
        // Read configuration parameters if needed
    }

    @Override
    public CompletionStage<SessionRequestHandler> loginAsync(LoginInfo loginInfo) {
        // Accept all users — return a SessionRequestHandler
        return CompletableFuture.completedFuture(new MySessionHandler());
    }

    @Override
    public void shutdown() {
        // Release resources
    }
}
```

```java
package com.example;

import com.lightstreamer.adapter.metadata.*;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public class MySessionHandler implements SessionRequestHandler {

    @Override
    public CompletionStage<SubscriptionHandler> newSubscription(SubscriptionInfo subscr) {
        // Authorize all subscriptions with default settings
        return CompletableFuture.completedFuture(new SubscriptionHandler(subscr));
    }

    @Override
    public CompletionStage<String> userMessageAsync(String message) {
        // Echo messages back
        return CompletableFuture.completedFuture(message);
    }
}
```

## Configure the Adapter Set

Create a subfolder under the Server's `adapters/` directory (e.g., `adapters/MyAdapterSet/`) and place an `adapters.xml` file in it:

```xml
<?xml version="1.0"?>
<adapters_conf id="MY_ADAPTER_SET">

    <metadata_provider>
        <adapter_class>com.example.MyMetadataAdapter</adapter_class>
    </metadata_provider>

    <data_provider name="MY_GREETINGS_ADAPTER">
        <adapter_class>com.example.MyDataAdapter</adapter_class>
    </data_provider>

</adapters_conf>
```

## Deploy and Run

1. **Build** your adapter project:
   ```sh
   mvn package
   ```

2. **Copy** the resulting JAR (and any dependencies) into a `lib/` subfolder within your Adapter Set directory:
   ```
   adapters/MyAdapterSet/
     ├── adapters.xml
     └── lib/
         └── my-adapter-1.0.jar
   ```

3. **Start** Lightstreamer Server. The Server will discover and load your Adapter Set on startup.

4. **Verify** in the Server logs that your Adapter Set has been loaded successfully. Look for messages referencing `MY_ADAPTER_SET`.

## Next Steps

- [Architecture Overview](architecture-overview.md) — understand the object model and interface hierarchy
- [Data Adapter Guide](data-adapter-guide.md) — publishing modes, snapshots, stale notifications, and more
- [Metadata Adapter Guide](metadata-adapter-guide.md) — authentication, authorization, MPN support
- [Push Notifications (MPN) Guide](mpn-guide.md) — device authorization, subscription activation, notification format
- [Threading and Async](threading-and-async.md) — concurrency model and `CompletionStage` patterns
- [Examples](https://demos.lightstreamer.com/?p=lightstreamer&t=adapter&a=javaadapter) — complete working adapter examples
- [API Reference](https://lightstreamer.com/api/ls-adapter-inprocess/9.0.0-alpha1/) — full Javadoc
