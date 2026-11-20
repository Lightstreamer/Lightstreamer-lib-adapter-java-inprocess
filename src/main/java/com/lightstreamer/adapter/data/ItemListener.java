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

import java.time.Instant;
import java.util.Map;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.common.Mode;
import com.lightstreamer.adapter.common.StateListener;

/**
 * Used by Lightstreamer to receive the Updates and other kinds
 * of Events related with a subscribed Item.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter upon a {@link ItemManager#subscribe}
 * invocation. It can be used until {@link ItemManager#unsubscribe} is called;
 * after that, further calls of this listener are still allowed and will be
 * just discarded.

 * <BR>Lifecycle note:<BR>
 * When an object has been sent to the listener through an Event,
 * the object instance is totally owned by Lightstreamer,
 * which may hold it for some time after the listener call has returned.
 * For this reason, the Event object should not be used anymore by the Data
 * Adapter. Only provided that exactly the same Event contents were to be
 * passed multiple times to this listener (or another listener instance),
 * then passing the same Event object instance repeatedly would be allowed.
 */
@ParametersAreNonnullByDefault
public interface ItemListener {

    /**
     * Called by a Data Adapter to send to Lightstreamer Field "diff"
     * support information in relation to an Item.
     * In fact, the Server supports several algorithms that can be used
     * to compute the difference between a Field value and its previous
     * version, in order to send this difference to the Client,
     * for "delta delivery" purposes.
     * The applicability of an algorithm depends on the capability
     * of the Client, the suitability of the values, and the throughput
     * efficiency achieved, which also depends on the involved values.
     * Hence, the Server may try multiple algorithms, until a satisfactory
     * difference is found.
     * <BR>
     * The Server should decide which algorithms to try on a value and
     * in which order, based on some configuration. However, with this method,
     * it is possible to enforce such order, specifically for this Item
     * and on a Field-by-Field basis. The available algorithms are specified
     * in the {@link DiffAlgorithm} enumeration class.
     * <BR>
     * The declared "diff" order is a static property of Fields, hence
     * it cannot change throughout all the duration of the Subscription.
     * For this reason, this method should be invoked before any Update
     * Event, including Snapshot ones, is sent.
     * However, since the available Fields may not be fully predetermined
     * and new Fields may be added at any time, it is possible to invoke
     * this method multiple times, interspersed with Update Events, with
     * a cumulative behavior.
     * <BR>
     * As a consequence, any attempt to declare the "diff" order of a
     * Field for which it has been already specified will be ignored.
     * Moreover, if a Field is used in an Update,
     * or even a Snapshot, before sending any "diff"
     * subsequent specification of a "diff" order for that Field will be ignored.
     * <BR>
     * By specifying "diff" algorithms consistent with the expected values,
     * a significant outbound bandwidth reduction can be achieved.
     * On the other hand, if unsuitable values are sent
     * (for instance, strings that are not valid JSON representations for
     * a Field with the {@link DiffAlgorithm#JSONPATCH} algorithm specified),
     * a significant computational overhead with no useful effect may be added.
     *
     * @param algorithmsMap  A java.util.Map instance, in which Field names are
     * associated to ordered arrays of "diff" algorithms. Omitted Fields
     * will add no information. On the other hand, an empty array
     * can be supplied to mean that no "diff" algorithm is admitted for a Field.
     */
    void declareFieldDiffOrder(Map<String, DiffAlgorithm[]> algorithmsMap);

