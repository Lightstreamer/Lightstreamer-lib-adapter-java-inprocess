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

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.common.Mode;

/**
 * Provides all the details of a Client Request to perform a Subscription.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter upon {@link SessionRequestHandler#newSubscription};
 * it can be used until the end of the lifecycle of the returned {@link SubscriptionHandler}.
 */
@ParametersAreNonnullByDefault
public interface SubscriptionInfo {

    /**
     * Provides the Item names specified in the Request.
     * These names are meant as references to the Items to be subscribed to;
     * in fact, the actual names of the subscribed Items can be different,
     * as determined by {@link SubscriptionHandler#getItems()}.
     * 
     * @return  A list of Item names.
     */
    @Nonnull List<String> getItemRefs();

    /**
     * Provides the Data Adapter reference specified in the Request.
     * In fact, in a single Subscription Request, all the involved Items
     * must be supplied by the same Data Adapter, which must be included
     * in the Adapter Set associated to the current Session.
     * The specified name should refer to a Data Adapter included in the
     * Adapter Set, but the real Data Adapter name can be different,
     * as determined by {@link SubscriptionHandler#getDataAdapter()}.
     * 
     * @return  A name which refers to a Data Adapter.
     */
    @Nonnull String getDataAdapterRef();

    /**
     * Provides the Field names specified in the Request.
     * These names are meant as references to the Fields requested for the Updates;
     * in fact, the actual names of the subscribed Fields can be different,
     * as determined by {@link SubscriptionHandler#getFields()}.
     * 
     * @return  A list of Field names.
     */
    @Nonnull List<String> getFieldRefs();

    /**
     * Provides the publishing {@link Mode} specified in the Request.
     * In fact, in a single Subscription Request, all the involved Items
     * must be supplied with the same publishing Mode.
     * The availability of the requested Mode for the
     * various Items will be checked by the Server once the requested
     * Items are determined, but in some cases, a User may also not be
     * allowed to get data in a specific Mode.
     * 
     * @return  A publishing Mode.
     */
    @Nonnull Mode getMode();

    /**
     * Provides the optional Selector specified in the Request.
     * In fact, a Subscription Request can be completed by specifying
     * a filter that should be applied to the Updates for all the
     * involved Items, so that only Updates with some characteristics
     * (for instance a specific value for some Field) are sent.
     * <BR>
     * The specification of the filter is not supported by Lightstreamer,
     * hence the Selector consists on its name, which interpretation should
     * be agreed between the Client application and the Metadata Adapter.
     * The actual filtering will be a responsibility of the
     * {@link SubscribedItemConfiguration} objects associated with the
     * subscribed Items.
     * 
     * @return  The name of a Selector, or null if no selector
     * was specified in the request (the normal case).
     */
    @Nullable String getSelector();

}
