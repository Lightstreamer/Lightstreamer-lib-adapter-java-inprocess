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


package com.lightstreamer.adapter.metadata.mpn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.common.Mode;
import com.lightstreamer.adapter.data.ItemManager;
import com.lightstreamer.adapter.metadata.SubscriptionHandler;

/**
 * Provides all the information related to an Item involved in a
 * MPN Subscription.
 * For this Item, the properties and authorized service level are
 * provided, also depending on the originating Subscription Request,
 * the underlying Session and the involved User.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Adapter to the Server upon {@link MPNActivationHandler#getItems};
 * it can receive callbacks until the end of the lifecycle of the originating {@link MPNActivationHandler}.
 */
@ParametersAreNonnullByDefault
public class MPNItemConfiguration {

    private final @Nonnull String itemName;

    /**
     * To be used to initialize the object that should provide authorized properties
     * for an Item involved in an authorized MPN Subscription. The Item name is provided.
     * 
     * @param itemName  The name of the Item. See {@link SubscriptionHandler#getItems}).
     */
    public MPNItemConfiguration(String itemName) {
        this.itemName = itemName;
    }

    /**
     * Called by Lightstreamer at Subscription startup.
     * Provides the name of the Item to be subscribed to the Data Adapter
     * associated with the MPN Subscription.
     * 
     * @return  An Item name that should be known to the Data Adapter.
     */
    public final @Nonnull String getItemName() {
        return itemName;
    }

    /**
     * Called by Lightstreamer at Subscription startup.
     * Provides the maximum frequency of Push Notifications to be allowed
     * for the Item.
     * In practice, since Push Notifications are triggered by Update Events,
     * in case of an incoming Update Event frequency from the
     * Data Adapter that is greater than the specified value, the Server will
     * resample the flow down to the specified frequency (but see also
     * {@link ItemManager#getPrefilterFrequency}). 
     * An unlimited frequency can also be specified, in which case no
     * resampling will be done.
     * Such resampling is applied in different ways depending on the
     * publishing {@link Mode}.
     * <BR>
     * The maximum frequency is also specified in the Client MPN Subscription
     * Request, but this method can further restrict the limit.
     * Moreover, another global limit for all Items can be set in the
     * MPN notifier configuration file.
     * In general, for Push Notifications, a low frequency is recommended.
     * 
     * <BR><B>Edition Note:</B><BR>
     * A further global frequency limit could also be
     * imposed by the Server, depending on Edition and License Type.  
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
     * Called by Lightstreamer at Subscription startup.
     * Provides the maximum size allowed
     * for the buffer internally used to enqueue subsequent Update Events
     * for the Item until they can be sent as Push Notifications.
     * If this buffer is more than 1 element deep, a short burst of Update
     * Events from the Data Adapter can be sent without losses.
     * <BR>
     * The buffer size is also specified in the Client Subscription Request,
     * but this method can further reduce the limit.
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

}
