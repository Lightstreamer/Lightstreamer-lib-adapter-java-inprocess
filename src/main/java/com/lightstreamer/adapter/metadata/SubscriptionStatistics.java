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

import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.common.Mode;
import com.lightstreamer.adapter.data.ItemListener;

/**
 * Provides activity statistics for a single subscribed Item.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter upon {@link SubscriptionHandler#onClose} and always available.
 */
@ParametersAreNonnullByDefault
public interface SubscriptionStatistics {

    /**
     * Returns the number of real-time Updates sent to the Client since the beginning of a Subscription.
     * Events that are part of the initial Snapshot are not included in the count.
     * 
     * @return  The number of real-time Updates sent.
     */
    long getTotRealTime();

    /**
     * Returns the number of real-time Updates that had to be sent the Client,
     * but weren't, since the beginning of a Subscription.
     * This is only possible in case of buffer restrictions posed for safety purpose.
     * Such dropping of Events is also notified to the Client.
     * <BR>
     * This applies to Items subscribed to in {@link Mode#RAW} Mode,
     * or in any other {@link Mode} with unfiltered dispatching specified.
     * This also applies to Items subscribed to in {@link Mode#COMMAND} Mode
     * with filtered dispatching, restricted to {@link ItemListener#ADD_COMMAND}
     * and {@link ItemListener#DELETE_COMMAND} Events only
     * (note that those Events can also be filtered through matching).
     * 
     * @return  The number of Updates lost.
     */
    long getTotLost();

    /**
     * Returns the number of real-time Updates that were not sent to the Client, but filtered out
     * according to the filtering rules, since the beginning of a Subscription.
     * <BR>
     * Events can be filtered only if this is allowed by the Item
     * Subscription {@link Mode}; in that case, no information on the current
     * State of the Item is lost and the Client is not notified of the filtering.
     * Events lost as specified for {@link #getTotLost()} are not
     * considered as filtered.
     * Events discarded because of the application of a "Selector" are
     * also included in this count, regardless of the Subscription Mode.
     * 
     * @return  The number of Updates filtered out.
     */
    long getTotFiltered();

}
