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

import java.util.function.Consumer;
import java.util.function.Predicate;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.common.Mode;
import com.lightstreamer.adapter.data.ItemManager;

/**
 * Provides all the information related to a subscribed Item.
 * For this Item, the properties and authorized service level are
 * provided, also depending on the originating Subscription Request,
 * the underlying Session and the involved User.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Adapter to the Server upon {@link SubscriptionHandler#getItems};
 * it can receive callbacks until the end of the lifecycle of the originating {@link SubscriptionHandler}.
 * Note that trailing invocations related to Item Update Events pertaining to this
 * Subscription (for instance, to a supplied Selector} will still be possible,
 * but the outcome would be eventually ignored.
 */
@ParametersAreNonnullByDefault
public class SubscribedItemConfiguration {

    private final @Nonnull String itemName;

    /**
     * To be used to initialize the object that should provide authorized properties
     * for an Item involved in an authorized Subscription. The Item name is provided.
     * 
     * @param itemName  The name of the Item. See {@link SubscriptionHandler#getItems}).
     */
    public SubscribedItemConfiguration(String itemName) {
        this.itemName = itemName;
    }

    /**
     * Called by Lightstreamer at Subscription startup.
     * Provides the name of the Item to be subscribed to the Data Adapter
     * associated with the Subscription.
     * 
     * @return  An Item name that should be known to the Data Adapter.
     */
    public final @Nonnull String getItemName() {
        return itemName;
    }

    /**
     * Called by Lightstreamer at Subscription startup if the publishing
     * {@link Mode} specified in the Subscription is {@link Mode#MERGE}
     * or {@link Mode#DISTINCT} or {@link Mode#COMMAND}.
     * Provides the maximum Update Event frequency to be allowed for the Item.
     * In practice, in case of an incoming Update Event frequency from the
     * Data Adapter that is greater than the specified value, the Server will
     * resample the flow down to the specified frequency (but see also
     * {@link ItemManager#getPrefilterFrequency}). 
     * An unlimited frequency can also be specified, in which case no
     * resampling will be done.
     * Such resampling is applied in different ways depending on the
     * publishing {@link Mode}.
     * See the technical documents for a detailed description.
     * <BR>
     * The maximum frequency is also specified in the Client Subscription
     * Request, but this method can further restrict the limit.
     * Moreover, if the Subscription Request specifies that unfiltered
     * dispatching is needed, then returning any limited maximum frequency
     * here will cause the refusal of the Request by the Server.
     * 
     * <BR><B>Edition Note:</B><BR>
     * A further global frequency limit could also be
     * imposed by the Server, depending on Edition and License Type; this
     * specific limit also applies to {@link Mode#RAW} Mode and to unfiltered dispatching.  
     * To know what features are enabled by your license, please see the License
     * tab of the Monitoring Dashboard (by default, available at /dashboard).
     *
     * <BR>Implementation note:<BR>
     * This limit should be determined in advance and returned immediately here.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that returns null,
     * (i&#46;e&#46; it doesn't (further) limit the update frequency for the Item.
     *
     * @return  A positive number, indicating the allowed Update frequency
     * (i&#46;e&#46; the resampling frequency to be applied), in Updates/sec,
     * or null to mean no frequency restriction.
     */
    public @Nullable Double getAllowedMaxItemFrequency() {
        return null;
    }

    /**
     * Called by Lightstreamer at Subscription startup if the publishing
     * {@link Mode} specified in the Subscription is {@link Mode#MERGE}
     * or {@link Mode#DISTINCT}, to ask for the maximum size allowed
     * for the buffer internally used to enqueue subsequent Update Events
     * for the Item until they can be sent to the Client.
     * If this buffer is more than 1 element deep, a short burst of Update
     * Events from the Data Adapter can be forwarded to the Client without
     * losses, though with some delay (but see also
     * {@link ItemManager#getPrefilterFrequency}).
     * <BR>
     * The buffer size is also specified in the Client Subscription Request,
     * but this method can further reduce the limit.
     * Note that if the Item has been requested with unfiltered dispatching,
     * then the buffer size is always unlimited and buffer size settings
     * are ignored.
     * Note, however, that a global protection limit for all Items can be set
     * in the Server configuration file (see &lt;max_buffer_size&gt;),
     * which also affects "unlimited" buffers.
     * 
     * <BR>Implementation note:<BR>
     * This limit should be determined in advance and returned immediately here.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that returns null,
     * (i&#46;e&#46; it doesn't (further) limit the size of the buffer for the Item.
     *
     * @return  A positive integer, indicating the allowed buffer size,
     * or null to allow a potentially unlimited buffer.
     */
    public @Nullable Integer getAllowedBufferSize() {
        return null;
    }

    /**
     * Called by Lightstreamer at Subscription startup to determine if, 
     * for this subscribed Item, the Update Events should be submitted
     * to a Selector. In that case, the method should return the needed
     * Selector, which consists of a Predicate. Then, for each Update Event
     * targeted to this Subscription, the Server should submit the Event
     * to the Predicate, to determine whether or not the Update should
     * reach this Client.
     * <BR>
     * The decisions by the Selector may be based on the Event contents,
     * the involved User, and any Selector name specified in the Client
     * Subscription Request, as indicated by
     * {@link SubscriptionInfo#getSelector()}.
     * The typical use is to allow the Client to specify custom filters
     * to be applied to the event flow for an Item, as an alternative
     * to setting up dedicated items.
     * 
     * <BR>Implementation note:<BR>
     * The needed Selector should be determined in advance and returned immediately here.
     * 
     * <BR>Implementation note:<BR>
     * The returned Predicate should be very fast,
     * as it is invoked in the Server's inner loop.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that returns null,
     * (i&#46;e&#46; it doesn't involve a Selector, which is the normal case.
     * 
     * @return  A Predicate on the Update Events, or null if no Selector is needed.
     * It receives {@link ItemEvent} instances, which provide the details
     * of the Update Events being processed.
     */
    public @Nullable Predicate<ItemEvent> getSelector() {
        return null;
    }

    /**
     * Called by Lightstreamer at Subscription startup to determine if, 
     * for this subscribed Item, the Update Events should be submitted
     * to a Customizer. In that case, the method should return the needed
     * Customizer, which consists of a Consumer. Then, for each Update Event
     * targeted to this Subscription, the Server should submit the Event
     * to the Consumer, which will have the opportunity to modify the Event
     * before it reaches the Client.
     * <BR>
     * The behavior of the Customizer may be based on the Event contents
     * and the involved User. The typical use is to personalize some fields
     * of an Item that should be different for the various users,
     * as an alternative to setting up user-related items.
     * <BR>
     * Note that if both a Selector and a Customizer are requested,
     * the Selector is invoked first and can drop an Event before
     * it can reach the Customizer.
     * 
     * <BR>Implementation note:<BR>
     * The needed Customizer should be determined in advance and returned immediately here.
     * 
     * <BR>Implementation note:<BR>
     * The returned Consumer should be very fast,
     * as it is invoked in the Server's inner loop.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that returns null,
     * (i&#46;e&#46; it doesn't involve a Customizer, which is the normal case.
     * 
     * @return  A Consumer of the Update Events, or null if no Customizer is needed.
     * It receives {@link CustomizableItemEvent} instances, which provide the details
     * of the Update Events being processed and a hook for addition, modification,
     * and removal of Field values.
     */
    public @Nullable Consumer<CustomizableItemEvent> getCustomizer() {
        return null;
    }

}
