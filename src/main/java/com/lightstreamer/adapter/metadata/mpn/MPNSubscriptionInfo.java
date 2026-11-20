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

/**
 * Provides the details of a Push Notifications Subscription, used with MPN-related Requests.
 * In practice, the Request of a MPN Subscription includes both the specification
 * of a Subscription to Lightstreamer in order to gather the data
 * (see {@link MPNActivationInfo}) and the description of the characteristics
 * of the Push Notifications to be sent, which is done with this class.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter, but only to be used during
 * {@link MPNActivationHandler#notifyMpnSubscriptionActivation}.
 * 
 * <BR><B>Edition Note:</B><BR>
 * Push Notifications is an optional feature,
 * available depending on Edition and License Type.
 * To know what features are enabled by your license, please see the License
 * tab of the Monitoring Dashboard (by default, available at /dashboard).
 */
@ParametersAreNonnullByDefault
public interface MPNSubscriptionInfo {

    /**
     * Provides the MPN Device of this Subscription, which determines the target
     * of the Push Notifications.
     * 
     * @return  the specification of an MPN Device.
     */
    @Nonnull MPNDeviceInfo getDevice();
    
    /**
     * Returns the descriptor of the format of the Push Notifications to be sent.
     * The descriptor may include references to subscribed Fields,
     * in which case the format of the Push Notification triggered by each Update Event
     * may depend on the current Field values.
     * For the details of the field reference syntax, see any of the Client SDKs in use. 
     * <BR>
     * The structure of the format descriptor is represented in json.
     * The interpretation depends on the platform type and it is not known to Lightstreamer Server.
     * 
     * @return  a descriptor of the push notifications format in json.
     */
    @Nonnull String getNotificationFormat();

    /**
     * Returns the optional boolean expression that triggers the delivery of push notifications.
     * In fact, when a Trigger is set, the Push Notifications are not triggered by each
     * Update Event for the subscribed Items, but at most one Push Notification
     * will be sent, related with the first Update Event for which the expression
     * returns true.
     * In fact, the Trigger expression may (and should) include references to subscribed Fields,
     * hence the value of the expression format of may depend on the current Field values.
     * For the details of the field reference syntax, see any of the Client SDKs in use. 
     * <BR>
     * The trigger expression is interpreted as Java source code
     * and should represent a Java boolean expression.
     * The Metadata Adapter is responsible for validating the source code and,
     * in case of refusal, returning an exception in
     * {@link MPNActivationHandler#notifyMpnSubscriptionActivation}.
     * Usually, only expressions that follow a simple predefined template should be allowed. 
     * 
     * @return  a trigger expression as java source code,
     * or null if a trigger is not specified in the Request.
     */
    @Nullable String getTrigger();
    
}
