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


package com.lightstreamer.adapter.metadata;

import java.io.File;
import java.util.Map;
import java.util.concurrent.CompletionStage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.common.AvailabilityException;
import com.lightstreamer.adapter.common.InitException;
import com.lightstreamer.adapter.common.StateListener;
import com.lightstreamer.adapter.data.DataAdapter;

/**
 * Provides an interface to be implemented by a Metadata Adapter in order
 * to attach a Metadata Provider to Lightstreamer.
 * The configuration of an Adapter instance requires the following Items:
 * <UL>
 * <LI> a unique identification for the instance; </LI>
 * <LI> the Adapter class name; </LI>
 * <LI> optional configuration parameters. </LI>
 * </UL>
 * This is accomplished through the unique &lt;metadata_provider&gt; element
 * in the "adapters.xml" configuration files.
 * <BR>
 * A single instance of each configured Adapter is created by Lightstreamer
 * on startup. For this purpose,
 * any Metadata Adapter must provide a void constructor.
 * After creation, the {@link #init} method is called, providing the
 * Metadata Adapter with the configuration information; then, Lightstreamer
 * provides its own listeners and issues {@link #start}.
 * <BR>
 * A Metadata Adapter is used by Lightstreamer in combination with
 * one or multiple Data Adapters, uniquely associated with it to make up
 * an Adapter Set. In practice, each Adapter Set to be installed into
 * the Server is configured through an "adapters.xml" configuration file,
 * which specifies exactly one Metadata Adapter and one or multiple Data Adapters.
 * <BR>
 * A Metadata Adapter is consulted by Lightstreamer in order
 * to manage the Client Requests to establish Sessions and the Requests
 * pertaining to these Sessions, including Subscription Requests targeted
 * to the associated Data Adapters.
 * A Metadata Adapter supplies information for several different goals,
 * among which:
 * <UL>
 * <LI> the authentication of Users that request to open a Session; </LI>
 * <LI> the handling of the Item, Field, and Data Adapter names received
 *      in the Subscription Requests, which may be considered as references
 *      for the real names used at Adapter level; </LI>
 * <LI> the check of the User accessibility to the requested Items; </LI>
 * <LI> the check of the resource level granted to the User. </LI>
 * </UL>
 * The handling of each Session is carried out by a {@link SessionRequestHandler}
 * object, requested through a {@link #loginAsync} invocation.
 * The Metadata Adapter will keep receiving such callbacks until either
 * the {@link #shutdown} method is called or system shutdown occurs.
 */
@ParametersAreNonnullByDefault
public interface MetadataAdapter {

    /**
     * Called by Lightstreamer on startup to provide initialization information
     * to the Metadata Adapter.
     * The call must not be blocking; any polling cycle or similar must be
     * started in a different thread. Any delay in returning from this call
     * will in turn delay the Server initialization.
     * If an exception occurs in this method, Lightstreamer Server will not
     * be able to complete the startup and will exit.
     *
     * @param params  A Map that contains name-value pairs
     * corresponding to the "param" elements supplied in the Metadata Adapter
     * configuration file under the &lt;metadata_provider&gt; element.
     * In addition, the following entries are added by the Server:
     * <ul>
     * <li>"adapters_conf.id" - the associated value reports the name
     * configured for the Adapter Set, i&#46;e&#46; the name specified for
     * the "id" attribute of the &lt;adapters_conf&gt; element;</li>
     * </ul>
     * Parameters configured as null will also be reported.
     * 
     * @param configDir  The path of the directory on the local disk
     * where the Metadata Adapter configuration file "adapters.xml" resides.
     * 
     * @throws InitException if an error occurs that prevents
     * the correct behavior of the Metadata Adapter. This causes the Server
     * not to complete the startup and to exit.
     */
    void init(Map<String, /*@Nullable*/ String> params, @Nullable File configDir)
            throws InitException;

    /**
     * Called by Lightstreamer on startup, just after {@link #init},
     * to provide a listener to receive health state notifications
     * from the Metadata Adapter.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing. It can be
     * left if the Adapter doesn't support providing health state notifications.
     * 
     * @param stateListener  A listener for Metadata Adapter state change notifications.
     */
    default void setStateListener(StateListener stateListener) {
        // ignore the listener
    }