    /**
     * Called by a Data Adapter to send to Lightstreamer an Event for an Item
     * which carries the Item's Snapshot.
     * The Snapshot should be sent right after Subscription and may consist
     * of zero, one, or multiple Snapshot Events, in a way that depends
     * on the Item Subscription {@link Mode}, as determined by
     * {@link ItemManager#getSupportedMode}.
     * More precisely:<ul>
     * <li>for Items in {@link Mode#MERGE} Mode, a single Snapshot Event
     * should be sent, to carry the current State of the Items. The Event
     * can be omitted, to mean that no Field is present;</li>
     * <li>for Items in {@link Mode#COMMAND} Mode, a Snapshot Event for each
     * current Key should be sent, to carry the Field values related to the Key;
     * each Event should include the {@link #KEY_FIELD} Field valued with
     * the Key and the {@link #COMMAND_FIELD} Field valued with
     * {@link #ADD_COMMAND};</li>
     * <li>for Items in {@link Mode#DISTINCT} Mode, an ordered sequence
     * of Snapshot Events can be sent, to carry the recent history of the States
     * of the Item;</li>
     * <li>for Items which only support {@link Mode#RAW} Mode, the method
     * should not be invoked at all.</li>
     * </ul>
     * Note that an empty sequence of Snapshot Events is always allowed.
     * These Update Events carry values already determined before Subscription
     * time. After them, only real-time Updates should be sent.
     * <BR>
     * Since the Snapshot Events carry values already determined at time of
     * subscription, the actual time of occurrence of each Event can also be
     * specified. Providing this information is optional. In fact, this
     * information is currently not sent to the clients. If supplied, it can
     * be useful for logging purpose.
     * However, if the MPN Module is used, providing this information is
     * recommended for Items involved in MPN activation requests, as it can be
     * leveraged to cope with update gaps caused by transfers of the Item
     * notification handling within a cluster of Server instances.
     * <BR>
     * Note that, in case {@link ItemManager#isSnapshotAvailable}
     * returned false, this method should not be called. 
     * On the other hand, if {@link ItemManager#isSnapshotAvailable}
     * returned true and a real-time Update is sent without sending any
     * Snapshot Event first, an empty Snapshot will be inferred.
     * See {@link ItemManager#subscribe} for details on the Event sequence.
     *
     * @param event  A java.util.Map instance, in which Field names are
     * associated to Field values. A null Field value is tolerated,
     * but this just means that the Field does not exist.
     * @param eventTime  Optional: the time of occurrence of the Event, or null.
     * For Items in {@link Mode#MERGE} or {@link Mode#COMMAND} Mode, it should be
     * the time of the latest field value change. The time is considered as is
     * only if it is in the past with respect to JVM time; otherwise a clock
     * misalignment is assumed..
     */
    void snapshot(Map<String, /*@Nullable*/ String> event, @Nullable Instant eventTime);

    /**
     * Called by a Data Adapter to signal to Lightstreamer that no more
     * Snapshot Events are expected.
     * This call is optional, because the Snapshot completion can also be
     * inferred from the reception of the first {@link #update} call.
     * However, this call allows Lightstreamer to be informed of the Snapshot
     * completion immediately, before the arrival of the first real-time Update
     * (apart from {@link Mode#MERGE} mode, which involves a one-event snapshot).
     * On the other hand, in case {@link ItemManager#isSnapshotAvailable}
     * returned false, this method should not be called. 
     * See {@link ItemManager#subscribe} for details on the Event sequence.
     */
    void endOfSnapshot();

    /**
     * Called by a Data Adapter to send to Lightstreamer a real-time Update
     * for an Item. After the initial optional Snapshot Events, only real-time
     * Update Events can be sent.
     * See {@link ItemManager#subscribe} for details on the Event sequence.
     *
     * @param event  A java.util.Map instance, in which Field names are
     * associated to Field values. A Field value can be null, which means
     * that the Field no longer exists. On the other hand, a Field missing
     * from the Map may mean that the Field value is unchanged;
     * this interpretation holds when the Item Subscription Mode is {@link Mode#MERGE}
     * and when it is {@link Mode#COMMAND} and {@link #COMMAND_FIELD} is
     * {@link #UPDATE_COMMAND}, with reference to the same {@link #KEY_FIELD}.
     */
    void update(Map<String, /*@Nullable*/ String> event);

    /**
     * Called by a Data Adapter to signal to Lightstreamer that the
     * current State of an Item has suddenly become empty.
     * This has different meanings depending on the Item Subscription
     * {@link Mode}, as determined by {@link ItemManager#getSupportedMode}.
     * More precisely:<ul>
     * <li>for Items in {@link Mode#MERGE} Mode, the current State of the Item
     * will be cleared, as though a real-time Update with all Fields valued
     * as null were issued;</li>
     * <li>for Items in {@link Mode#COMMAND} Mode, the current State
     * of the Item will be cleared, as though a {@link #DELETE_COMMAND} Event
     * for each key were issued;</li>
     * <li>for Items in {@link Mode#DISTINCT} Mode, the current recent Update
     * history kept by the Server for the Item will be cleared and this will
     * affect the Snapshot sent upon new Subscriptions;
     * at the same time, a suitable notification that the State for the Item
     * should be cleared will be sent to all the Clients currently subscribed
     * to the Item (Clients based on some very old Client SDK versions may
     * not be notified).</li>
     * </ul>
     * However, client Subscriptions in {@link Mode#RAW} Mode will not be
     * affected. Likewise, for Items which only support {@link Mode#RAW} Mode,
     * this invocation is unexpected and will have no effect.
     * <BR>
     * Note that this Event is a kind of real-time Update, not a Snapshot Event.
     * As a consequence, in order to issue this call, it is not needed that
     * {@link ItemManager#isSnapshotAvailable} returned true.
     * Moreover, if invoked while the Server is still expecting Snapshot Events,
     * the Server will infer that the Snapshot has completed and will now wait
     * for real-time Updates only.
     * See {@link ItemManager#subscribe} for details on the Event sequence.
     */
    void clearSnapshot();

