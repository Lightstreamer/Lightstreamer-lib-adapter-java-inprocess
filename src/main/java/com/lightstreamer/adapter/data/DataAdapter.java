/*
 * Copyright (C) 2024 Lightstreamer Srl
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
*/


package com.lightstreamer.adapter.data;

import java.io.File;
import java.util.Map;
import java.util.concurrent.CompletionStage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.common.AvailabilityException;
import com.lightstreamer.adapter.common.InitException;
import com.lightstreamer.adapter.common.Mode;
import com.lightstreamer.adapter.common.StateListener;

/**
 * Provides an interface to be implemented by a Data Adapter in order
 * to attach a Data Provider to Lightstreamer.
 * The configuration of an Adapter instance requires the following Items:
 * <UL>
 * <LI> a unique identification for the instance; </LI>
 * <LI> the Adapter class name; </LI>
 * <LI> optional configuration parameters. </LI>
 * </UL>
 * This is accomplished through a &lt;data_provider&gt; element in the
 * "adapters.xml" configuration files.
 * <BR>
 * A single instance of each configured Adapter is created by Lightstreamer
 * on startup. For this purpose,
 * any Data Adapter must provide a void constructor.
 * After creation, the {@link #init} method is called, providing the
 * Data Adapter with the configuration information; then, Lightstreamer
 * provides its own listeners and issues {@link #start}.
 * <BR>
 * Data Adapters are used by Lightstreamer to obtain all data to be
 * pushed to the Clients. Any Item requested by a Client must refer to one
 * supplied by the configured Data Adapters. The handling of each Item is
 * carried out by a {@link ItemManager} object, requested through a
 * {@link #getItemManager(String)} invocation.
 * The Data Adapter will keep receiving such callbacks until either
 * the {@link #shutdown} method is called or system shutdown occurs.
 * <BR>
 * A Data Adapter supplies data in a publish/subscribe way. Lightstreamer
 * asks for data by calling the {@link ItemManager#subscribe(ItemListener)}
 * and {@link ItemManager#unsubscribe} methods for various Items
 * and the Data Adapter sends Update Events to the Server through the proper
 * listener in an asynchronous way.
 * <BR>
 * A Data Adapter can also support Snapshot management. Upon Subscription
 * to an Item, the current State of the Item data can be sent to the Server
 * before the Updates. This allows the Server to maintain the Item State,
 * by integrating the new Update Events into the State (in a way that depends
 * on the Item {@link Mode}) and to make this State available to the Clients.
 */
@ParametersAreNonnullByDefault
public interface DataAdapter {
    
    /**
     * Called by Lightstreamer on startup, to provide initialization information
     * to the Data Adapter.
     * The call must not be blocking; any polling cycle or similar must be
     * started in a different thread. Any delay in returning from this call
     * will in turn delay the Server initialization.
     * If an exception occurs in this method, Lightstreamer Server can't
     * complete the startup and must exit.
     *
     * @param params  A Map that contains name-value pairs
     * corresponding to the "param" elements supplied in the Data Adapter
     * configuration file under the &lt;data_provider&gt; element.
     * In addition, the following entries are added by the Server:
     * <ul>
     * <li>"adapters_conf.id" - the associated value reports the name
     * configured for the Adapter Set, i&#46;e&#46; the name specified for
     * the "id" attribute of the &lt;adapters_conf&gt; element;</li>
     * <li>"data_provider.name" - the associated value reports the name
     * configured for the Data Adapter, i&#46;e&#46; the name specified for
     * the "name" attribute of the &lt;data_providerf&gt; element (or its
     * default, which is "default").</li>
     * </ul>
     * Parameters configured as null will also be reported.
     * 
     * @param configDir  The path of the directory on the local disk
     * where the Data Adapter configuration file "adapters.xml" resides.
     * 
     * @throws InitException if an error occurs that prevents
     * the correct behavior of the Data Adapter. This causes the Server
     * not to complete the startup and to exit.
     */
    void init(Map<String, /*@Nullable*/ String> params, @Nullable File configDir)
        throws InitException;

