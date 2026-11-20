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


package com.lightstreamer.adapter.common;

import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.data.DataAdapter;
import com.lightstreamer.adapter.data.ItemListener;
import com.lightstreamer.adapter.data.ItemManager;
import com.lightstreamer.adapter.metadata.MetadataAdapter;
import com.lightstreamer.adapter.metadata.SessionRequestHandler;

/**
 * Used by Lightstreamer to receive notifications about the activity state
 * of an Adapter.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter upon
 * {@link DataAdapter#setStateListener}
 * and {@link MetadataAdapter#setStateListener}
 * and always available.
 */
@ParametersAreNonnullByDefault
public interface StateListener {

    /**
     * Called by an Adapter to notify Lightstreamer that the Adapter is
     * no longer able to work correctly.
     * This instructs the Server to stop issuing requests to the Adapter
     * instance (i&#46;e&#46; either {@link MetadataAdapter} or
     * {@link DataAdapter}) and to any other objects obtained from
     * this instance, but just consider any needed request as failed.
     * On the other hand, the Server will keep obeying any invocation
     * received from the Adapter. In particular, any invocations from a
     * Data Adapter to existing {@link ItemListener}'s will be handled normally.
     */
    void disabled();

    /**
     * Called by an Adapter to notify Lightstreamer that the Adapter,
     * after invoking {@link #disabled()}, is now working normally.
     * This instructs the Server to resume issuing requests to the Adapter
     * instance (i&#46;e&#46; either {@link MetadataAdapter} or
     * {@link DataAdapter}) and to any other objects obtained from
     * this instance.
     */
    void resumed();

    /**
     * Called by an Adapter to notify Lightstreamer that the Adapter,
     * after invoking {@link #disabled()}, is now working, but after
     * restarting its internal connections to the back-end from scratch.
     * This instructs the Server to resume issuing requests to the Adapter
     * instance (i&#46;e&#46; either {@link MetadataAdapter} or
     * {@link DataAdapter}), but not to any other objects previously
     * obtained from this instance. Hence such objects should be considered
     * as dismissed by the Server, although the related notification may
     * not be received and should be considered as implicitly issued.
     * So, only newly obtained objects will receive new requests (apart
     * from possible trailing invocations related to Client Requests
     * concurrently in place, which should be refused).
     * <BR>
     * In particular, this means that<UL>
     * <LI>For a Metadata Adapter, all sessions should be considered
     * as terminated with an implicit {@link SessionRequestHandler#onAbort}
     * or {@link SessionRequestHandler#onClose} call.
     * It will only be possible to open new
     * Sessions through {@link MetadataAdapter#loginAsync}.</LI>
     * <LI>For a Data Adapter, all subscriptions associated to existing
     * {@link ItemManager} instances should be considered as terminated
     * with an implicit {@link ItemManager#unsubscribe} call.
     * In particular, further invocations
     * to existing {@link ItemListener}'s will no longer have any effect.
     * The Server will fulfill further inquiries on the Items by obtaining
     * new {@link ItemManager} instances through
     * {@link DataAdapter#getItemManager(String)}.</LI>
     * </UL>
     */
    void restarted();

    /**
     * Called by an Adapter to notify Lightstreamer of the occurrence
     * of a severe problem that can compromise future operation of the Adapter.
     * By default, Lightstreamer will react to this event by shutting down
     * and detaching the Adapter (with possible subsequent recovery);
     * but, depending on the configuration, it can also
     * react by causing the whole Server to exit, so that an external
     * recovery mechanism may come into action.
     *
     * @param e  any java.lang.Throwable object, with the description of
     * the problem.
     */
    void failed(Throwable e);

}
