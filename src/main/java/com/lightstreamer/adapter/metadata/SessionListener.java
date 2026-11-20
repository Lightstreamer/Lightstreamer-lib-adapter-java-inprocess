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
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Used by Lightstreamer to receive requests and inquiries related to a User Session.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter upon {@link SessionRequestHandler#onStart}.
 * It can be used until the end of the lifecycle of the originating {@link SessionRequestHandler}.
 */
@ParametersAreNonnullByDefault
public interface SessionListener {

    /**
     * Provides the unique ID of the related Session.
     * This ID is not directly used by the Adapters, but it is used
     * to identify the Session in Client Requests, in the Server logs,
     * and in the JMX interface. Hence, it can be needed to integrate
     * the Adapter with these channels.
     * 
     * @return  the Session ID.
     */
    @Nonnull String getSessionId();

    /**
     * Enforces the termination of the related Session.
     * If the Session is terminated, the originating Client will
     * receive a notification of the termination as specified by the
     * Client API being used, along with an appropriate cause code.
     * 
     * @return A CompletableFuture that provides the operation outcome.
     * The future may be missing if the operation could not be initiated,
     * for any reason (for instance, if the session is terminated concurrently).
     * <BR>
     * Note that any continuations requested to this CompletableFuture before
     * completion without explicitly providing an Executor will be performed
     * in the SERVER thread pool, hence they are expected to execute fast.
     */
    @Nonnull Optional<CompletableFuture<Void>> forceSessionTerminationAsync();

    /**
     * Enforces the termination of the related Session.
     * If the Session is terminated, the originating Client will
     * receive a notification of the termination as specified by the
     * Client API being used, along with the specified cause code and
     * optional custom message.
     * 
     * @param causeCode  Error code that can be used to distinguish the
     * cause of the closure. It must be a negative integer, or zero
     * to mean an unspecified problem.
     * 
     * @param causeMessage  Error message to be sent to the Client, or null.
     * 
     * @return A CompletableFuture that provides the operation outcome.
     * The future may be missing if the operation could not be initiated,
     * for any reason (for instance, if the session is terminated concurrently).
     * <BR>
     * Note that any continuations requested to this CompletableFuture before
     * completion without explicitly providing an Executor will be performed
     * in the SERVER thread pool, hence they are expected to execute fast.
     */
    @Nonnull Optional<CompletableFuture<Void>> forceSessionTerminationAsync(int causeCode, @Nullable String causeMessage);

}
