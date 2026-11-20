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

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.common.Mode;
import com.lightstreamer.adapter.metadata.SessionRequestHandler;

/**
 * Provides the details of a Client Request to perform a MPN Subscription.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter upon {@link SessionRequestHandler#newMpnActivation};
 * it can be used until the end of the lifecycle of the returned {@link MPNActivationHandler}.
 */
@ParametersAreNonnullByDefault
public interface MPNActivationInfo {

    /**
     * Provides the Item names specified in the Request.
     * These names are meant as references to the Items to be subscribed to;
     * in fact, the actual names of the subscribed Items can be different,
     * as determined by {@link MPNActivationHandler#getItems()}.
     * 
     * @return  A list of Item names.
     */
    @Nonnull List<String> getItemRefs();

    /**
     * Provides the Data Adapter reference specified in the Request.
     * In fact, in a single MPN Subscription Request, all the involved Items
     * must be supplied by the same Data Adapter, which must be included
     * in the Adapter Set associated to the current Session, which
     * will be associated with the MPN Subscription.
     * The specified name should refer to a Data Adapter included in the
     * Adapter Set, but the real Data Adapter name can be different,
     * as determined by {@link MPNActivationHandler#getDataAdapter()}.
     * 
     * @return  A name which refers to a Data Adapter.
     */
    @Nonnull String getDataAdapterRef();

    /**
     * Provides the Field names specified in the Request.
     * These names are meant as references to the Fields requested for the Updates;
     * in fact, the actual names of the subscribed Fields can be different,
     * as determined by {@link MPNActivationHandler#getFields()}.
     * 
     * @return  A list of Field names.
     */
    @Nonnull List<String> getFieldRefs();

    /**
     * Provides the publishing {@link Mode} specified in the Request.
     * In fact, in a single MPN Subscription Request, all the involved Items
     * must be supplied with the same publishing Mode.
     * However, the compatibility of the requested Mode with
     * MPN Subscription is checked by the Server in advance,
     * and the availability of the requested Mode for the
     * various Items will be checked by the Server once the requested
     * Items are determined.
     * 
     * @return  A publishing Mode.
     */
    @Nonnull Mode getMode();

}
