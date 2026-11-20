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

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Used by Lightstreamer to receive requests related to Subscription
 * enforcement for Items, regardless of whether or not they are currently
 * subscribed to.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter upon
 * {@link DataAdapter#setEnforcingListener}
 * and always available.
 */
@ParametersAreNonnullByDefault
public interface EnforcingListener {

    /**
     * Causes an Item to be subscribed to this Data Adapter (if not already)
     * and prevents the Unsubscription until a corresponding unforcing is issued.
     * In practice, after the returned future has completed (and provided that
     * {@link #unforceSubscriptionAsync(String)} has not been concurrently invoked),
     * it is guaranteed that the Item is currently subscribed to (unless the
     * subscription process itself failed for some reason).
     * Note that Subscription forcing and unforcing can be requested through
     * various channels.
     * <BR>
     * It can be used, for instance, when the Adapter implementation cannot
     * support the subscription-on-demand paradigm.
     * A typical use case is when Unsubscriptions and later re-Subscriptions
     * cannot be handled correctly, hence Unsubscriptions should be prevented.
     * Another use case is when it is not possible to ask the feed for data
     * of a specific Item upon the {@link ItemManager#subscribe(ItemListener)}
     * call, but the feed can only
     * supply data for all Items since the beginning; in this case, updates
     * received before the subscription should be kept by the Adapter to
     * determine the Item's snapshot to be supplied upon subscribe();
     * however, by enforcing subscription of the affected Items in advance,
     * the Kernel will take care of keeping the snapshot.
     * In an extreme case of this kind, the Items themselves may not be known
     * until their first event is received from the feed; in this case, the
     * Adapter, upon the first event for an Item, can invoke forceSubscriptionAsync
     * first and, after completion of the returned future, send the event
     * (and any subsequent ones) to the {@link ItemListener}.
     * <BR>
     * Note that, as said, if the Item is not currently subscribed to,
     * this invocation causes the Kernel to invoke {@link DataAdapter#getItemManager(String)}
     * and {@link ItemManager#subscribe(ItemListener)}.
     * In this case, the returned future will complete only after both
     * invocations have returned.
     *
     * @param itemName  The name of the Item whose Subscription should be enforced.
     * 
     * @return  An optional CompletableFuture that notifies the operation completion.
     * The future will complete normally also in case of failure of the subscription
     * process; it will complete exceptionally only in case of unexpected issues. 
     * The future may be missing if the operation could not be initiated,
     * for any reason.
     * <BR>
     * Note that any continuations requested to this CompletableFuture before
     * completion without explicitly providing an Executor will be performed
     * in the DATA (or SET (or SERVER)) thread pool,
     * hence they are expected to execute fast.
     * 
     * @see #unforceSubscriptionAsync
     */
    @Nonnull Optional<CompletableFuture<Void>> forceSubscriptionAsync(String itemName);

    /**
     * Cancels a previous Subscription enforcement for an Item, if present.
     * As a consequence, the Subscription may or may not remain forced,
     * depending on the number of enforcements currently in place.
     * Note that Subscription forcing and unforcing can be requested through
     * various channels.
     * Also note that, if no enforcement is currently in place for the Item,
     * the invocation will have no effect.
     * <BR>
     * If the invocation clears the enforcement and no real Client is currently
     * subscribed to the Item, the Item will be unsubscribed from the Data
     * Adapter, triggering a call to {@link ItemManager#unsubscribe}.
     * In this case, the returned future will complete only after
     * {@link ItemManager#unsubscribe} has terminated.
     *
     * @param itemName  The name of the Item whose Subscription should no longer
     * be enforced.
     * 
     * @return  An optional CompletableFuture that notifies the operation completion.
     * The future may be missing if the operation could not be initiated,
     * for any reason.
     * <BR>
     * Note that any continuations requested to this CompletableFuture before
     * completion without explicitly providing an Executor will be performed
     * in the DATA (or SET (or SERVER)) thread pool,
     * hence they are expected to execute fast.
     */
    @Nonnull Optional<CompletableFuture<Void>> unforceSubscriptionAsync(String itemName);

}
