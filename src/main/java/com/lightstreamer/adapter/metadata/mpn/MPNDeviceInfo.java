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
import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.metadata.SessionRequestHandler;

/**
 * Specifies a target Device for Push Notifications, used with MPN-related Requests.
 * Note that the processing and the authorization of Push Notifications is per-Device and per-application.
 * While a physical Device is uniquely identified by the platform type and a platform dependent Device Token,
 * Lightstreamer considers the same Device used by two different applications as two different MPN Devices. 
 * Thus, an {@link MPNDeviceInfo} instance uniquely identifies both the physical Device and the application
 * for which it is being used.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter, but only to be used during
 * {@link SessionRequestHandler#notifyMpnDeviceAccess}, {@link SessionRequestHandler#notifyMpnDeviceTokenChange},
 * and {@link MPNActivationHandler#notifyMpnSubscriptionActivation}.
 * 
 * <BR><B>Edition Note:</B><BR>
 * Push Notifications is an optional feature,
 * available depending on Edition and License Type.
 * To know what features are enabled by your license, please see the License
 * tab of the Monitoring Dashboard (by default, available at /dashboard).
 */
@ParametersAreNonnullByDefault
public interface MPNDeviceInfo {

    /**
     * Provides the platform type of the Device.
     * 
     * @return  a platform type.
     */
    @Nonnull MPNPlatformType getType();

    /**
     * Provides the application ID of the application that should receive the Push Notifications.
     * The application ID is also known as the package name or bundle ID on some platforms.
     * 
     * @return  an application ID.
     */
    @Nonnull String getApplicationId();

    /**
     * Returns the Token of the Device, also known as the registration ID on some platforms.
     * 
     * @return  a Device Token.
     */
    @Nonnull String getDeviceToken();

}
