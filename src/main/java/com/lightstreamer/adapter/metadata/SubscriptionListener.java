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

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Used by Lightstreamer to receive requests and inquiries related to a Subscription.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter upon {@link SubscriptionHandler#onStart}.
 * It can be used until the end of the lifecycle of the originating {@link SubscriptionHandler}.
 */
@ParametersAreNonnullByDefault
public interface SubscriptionListener {

    /**
     * Provides a progressive index of the Subscription within its Session.
     * This ID is not directly needed by the Adapters, but it is related with
     * the support for {@link #forceUnsubscriptionAsync()}.
     * Moreover, the ID (sometimes referred to as tableIndex)
     * is used to identify the Subscription in Client Requests,
     * in the Server logs, and in the Server push protocol. Hence, it can be
     * needed to integrate the Adapter with these channels.
     * 
     * <BR>Interoperability Note:<BR>
     * The Subscription ID is not available for some Subscription Requests 
     * made by Clients based on a very old version of a Client library
     * or text protocol.
     * 
     * @return  A numeric Subscription ID.
     * 
     * @throws UnsupportedOperationException  If the information is not
     * available (see above).
     */
    @Nonnull Integer getSubId();

    /**
     * Enforces the Unsubscription of this Subscription.
     * If the Unsubscription was already performed, the call does nothing.
     * <BR>
     * The Unsubscription is usually requested by the Client, but this method
     * can override the Client intentions. In this case, the Client will just
     * receive a notification of the Unsubscription as specified by the
     * Client API being used, but with no other information as to the cause.
     * 
     * <BR>Interoperability Note:<BR>
     * The operation is also unavailable and yield an Exception for some
     * Subscription Requests made by Clients based on a very old version
     * of a Client library or text protocol (see {@link #getSubId()}). 
     * 
     * @return  A CompletableFuture that provides the operation outcome.
     * The future may be missing if the operation could not be initiated,
     * for any reason.
     * <BR>
     * Note that any continuations requested to this CompletableFuture before
     * completion without explicitly providing an Executor will be performed
     * in the Subscription's DATA (or SET (or SERVER)) thread pool,
     * hence they are expected to execute fast.
     */
    @Nonnull Optional<CompletableFuture<Void>> forceUnsubscriptionAsync();

}