    /**
     * Called by Lightstreamer on startup, just after providing the state listener
     * and prior to issuing requests.
     * From this invocation, it is possible to call the state listener.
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
     * Called by Lightstreamer to notify that a Data Adapter has been added
     * to the Adapter Set governed by this Metadata Adapter. This may occur
     * immediately after startup, to reflect the initial configuration of the
     * Adapter Set, but also later, if a new Data Adapter is plugged or a
     * previously terminated one is reloaded.
     * Upon the first invocation for a Data Adapter, it is guaranteed that
     * no subscription requests mentioning that Data Adapter will be received
     * until the method returns.
     * <BR>A reference to the actual Data Adapter
     * implementation object can also be provided. The reference is never
     * provided in case of a Data Adapter implemented by Lightstreamer,
     * like a Proxy Data Adapter or a Monitor Data Adapter.
     * <BR>Note that the special Data Adapter carrying the state of the
     * MPN Module, which, when the Module is enabled, is added to the Adapter Set,
     * is not notified. In fact, the handling of subscription requests for that
     * Data Adapter is done internally and not demanded to this Metadata Adapter.
     * 
     * <BR>Implementation note:<BR>
     * Should be fast. A slow implementation would delay this and other Adapter
     * plug/terminate operations on the Adapter Set.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing. It can be
     * left if the Metadata Adapter behavior does not depend on what Data Adapters
     * are currently present in the Adapter Set. Note that subscription requests
     * received can only refer to Data Adapters currently present.
     * 
     * @param dataId  The name configured for the Data Adapter in the Adapter Set.
     * @param ref  A generic reference to the Data Adapter, or null. If supplied,
     * it can be cast to the interface class used (like {@link DataAdapter}),
     * but it may or may not be cast to the actual implementation class,
     * depending on the classloader configuration.
     * 
     * @see SubscriptionInfo
     */
    default void onDataAdapterAvailable(String dataId, @Nullable Object ref) {
        // ignore the info
    }

    /**
     * Called by Lightstreamer to notify that a Data Adapter that was previously
     * notified through {@link #onDataAdapterAvailable} has been
     * terminated. Note that trailing subscription requests mentioning that
     * Data Adapter may still be received, even after the method returns,
     * but they should be refused, as they will never receive data anyway.
     * Then, a new invocation of {@link #onDataAdapterAvailable} will
     * be possible, in case of reload of the Data Adapter.
     * <BR>Note that if the reference to the Data Adapter received through
     * {@link #onDataAdapterAvailable} was stored, now it should be removed,
     * in order not to prevent the collection of the object.
     * 
     * <BR>Implementation note:<BR>
     * Should be fast. A slow implementation would delay this and other Adapter
     * plug/terminate operations on the Adapter Set.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing. It can be
     * left if {@link #onDataAdapterAvailable} is not overridden.
     * 
     * @param dataId  The name configured for the Data Adapter in the Adapter Set.
     * 
     * @see SubscriptionInfo
     */
    default void onDataAdapterUnavailable(String dataId) {
        // ignore the info
    }

    /**
     * Called by Lightstreamer to authorize the establishment of a new
     * Session upon a Client Request. This involves a preliminary check
     * of the authentication credentials of the involved User and
     * a check that the User is currently authorized to open a new Session.
     * <BR>
     * The User authentication should be based on the user and password
     * arguments supplied by the Client. The full report of the Request HTTP
     * headers is also available; they could be used in order to gather
     * information about the Client, but should not be used for authentication,
     * as they may not be under full control by Client code. See also the
     * discussion about the &lt;use_protected_js&gt; Server configuration
     * element, if available.
     * <BR>
     * The outcome should be provided as soon as possible.
     * In fact, a slow implementation may cause a "connection timeout"
     * posed on the Client side to expire, with a consequent new attempt.
     * If this should happen, it is advisable that the second invocation could
     * take advantage of the work already performed during the first invocation.
     * 
     * <BR>Implementation note:<BR>
     * Should be non-blocking and behave asynchronously.
     * Synchronous throw of exceptions is available, but mainly for ease of documentation. 
     * Anyway, the Server invokes the method in the AUTHENTICATION thread pool.
     * The number of asynchronous invocations concurrently pending can be limited
     * through the configuration of &lt;max_pending_requests&gt; for the
     * AUTHENTICATION thread pool.
     * 
     * @param loginInfo  Provides all the details of the Client Request.
     * 
     * @return A CompletionStage that provides a {@link SessionRequestHandler} instance,
     * which confirms the establishment of the new Session and will take care
     * of all Requests related to the new Session.
     * In case of errors, the CompletionStage should use one of the exceptions shown below.
     * 
     * @throws AccessException  if the User credentials are refused.
     * 
     * @throws CreditsException if the User is known but is not enabled to
     * open a Session at the moment.
     * 
     * @throws AvailabilityException  if login handling is not possible because of a temporary issue.
     * This may cause a Client Session Request to fail with the suggestion to retry later.
     */
    @Nonnull CompletionStage<SessionRequestHandler> loginAsync(LoginInfo loginInfo)
            throws AccessException, CreditsException, AvailabilityException;

    /**
     * Called by Lightstreamer to notify the Metadata Adapter that the Adapter
     * will no longer be used and should release any resources.
     * From this moment, no other callbacks will be invoked against this object
     * and the objects obtained through it. However, trailing invocations
     * related to Client Requests concurrently in place will still be possible.
     * As a consequence, if a method may have side-effects on the Adapter state
     * (for instance {@link SessionRequestHandler#newSubscription}), then the Adapter
     * is responsible for checking if a shutdown is in place.
     * <BR>
     * The method is not invoked upon system shutdown, but rather upon dynamic
     * detach of the Adapter, which may occur for various reasons.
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
