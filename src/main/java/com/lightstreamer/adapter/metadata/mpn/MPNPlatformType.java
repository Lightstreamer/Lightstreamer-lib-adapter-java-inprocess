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

/**
 * Identifies the Push Notification platform types, used with MPN-related Requests.
 * 
 * <BR><B>Edition Note:</B><BR>
 * Push Notifications is an optional feature,
 * available depending on Edition and License Type.
 * To know what features are enabled by your license, please see the License
 * tab of the Monitoring Dashboard (by default, available at /dashboard).
 */
public enum MPNPlatformType {

    /**
     * Refers to Push Notifications for Apple platforms, such as iOS, macOS and tvOS.
     * The back-end service for Apple platforms is APNs ("Apple Push Notification service").
     * Apple, iOS, macOS and tvOS are registered trademarks of Apple, Inc. 
     */
    APPLE,

    /**
     * Refers to Push Notifications for Google platforms, such as Android and Chrome.
     * The back-end service for Google platforms is FCM ("Firebase Cloud Messaging").
     * Google, Android and Chrome are registered trademarks of Google Inc.
     */
    GOOGLE

}
