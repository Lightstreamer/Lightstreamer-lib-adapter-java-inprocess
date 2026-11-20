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


package com.lightstreamer.adapter.data;

import java.util.concurrent.CompletionStage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.common.Mode;

/**
 * Handles all the requests related to a specific Item to be subscribed to.
 * This includes Subscription/Unsubscription requests and other related inquiries.
 * <BR>
 * Lightstreamer ensures that calls to {@link #subscribe} and
 * {@link #unsubscribe} will be interleaved, without redundant calls,
 * except that, whenever {@link #subscribe} completes with an exception,
 * no corresponding {@link #unsubscribe} call is issued.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Adapter to the Server upon {@link DataAdapter#getItemManager};
 * it can receive callbacks, but only until {@link #dispose} is called.
 */
@ParametersAreNonnullByDefault
public interface ItemManager {

    /**
     * Called by Lightstreamer only after {@link #getSupportedMode}
     * has returned {@link Mode#DISTINCT} Mode, to ask for the maximum
     * allowed length for a Snapshot of this Item.
     * In fact, in this publishing Mode, the Snapshot for an Item
     * is made by the last Events received for the Item and the Client can
     * specify how many Events it would like to receive. Thus, the Server
     * must always keep a buffer with some of the last Events received
     * for the Item and the length of the buffer is limited by the value
     * returned by this method.
     * <BR>
     * The size specified should be greater than any Snapshot length allowed
     * to the different Users for the Item by the Metadata Adapter.
     * However, the maximum Snapshot length cannot be set as unlimited.
     * Note that the Server can pose a further safety limit.
     * 
     * <BR>Implementation note:<BR>
     * This limit should be determined in advance and returned immediately here.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that returns null,
     * (i&#46;e&#46; it delegates snapshot length limits to the Server.
     *
     * @return  A non-negative integer representing the maximum allowed length
     * for the Snapshot (possibly zero, to mean that no Snapshot information
     * should be kept), or null to resort to a Server default.
     * 
     */
    default @Nullable Integer getDistinctSnapshotLength() {
        return null;
    }

    /**
     * Called by Lightstreamer only after {@link #getSupportedMode}
     * has returned {@link Mode#MERGE} or {@link Mode#DISTINCT},
     * to determine if a frequency resampling on the Update Events
     * should be performed. In practice, if a value is returned,
     * it should be the minimum Update Event frequency
     * that ensures that all subscribers of this Item can be fed with an adequate
     * amount of information. Hence, in case of an incoming Update Event
     * frequency from the Data Adapter that is greater than the specified value,
     * the Server may prefilter the Events flow, by resampling it down
     * to the specified frequency, before feeding the ItemEventBuffers.
     * Such prefiltering applies only to Client subscriptions
     * for publishing Mode of either {@link Mode#MERGE}
     * or {@link Mode#DISTINCT} (whichever is supported for the item),
     * not for {@link Mode#RAW} mode subscriptions.
     * <BR>
     * The frequency set should be greater than the Update Event frequencies
     * allowed to the different Users for the Item by the Metadata Adapter.
     * Moreover, because this
     * resampling is made without buffers, the frequency set should be far
     * greater than the Update Event frequencies allowed for the Item, in case
     * buffering of Event bursts is desired.
     * By not specifying any frequency, no resampling will be done.
     * Note that if a frequency is specified and the Item is subscribed to
     * by a Client by requesting unfiltered dispatching, then the Request
     * will be refused by the Server.
     * <BR>
     * This feature is just for ItemEventBuffers protection against Items with
     * a very fast flow on the supplier Data Adapter and a very slow flow allowed
     * to the Clients. However, if this is the case, but there are also Clients that need
     * a fast or unfiltered flow for the Item, then the use of two differently
     * named Items that receive the same flow from the Data Adapter, such that
     * one can be prefiltered and the other not, is suggested.
     *
     * <BR>Implementation note:<BR>
     * This limit should be determined in advance and returned immediately here.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that returns null,
     * (i&#46;e&#46; it doesn't impose a preliminary resampling frequency for the Item.
     *
     * @return  A positive number, representing the minimum Update Event frequency
     * that must be processed without loss of information
     * (i&#46;e&#46; the resampling frequency to be applied), in Events/sec,
     * or null to indicate that incoming Update Events must not be prefiltered.
     */
    default @Nullable Double getPrefilterFrequency() {
        return null;
    }

