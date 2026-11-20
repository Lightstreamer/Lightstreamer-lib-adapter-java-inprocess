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

/**
 * Provides all the authorized properties of a Client MPN Subscription
 * and allows for authorization of the related Push Notifications.
 * This class is similar to {@link MPNActivationHandler}, but it is used
 * for reactivation of an existing MPN Subscription.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Adapter to the Server upon {@link SessionRequestHandler#newMpnReactivation};
 * it can receive callbacks, but only until {@link #dispose} is called.
 */
@ParametersAreNonnullByDefault
public abstract class MPNReactivationHandler {

    private final @Nonnull MPNReactivationInfo reactivationInfo;

    /**
     * To be used to initialize the object that should provide authorized properties
     * for an authorized reactivation of a MPN Subscription.
     * The current Subscription details are provided.
     * 
     * @param reactivationInfo  The information about the MPN Subscription.
     * It should be the same object submitted for MPN Subscription
     * reactivation authorization
     * (see {@link SessionRequestHandler#newMpnReactivation}).
     */
    public MPNReactivationHandler(MPNReactivationInfo reactivationInfo) {
        this.reactivationInfo = reactivationInfo;
    }

    /**
     * Available to implementation subclasses to access the 
     * information about the related MPN Subscription.
     * 
     * @return  The information about the current MPN Subscription.
     */
    protected final @Nonnull MPNReactivationInfo getReactivationInfo() {
        return reactivationInfo;
    }

    /**
     * Invoked by Lightstreamer on MPN Subscription reactivation.
     * Provides updated properties and authorized service level
     * for the Items involved in the MPN Subscription through a
     * {@link MPNItemConfiguration} instance.
     * 
     * <BR>Implementation note:<BR>
     * Should be fast. If needed,
     * the Item attributes should be determined in advance,
     * upon the object construction, and returned immediately here.
     *
     * <BR>Implementation note:<BR>
     * The method has a default implementation that, for each Item,
     * returns a {@link MPNItemConfiguration} object with default attributes.
     * 
     * @return  A list of {@link MPNItemConfiguration} objects, each of which
     * corresponds to a subscribed Item. The list must have one element
     * for each Item in the Subscription, each one with the corresponding name.
     */
    public @Nonnull List<MPNItemConfiguration> getItems() {
        List<String> itemNames = reactivationInfo.getItemNames();
        return itemNames.stream().map(MPNItemConfiguration::new).collect(Collectors.toList());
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
