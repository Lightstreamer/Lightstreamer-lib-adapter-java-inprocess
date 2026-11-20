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

import java.util.List;
import java.util.stream.Collectors;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Provides all the authorized properties of a Client Subscription.
 * This includes the determination of the requested Items and Fields,
 * with the authorized service level for each Item.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Adapter to the Server upon {@link SessionRequestHandler#newSubscription};
 * it can receive callbacks, but only until either {@link #onAbort} or {@link #onClose} is called.
 */
@ParametersAreNonnullByDefault
public class SubscriptionHandler {

    private final @Nonnull SubscriptionInfo subscriptionInfo;

    /**
     * To be used to initialize the object that should provide authorized properties
     * for an authorized Subscription. The Subscription Request details are provided.
     * 
     * @param subscriptionInfo  The information about the Client Subscription Request.
     * It should be the same object submitted for Subscription authorization
     * (see {@link SessionRequestHandler#newSubscription}).
     */
    public SubscriptionHandler(SubscriptionInfo subscriptionInfo) {
        this.subscriptionInfo = subscriptionInfo;
    }

    /**
     * Available to implementation subclasses to access the 
     * information about the related Client Subscription Request.
     * 
     * @return  The information about the Client Subscription Request.
     */
    protected final @Nonnull SubscriptionInfo getSubscriptionInfo() {
        return subscriptionInfo;
    }

    /**
     * Invoked by Lightstreamer on Subscription startup.
     * Provides the Items involved in the Client Subscription Request.
     * For each Item, the properties and authorized service level are
     * provided through a {@link SubscribedItemConfiguration} instance.
     * The returned list should match the Item name references list supplied in the
     * Client Subscription Request (see {@link SubscriptionInfo#getItemRefs()}),
     * but the names of the returned items may or may not be the same.
     * <BR>
     * Possibly, the Item name associated to the name supplied
     * by the Client may be dependent on the User whom the Session belongs.
     * For instance, on the Data Adapter,
     * different Items (one for each User) can be made available to supply
     * some User-dependent information; nevertheless, on the Client side,
     * a common base name can be specified in the Subscription Requests
     * and the actual User-related Item can be determined and returned here.
     * 
     * <BR>Implementation note:<BR>
     * Should be fast. If needed, the list of Items
     * corresponding to the Client Request Item name reference list
     * and the related attributes should be determined in advance,
     * upon the object construction, and returned immediately here.
     *
     * <BR>Implementation note:<BR>
     * The method has a default implementation that keeps the Item name
     * references supplied in the Subscription Request unchanged;
     * then, for each of them, returns a {@link SubscribedItemConfiguration}
     * object with default attributes.
     * 
     * @return  A list of {@link SubscribedItemConfiguration} object, each of which
     * corresponds to an Item being subscribed to. The list must have the same
     * number of elements as the number of Item names in the Client Request.
     */
    public @Nonnull List<SubscribedItemConfiguration> getItems() {
        List<String> itemNames = subscriptionInfo.getItemRefs();
        return itemNames.stream().map(SubscribedItemConfiguration::new).collect(Collectors.toList());
    }

    /**
     * Invoked by Lightstreamer on Subscription startup.
     * Provides the name of the Data Adapter involved in the Client
     * Subscription Request.
     * In fact, in a single Subscription Request, all the involved Items
     * must be supplied by the same Data Adapter, which must be included
     * in the Adapter Set associated to the current Session.
     * The returned name should be based on the name supplied in the Client
     * Subscription Request (see {@link SubscriptionInfo#getDataAdapterRef()}),
     * but it may or may not be the same.
     * However, the Metadata Adapter can determine the name of the
     * Data Adapter freely; for instance, based on the supplied Item list.
     * 
     * <BR>Implementation note:<BR>
     * Should be fast.
     * If needed, the name of the Data Adapter associated to the Client Request
     * should be determined in advance, upon the object construction,
     * and returned immediately here.
     *
     * <BR>Implementation note:<BR>
     * The method has a default implementation that keeps the Data Adapter
     * name reference supplied in the Subscription Request unchanged.
     * 
     * @return  The name of a Data Adapter which must be included
     * in the Adapter Set associated to the current Session.
     */
    public @Nonnull String getDataAdapter() {
        return subscriptionInfo.getDataAdapterRef();
    }

    /**
     * Invoked by Lightstreamer on Subscription startup.
     * Provides the Fields involved in the Client Subscription Request.
     * The returned list should match the field name references list supplied in the
     * Client Subscription Request (see {@link SubscriptionInfo#getFieldRefs()}),
     * but the returned Field names may or may not be the same.
     * Note that, if a Subscription involves multiple Items,
     * the requested Fields are the same for all Items.
     * <BR>
     * Possibly, the Field name associated to the name supplied
     * by the Client may be dependent on the User whom the Session belongs.
     *
     * <BR>Implementation note:<BR>
     * Should be fast. If needed, the list of Field names
     * corresponding to the Client Request Field name reference list
     * should be determined in advance, upon the object construction,
     * and returned immediately here.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that keeps the Field name
     * references supplied in the Subscription Request unchanged.
     * 
     * @return  A List with the names of the Fields. The list must have the same
     * number of elements as the number of Field names in the Client Request.
     */
    public @Nonnull List<String> getFields() {
        return subscriptionInfo.getFieldRefs();
    }

    /**
     * Called by Lightstreamer at Subscription startup to notify that the Subscription
     * could not be performed, despite Adapter approval.
     * No other callbacks will be invoked on the object.
     * 
     * <BR>Implementation note:<BR>
     * Should be fast.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing. It should be
     * overridden if the object creation involved any side effects to be reverted.
     */
    public void onAbort() {
        // do nothing
    }

    /**
     * Called by Lightstreamer at Subscription startup to notify the successful
     * initiation of the Subscription and to provide a listener to receive
     * requests and inquiries related to the Subscription from the Metadata Adapter.
     * <BR>
     * At Subscription termination, a corresponding {@link #onClose} invocation
     * will be issued, whereas {@link #onAbort} is no longer possible.
     * Note that invocations to {@link #onStart} and {@link #onClose} for different
     * Subscriptions for the same Session may happen concurrently, but can be
     * enforced to be sequential with the &lt;sequentialize_table_notifications&gt;
     * setting in the &lt;metadata_provider&gt; block in adapters.xml.
     * 
     * <BR>Implementation note:<BR>
     * Should be fast.
     * However, the Server will still wait for the outcome in the
     * Subscription Data Adapter's DATA (or SET (or SERVER)) thread pool.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing. It can be
     * left if the Adapter doesn't need to leverage the Subscription listener.
     * 
     * @param subscriptionListener  A listener for requests and inquiries from
     * the Metadata Adapter related to the Subscription.
     */
    public void onStart(SubscriptionListener subscriptionListener) {
        // ignore the listener and do nothing
    }

    /**
     * Called by Lightstreamer upon Subscription termination.
     * No other callbacks will be invoked on this object and to the objects
     * obtained through it.
     * Trailing invocations related to Item Update Events pertaining to this
     * Subscription (for instance, to a Selector received for an Item
     * through {@link SubscribedItemConfiguration#getSelector})
     * will still be possible, but the outcome would be eventually ignored.
     * <BR>
     * Note that invocations to {@link #onStart} and {@link #onClose} for different
     * Subscriptions for the same Session may happen concurrently, but can be
     * enforced to be sequential with the &lt;sequentialize_table_notifications&gt;
     * setting in the &lt;metadata_provider&gt; block in adapters.xml.
     * <BR>
     * The invocation also provides the push statistics related with the
     * subscribed Items.
     * 
     * <BR>Implementation note:<BR>
     * Should be fast.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing. It can be
     * left if subscription statistics were not needed. However, it should be
     * overridden if the object creation involved any side effects to be reverted.
     * 
     * @param statistics  A list of statistics information. Each element of the
     * list is in correspondence with a subscribed Item, with the same order
     * as the list returned by {@link #getItems()}.
     */
    public void onClose(@Nullable List<SubscriptionStatistics> statistics) {
        // ignore the statistics and do nothing
    }

}