    /**
     * Called by Lightstreamer to determine the publishing {@link Mode}'s
     * supported for the Item. Actually, all Items support {@link Mode#RAW}
     * Mode, but, in addition, at most one among {@link Mode#MERGE},
     * {@link Mode#DISTINCT}, and {@link Mode#COMMAND} Modes can also
     * be supported by each Item. This publishing Mode also determines
     * how the Server interprets the Snapshot and subsequent real-time
     * Updates received from the Data Adapter.
     * <BR>
     * Only Client Subscriptions for either the supported publishing Mode
     * or {@link Mode#RAW} Mode will be accepted by the Server for this Item.
     *
     * <BR>Implementation note:<BR>
     * The Item publishing Mode should be known in advance
     * and returned immediately here.
     *
     * @return  One among {@link Mode#MERGE}, {@link Mode#DISTINCT},
     * and {@link Mode#COMMAND}, or null to only support {@link Mode#RAW}.
     */
    @Nullable Mode getSupportedMode();

    /**
     * Called by Lightstreamer to request data for this Item. If the
     * request succeeds, the Data Adapter can start sending Update Events
     * to the supplied listener. Before sending the Updates,
     * the Data Adapter may optionally send one or more Update Events
     * to supply the current Snapshot.
     * <BR>
     * The general rule to be followed for Event dispatching is:
     * <PRE>
     *      if isSnapshotAvailable == true
     *           SNAP* [EOS] UPD*
     *      else
     *           UPD*</PRE>
     * where:
     * <UL>
     * <LI>SNAP represents an {@link ItemListener#snapshot} call</LI>
     * <LI>EOS represents an {@link ItemListener#endOfSnapshot} call</LI>
     * <LI>UPD represents an {@link ItemListener#update} call;
     * in this case, the special {@link ItemListener#clearSnapshot} call
     * can also be issued.</LI>
     * </UL>
     * The composition of the Snapshot depends on the Item {@link Mode}.
     * In particular, for {@link Mode#MERGE} Mode, the Snapshot
     * consists of one Event and the first part of the rule becomes:
     * <PRE>
     *           [SNAP] [EOS] UPD*</PRE>
     * where a missing Snapshot is considered as an empty Snapshot.
     * <BR>
     * If an Item can be requested only in {@link Mode#RAW} Mode,
     * (i&#46;e&#46; {@link #getSupportedMode} returns null)
     * then {@link #isSnapshotAvailable} should always return false;
     * anyway, when an Item is requested in {@link Mode#RAW} Mode,
     * any Snapshot is ignored.
     * <BR>
     * Note that calling {@link ItemListener#endOfSnapshot} is not mandatory;
     * however, not calling it in {@link Mode#DISTINCT} or {@link Mode#COMMAND}
     * Mode may cause the Server to keep the Snapshot and forward it
     * to the Clients only after the first real-time Event has been received.
     * The same happens for {@link Mode#MERGE} Mode if neither the Snapshot
     * nor the {@link ItemListener#endOfSnapshot} call are supplied.
     * On the other hand, if {@link #isSnapshotAvailable} returns false,
     * the Clients will be immediately informed that the Snapshot is empty.
     * <BR>
     * Unexpected Snapshot Events are converted to real-time Events
     * (but for {@link Mode#RAW} Mode, where they are ignored);
     * unexpected {@link ItemListener#endOfSnapshot} calls are ignored.
     * <BR>
     * Moreover, there is the opportunity to notify when the update flow
     * is temporarily unavailable, through {@link ItemListener#notifyStale}
     * and {@link ItemListener#notifyResume}. These methods can be invoked
     * freely (see their documentation for details on their interpretation),
     * even before the Snapshot, but they are not supported, and are ignored,
     * if invoked as long as the Snapshot is being sent.
     * In fact, it is assumed that the Snapshot is always collected
     * from the back-end beforehand, then sent atomically.
     * <BR>
     * In other words, Stale and Resume notifications are ignored between
     * the first Snapshot Event and either the {@link ItemListener#endOfSnapshot}
     * call or, if missing, the first real-time Update Event.
     * This doesn't apply to {@link Mode#MERGE} Mode, where the Snapshot
     * consists of a single Event and the optional subsequent invocation
     * of {@link ItemListener#endOfSnapshot} is redundant.
     * <BR>
     * Note that, when the Snapshot starts, the Item can be in Stale state.
     * In this case, the whole Snapshot is considered as collected while
     * in Stale state, hence possibly incomplete.
     * 
     * <BR>Implementation note:<BR>
     * Should be non-blocking and behave asynchronously.
     * Synchronous throw of exceptions is available, but mainly for ease of documentation. 
     * However, the Server will still wait for the outcome in the DATA (or SET (or SERVER)) thread pool.
     *
     * @param itemListener  The listener that will handle the Item Events.
     * 
     * @return A CompletionStage that provides the request outcome.
     * In case of errors, the CompletionStage should use one of the exceptions shown below.
     * 
     * @throws SubscriptionException  If the Subscription failed.
     * A failed Subscription is not notified to the Clients; it just causes
     * the Clients not to receive data. Upon a failed Subscription, the
     * related {@link #unsubscribe} call will not be issued.
     */
    @Nonnull CompletionStage<Void> subscribe(ItemListener itemListener)
        throws SubscriptionException;