    /**
     * Called by a Data Adapter to notify Lightstreamer that the Update flow
     * for the Item has been interrupted because of any back-end issue.
     * This condition will hold until a {@link #notifyResume(Integer)} or any
     * real-time Update is sent. The latter case includes {@link #clearSnapshot()},
     * hence, if the Data Adapter opts for clearing the Snapshot upon data
     * unavailability, it should invoke {@link #clearSnapshot()} before issuing
     * notifyStale.
     * <BR>
     * See {@link ItemManager#subscribe} for more details on the Event sequence
     * and the handling of Snapshot case.
     * <BR>
     * Note that the concept of stale Item is independent from that of disabled
     * Data Adapter (see {@link StateListener}). When a Data Adapter becomes
     * disabled, the subscribed Items are not implicitly considered as stale
     * and notified as such to the clients, because the clients are already
     * notified of the Adapter being disabled. Likewise, if a Data Adapter becomes
     * restarted, stale Items are not implicitly considered as resumed.
     * Actually, a Data Adapter that declares itself as disabled can still invoke
     * the ItemListener and the invocations will be handled normally.
     */
    void notifyStale();

    /**
     * Called by a Data Adapter to notify Lightstreamer that the Update flow
     * for the Item has been resumed after a period of unavailability.
     * The invocation also allows to specify if some Updates have been lost
     * during the period of unavailability.
     * In case no Updates have been lost and a new real-time Update is
     * immediately available, the invocation is optional, as sending the new
     * Update would also imply the resumption of the Update flow.
     * <BR>
     * The invocation may or may not follow a previous {@link #notifyStale};
     * if it does not, it is meant that the unavailability state was very short
     * or not detected promptly; yet, the invocation is significant if it reports
     * that some Updates have been lost; otherwise, if it reports zero updates
     * lost, it will be ignored.
     * <BR>
     * See {@link ItemManager#subscribe} for more details on the Event sequence
     * and the handling of Snapshot case.
     * <BR>
     * NOTE ON RESUMING: Depending on {@link ItemManager#getSupportedMode},
     * the real-time updates can be considered as not carrying the whole item
     * state but only the modified fields (see {@link #update}).
     * In this case, if some updates are lost, the next update may bring the
     * item to an inconsistent state. So the update flow should be considered
     * as resumed only if all changes brought by those updates can be included
     * in the next updates.
     * If this is not possible, then we can assume that a resume with the
     * notification of some lost updates should warn the client of this risk.
     * But this leaves uncovered the case in which the item can be subscribed to
     * in filtered {@link Mode#MERGE} mode, in which update notifications of lost
     * updates are not sent to the client. For these items, it is recommended
     * that the first update after the resume should carry all the current fields.
     *
     * @param lostCount  The number of Updates that were lost while the Item
     * was unavailable (hopefully zero), provided that this number can be
     * determined. Otherwise null, which means that not enough information
     * is available about the lost Updates.
     */
    void notifyResume(@Nullable Integer lostCount);

    /**
     * Constant that can be used as Field name for the "key" Field in Items
     * to be processed in {@link Mode#COMMAND} Mode.
     */
    public static final String KEY_FIELD = "key";

    /**
     * Constant that can be used as Field name for the "command" Field in Items
     * to be processed in {@link Mode#COMMAND} Mode.
     */
    public static final String COMMAND_FIELD = "command";

    /**
     * Constant that can be used as the "ADD" value for the "command" Fields
     * of Items to be processed in {@link Mode#COMMAND} Mode.
     */
    public static final String ADD_COMMAND = "ADD";

    /**
     * Constant that can be used as the "UPDATE" value for the "command" Fields
     * of Items to be processed in {@link Mode#COMMAND} Mode.
     */
    public static final String UPDATE_COMMAND = "UPDATE";

    /**
     * Constant that can be used as the "DELETE" value for the "command" Fields
     * of Items to be processed in {@link Mode#COMMAND} Mode.
     */
    public static final String DELETE_COMMAND = "DELETE";

}