    /**
     * Called by Lightstreamer on startup, just after {@link #init},
     * to provide a listener to receive health state notifications
     * from the Data Adapter.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing. It can be
     * left if the Adapter doesn't support providing health state notifications.
     * 
     * @param stateListener  A listener for Data Adapter state change notifications.
     */
    default void setStateListener(StateListener stateListener) {
        // ignore the listener
    }

    /**
     * Called by Lightstreamer on startup, just after {@link #init},
     * to provide a listener to receive requests from the Data Adapter
     * to enforce the Subscriptions of Items regardless of Client activity.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing. It can be
     * left if the Adapter doesn't need to enforce Subscriptions.
     * 
     * @param enforcinglListener  A listener for requests from the Data Adapter.
     */
    default void setEnforcingListener(EnforcingListener enforcinglListener) {
        // ignore the listener
    }

    /**
     * Called by Lightstreamer on startup, just after providing the listeners
     * and prior to issuing requests.
     * From this invocation, it is possible to call the listeners.
     * For instance, if the Adapter is disabled at startup, it is possible
     * to invoke {@link StateListener#disabled()} now.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing.
     */
    default void start() {
        // do nothing
    }

    /**
     * Called by Lightstreamer to acquire a handler for a specific Item.
     * The returned {@link ItemManager} will receive Subscription/Unsubscription
     * requests and other related inquiries.
     * Multiple invocations for the same Item are possible, but the Server ensures
     * that it will request a new {@link ItemManager} only after invoking
     * {@link ItemManager#dispose()} on the previous one
     * (but see also {@link StateListener#restarted}).
     * 
     * <BR>Implementation note:<BR>
     * Should be non-blocking and behave asynchronously.
     * Synchronous throw of exceptions is available, but mainly for ease of documentation. 
     * However, the Server will still wait for the outcome in the DATA (or SET (or SERVER)) thread pool.
     * 
     * @param itemName  An Item name.
     * 
     * @return A CompletionStage that provides the requested {@link ItemManager} instance,
     * or null if the Item is not recognized.
     * In case of errors, the CompletionStage should use one of the exceptions shown below.
     * 
     * @throws SubscriptionException  if Item handling is not possible because of a severe issue.
     * This may cause a Client Subscription Request to fail.
     * 
     * @throws AvailabilityException  if Item handling is not possible because of a temporary issue.
     * This may cause a Client Subscription Request to fail with the suggestion to retry later.
     */
    @Nonnull CompletionStage</*Nullable*/ ItemManager> getItemManager(String itemName)
        throws SubscriptionException, AvailabilityException;

    /**
     * Called by Lightstreamer to notify the Data Adapter that the Adapter
     * will no longer be used and should release any resources.
     * In particular, further invocations to existing {@link ItemListener}'s
     * will no longer have any effect.
     * <BR>
     * From this moment, no other callbacks will be invoked against this object
     * and the objects obtained through it. However, trailing invocations
     * related to Client Requests concurrently in place will still be possible.
     * As a consequence, if a method may have side-effects on the Adapter state
     * (for instance {@link ItemManager#subscribe}), then the Adapter
     * is responsible for checking if a shutdown is in place.
     * <BR>
     * The method is not invoked upon system shutdown, but only upon dynamic
     * detach of the Adapter, for various reasons.
     * So, if the Adapter blocks any external resource that is not automatically
     * unblocked upon system shutdown, it should leverage the JVM shutdown hook.
     * <BR>
     * The method may also be invoked upon adapter initialization, if anything
     * goes wrong and the initialization has to be given up and aborted.
     * In the latter case, the invocation may occur even before completion
     * of the initialization (that is, concurrently with initialization-related
     * invocations like {@link #init} or {@link #start}) and this obviously
     * invalidates such invocations.
     * 
     * <BR>Implementation note:<BR>
     * Should be fast; anyway, the Server invokes the method asynchronously.
     */
    void shutdown();

}