    /**
     * Called by Lightstreamer prior to any Subscriptions,
     * to determine if the Data Adapter, after a Subscription for this Item,
     * will send some Snapshot Events before sending the real-time Updates.
     * An Item Snapshot can be represented by zero, one or more Events,
     * also depending on the Item {@link Mode}. 
     * The decision whether to supply or not to supply Snapshot information
     * is entirely up to the Data Adapter.
     * 
     * <BR>Implementation note:<BR>
     * The availability of the Snapshot should be determined in advance and
     * returned immediately here. If the Snapshot is expected, but then cannot
     * be obtained at Subscription time, then it can only be considered as empty.
     *
     * @return  true iif Snapshot information will be sent for this Item before
     * the real-time Updates.
     */
    boolean isSnapshotAvailable();

    /**
     * Called by Lightstreamer to end a previous request of data for
     * this Item. After the call has returned, the {@link ItemListener}
     * supplied to {@link #subscribe} is no longer active and any further
     * invocations will be ignored.
     * 
     * <BR>Implementation note:<BR>
     * Should be non-blocking and behave asynchronously.
     * Synchronous throw of exceptions is available, but mainly for ease of documentation. 
     * However, the Server will still wait for the outcome in the DATA (or SET (or SERVER)) thread pool.
     * Note that until this method has notified completion, further Subscriptions
     * of this Item may be delayed.
     *
     * @return A CompletionStage that provides the request outcome.
     * In case of errors, the CompletionStage should use one of the exceptions shown below.
     * 
     * @throws SubscriptionException  If the Unsubscription failed.
     * This does not prevent further requests to {@link #subscribe}, if needed.
     */
    @Nonnull CompletionStage<Void> unsubscribe()
        throws SubscriptionException;

    /**
     * Called by Lightstreamer to notify that this object will no longer be used.
     * After this, a new invocation of {@link DataAdapter#getItemManager(String)}
     * for the same Item will be possible.
     * This method is never invoked while a subscription is active.
     * 
     * <BR>Implementation note:<BR>
     * Should be fast.
     * Anyway, the Server invokes the method in the DATA (or SET (or SERVER)) thread pool.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing. It should be
     * overridden if the object creation involved any side effects to be reverted.
     */
    default void dispose() {
        // do nothing
    }

}
