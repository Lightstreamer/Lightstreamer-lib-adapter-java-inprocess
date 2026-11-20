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
 * Provides the details of an MPN Subscription to be reactivated
 * because of the modification of some properties.
 * Note that none of the details provided here could be changed
 * by the modification Request. These details are only used
 * to determine the MPN Subscription to be reactivated.
 * <BR>
 * Note that the Adapter Set associated to the MPN Subscription was determined
 * upon the initial activation, which may have occurred in a Session different
 * from the current one; in this case it is required that the current Adapter Set
 * is the same.
 * This condition has already been validated by the Server, but only based
 * on the Adapter Set name.
 * In fact, consider that even the current Server process instance may be
 * different from the one in which the initial activation occurred; hence both
 * the Adapter Set installation and the Metadata Adapter code may be different.
 * Obviously, this should be prevented. But, since changes to the Adapter Set
 * are possible, the system administrator should ensure that such changes
 * don't affect the interpretation of the details of MPN Subscription Requests.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter upon {@link SessionRequestHandler#newMpnReactivation};
 * it can be used until the end of the lifecycle of the returned {@link MPNActivationHandler}.
 */
@ParametersAreNonnullByDefault
public interface MPNReactivationInfo {

    /**
     * Provides the names of the Items involved in the MPN Subscription.
     * 
     * @return  A List of Item names.
     */
    @Nonnull List<String> getItemNames();

    /**
     * Provides the Data Adapter involved in the MPN Subscription.
     * In fact, in a single MPN Subscription Request, all the involved Items
     * must be supplied by the same Data Adapter, which must be included
     * in the Adapter Set associated to the Subscription.
     * 
     * @return  The name of a Data Adapter.
     */
    @Nonnull String getDataAdapter();

    /**
     * Provides the names of the Fields involved in the MPN Subscription.
     * 
     * @return  A List of Field names.
     */
    @Nonnull List<String> getFields();

    /**
     * Provides the publishing {@link Mode} involved in the MPN Subscription.
     * In fact, in a single MPN Subscription Request, all the involved Items
     * must be supplied with the same publishing Mode.
     * 
     * @return  A publishing Mode.
     */
    @Nonnull Mode getMode();

}
