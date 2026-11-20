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
import java.util.concurrent.CompletionStage;
import java.util.stream.Collectors;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.metadata.CreditsException;
import com.lightstreamer.adapter.metadata.SessionRequestHandler;
import com.lightstreamer.adapter.metadata.SubscriptionHandler;

/**
 * Provides all the authorized properties of a Client MPN Subscription
 * and allows for authorization of the related Push Notifications.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Adapter to the Server upon {@link SessionRequestHandler#newMpnActivation};
 * it can receive callbacks, but only until {@link #dispose} is called.
 */
@ParametersAreNonnullByDefault
public abstract class MPNActivationHandler {

    private final @Nonnull MPNActivationInfo activationInfo;

    /**
     * To be used to initialize the object that should provide authorized properties
     * for an authorized MPN Subscription. The Subscription Request details are provided.
     * 
     * @param activationInfo  The information about the Client MPN Subscription Request.
     * It should be the same object submitted for MPN Subscription authorization
     * (see {@link SessionRequestHandler#newMpnActivation}).
     */
    public MPNActivationHandler(MPNActivationInfo activationInfo) {
        this.activationInfo = activationInfo;
    }

    /**
     * Available to implementation subclasses to access the 
     * information about the related Client MPN Subscription Request.
     * 
     * @return  The information about the Client MPN Subscription Request.
     */
    protected final @Nonnull MPNActivationInfo getActivationInfo() {
        return activationInfo;
    }

    /**
     * Invoked by Lightstreamer on MPN Subscription startup.
     * Provides the Items involved in the MPN Subscription.
     * For each Item, the properties and authorized service level are
     * provided through a {@link MPNItemConfiguration} instance.
     * Refer to {@link SubscriptionHandler#getItems}) for details.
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
     * then, for each of them, returns a {@link MPNItemConfiguration}
     * object with default attributes.
     * 
     * @return  A list of {@link MPNItemConfiguration} objects, each of which
     * corresponds to an Item being subscribed to. The list must have the same
     * number of elements as the number of Item names in the Client Request.
     */
    public @Nonnull List<MPNItemConfiguration> getItems() {
        List<String> itemNames = activationInfo.getItemRefs();
        return itemNames.stream().map(MPNItemConfiguration::new).collect(Collectors.toList());
    }

    /**
     * Invoked by Lightstreamer on MPN Subscription startup.
     * Provides the name of the Data Adapter involved in the Client
     * MPN Subscription Request.
     * Refer to {@link SubscriptionHandler#getDataAdapter}) for details.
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
        return activationInfo.getDataAdapterRef();
    }

    /**
     * Invoked by Lightstreamer on MPN Subscription startup.
     * Provides the names of the Fields involved in the MPN Subscription.
     * Upon the first submission of the MPN Subscription
     * Refer to {@link SubscriptionHandler#getFields}) for details.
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
        return activationInfo.getFieldRefs();
    }

    /**
     * Called by Lightstreamer to check that a User is enabled 
     * to activate a Push Notification Subscription on the supplied MPN Device.
     * If the check succeeds, this also notifies the Metadata Adapter that
     * Push Notifications are being activated.
     * <BR>
     * Take particular precautions when authorizing Subscriptions,
     * if possible check for validity the trigger expression reported
     * by {@link MPNSubscriptionInfo#getTrigger}, as it may contain maliciously 
     * crafted code. The MPN notifiers configuration file contains a first-line 
     * validation mechanism based on regular expressions that may also be used 
     * for this purpose.
     * <BR>
     * Note that Subscriptions for Push Notifications are not associated
     * to User Sessions, although their authorization is requested within
     * a User Session. Hence they may last also after the termination of the
     * current Session, until a deactivation is requested within this
     * or a different Session opened by the same User.
     * Currently MPN Subscription deactivation does not require
     * authorization by the Metadata Adapter.
     *  
     * <BR>Implementation note:<BR>
     * Should be non-blocking and behave asynchronously.
     * Synchronous throw of exceptions is available, but mainly for ease of documentation. 
     * However, the Server will still wait for the outcome in the Adapter Set's MPN REQUESTS
     * (or SET (or SERVER)) thread pool.
     * 
     * <BR><B>Edition Note:</B><BR>
     * Push Notifications is an optional feature, available
     * depending on Edition and License Type.
     * To know what features are enabled by your license, please see the License
     * tab of the Monitoring Dashboard (by default, available at /dashboard).
     * 
     * @param mpnSubscription  An {@link MPNSubscriptionInfo} instance, containing the
     * details of a Push Notification Subscription to be activated.
     * 
     * @return  A CompletionStage that provides the confirmation of the
     * authorization to Push Notifications for this Subscription.
     * In case of errors, the CompletionStage should use one of the exceptions shown below.
     * 
     * @throws CreditsException  if the User is not allowed to activate the
     * specified Push Notification.
     * 
     * @throws MPNDataException if something is wrong in the parameters,
     * such as inconsistent information about a Device or an unexpected Trigger.
     */
    public abstract @Nonnull CompletionStage<Void> notifyMpnSubscriptionActivation(MPNSubscriptionInfo mpnSubscription)
            throws CreditsException, MPNDataException;

    /**
     * Called by Lightstreamer to notify that this object will no longer be used.
     * 
     * <BR>Implementation note:<BR>
     * Must be fast.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing. It should be
     * overridden if the object creation involved any side effects to be reverted.
     */
    public void dispose() {
        // do nothing
    }

}
