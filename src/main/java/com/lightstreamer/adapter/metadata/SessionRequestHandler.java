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

import java.time.Duration;
import java.util.concurrent.CompletionStage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.common.Mode;
import com.lightstreamer.adapter.metadata.mpn.MPNActivationHandler;
import com.lightstreamer.adapter.metadata.mpn.MPNActivationInfo;
import com.lightstreamer.adapter.metadata.mpn.MPNDataException;
import com.lightstreamer.adapter.metadata.mpn.MPNDeviceInfo;
import com.lightstreamer.adapter.metadata.mpn.MPNReactivationHandler;
import com.lightstreamer.adapter.metadata.mpn.MPNReactivationInfo;

/**
 * Handles all the Requests related to a specific User Session.
 * This includes authorization of Subscription Requests,
 * submission of User messages and other related inquiries.
 * It also receives Session lifecycle notifications.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Adapter to the Server upon {@link MetadataAdapter#loginAsync};
 * it can receive callbacks, but only until either {@link #onAbort} or {@link #onClose} is called.
 */
@ParametersAreNonnullByDefault
public interface SessionRequestHandler {

    /**
     * Called by Lightstreamer at Session startup to ask for the bandwidth
     * level to be allowed for the Session. It is possible to pose no limit,
     * hence only resource limits on the Server and the connection will apply.
     *
     * <BR>Implementation note:<BR>
     * This limit should be determined in advance and returned immediately here.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that returns null,
     * (i&#46;e&#46; it doesn't (further) limit the bandwidth for the Session.
     * 
     * <BR><B>Edition Note:</B><BR>
     * Bandwidth Control is an optional feature,
     * available depending on Edition and License Type.
     * To know what features are enabled by your license, please see the License
     * tab of the Monitoring Dashboard (by default, available at /dashboard).
     *
     * @return  A positive number indicating the allowed bandwidth, in Kbit/sec,
     * or null to mean a potentially unlimited bandwidth.
     */
    default @Nullable Double getAllowedMaxBandwidth() {
        return null;
    }

    /**
     * Called by Lightstreamer at Session startup to ask for an optional
     * time-to-live setting for a Session just started.
     * It is possible to pose no limit, which is the normal case.
     * <BR>
     * If a Session is terminated due to this setting, the originating
     * Client will receive a notification of the termination as specified
     * by the Client API being used, along with an appropriate cause code.
     * 
     * <BR>Implementation note:<BR>
     * This limit should be determined in advance and returned immediately here.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that returns null,
     * (i&#46;e&#46; it doesn't limit the duration of the Session.
     * 
     * @return  A positive duration, indicating the time-to-live setting
     * to be applied to the specified Session, or null to mean no time limits.
     */
    default @Nullable Duration getSessionTimeToLive() {
        return null;
    }

    /**
     * Called by Lightstreamer at Session startup to notify that the Session
     * establishment has failed, despite Adapter approval.
     * No other callbacks will be invoked on the object.
     * 
     * <BR>Implementation note:<BR>
     * Should be fast.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing. It should be
     * overridden if the object creation involved any side effects to be reverted.
     */
    default void onAbort() {
        // do nothing
    }

    /**
     * Called by Lightstreamer at Session startup to notify the successful
     * establishment of the Session and to provide a listener to receive
     * requests and inquiries related to the Session from the Metadata Adapter.
     * <BR>
     * At Session close, a corresponding {@link #onClose} invocation
     * will be issued, whereas {@link #onAbort} is no longer possible.
     * 
     * <BR>Implementation note:<BR>
     * Should be fast.
     * Anyway, the Server invokes the method in the SET (or SERVER) thread pool.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing. It can be
     * left if the Adapter doesn't need to leverage the Session listener.
     * 
     * @param sessionListener  A listener for requests and inquiries from
     * the Metadata Adapter related to the Session.
     */
    default void onStart(SessionListener sessionListener) {
        // ignore the listener
    }

    /**
     * Called by Lightstreamer upon a Client Subscription Request
     * to authorize the User to add the Subscription to the Session.
     *
     * <BR>Implementation note:<BR>
     * Should be non-blocking and behave asynchronously.
     * Synchronous throw of exceptions is available, but mainly for ease of documentation. 
     * However, the Server will still wait for the outcome in the Adapter Set's
     * SET (or SERVER) thread pool.
     * 
     * @param subscr  Provides all the details of the Client Request.
     * 
     * @return  A CompletionStage that provides a {@link SubscriptionHandler}
     * instance, which confirms the authorization of the new Subscription
     * and provides all the authorized properties of the Subscription.
     * In case of errors, the CompletionStage should use one of the exceptions shown below.
     * 
     * @throws CreditsException  if the User is not enabled to perform
     * the requested Subscription at the moment.
     * 
     * @throws ItemsException  if the Subscription is not possible because of issues
     * related with the requested Items.
     * 
     * @throws DataAdapterException  if the Subscription is not possible because of issues
     * related with the specified Data Adapter reference.
     * 
     * @throws FieldsException  if the Subscription is not possible because of issues
     * related with the requested Fields.
     * 
     * @throws ModeException  if the Subscription is not possible because of issues
     * related with the requested {@link Mode}.
     * 
     * @throws SelectorException  if the Subscription is not possible because of issues
     * related with the requested Selector
     * (also in case it is missing and one was expected).
     */
    @Nonnull CompletionStage<SubscriptionHandler> newSubscription(SubscriptionInfo subscr)
            throws CreditsException, ItemsException, DataAdapterException, FieldsException, ModeException, SelectorException;

    /**
     * Called by Lightstreamer upon a Client Request to activate a
     * Subscription to send Updates as Push Notifications (with which
     * we refer to both Mobile Push Notifications and Web Push Notifications),
     * to authorize the User and leverage the MPN support.
     *
     * <BR>Implementation note:<BR>
     * Should be non-blocking and behave asynchronously.
     * Synchronous throw of exceptions is available, but mainly for ease of documentation. 
     * However, the Server will still wait for the outcome in the Adapter Set's MPN REQUESTS
     * (or SET (or SERVER)) thread pool.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that throws a CreditsException;
     * this has the only goal of simplifying the implementation of the SessionRequestHandler
     * in the large majority of cases, in which Push Notification functionalities
     * are not provided.
     * 
     * @param subscr  Provides all the details of the Client Request.
     * 
     * @return  A CompletionStage that provides a {@link MPNActivationHandler}
     * instance, which confirms the authorization of the new Subscription
     * and provides all the authorized properties of the Subscription.
     * In case of errors, the CompletionStage should use one of the exceptions shown below.
     * 
     * @throws CreditsException  if the User is not enabled to leverage the MPN
     * support, or to perform the requested Subscription at the moment.
     * 
     * @throws ItemsException  if the Subscription is not possible because of issues
     * related with the requested Items
     * (it can be used also when some of the specified Items requires
     * a Selector or a Customizer, which are not supported in MPN Subscriptions).
     * 
     * @throws DataAdapterException  if the Subscription is not possible because of issues
     * related with the specified Data Adapter reference.
     * 
     * @throws FieldsException  if the Subscription is not possible because of issues
     * related with the requested Fields.
     * 
     * @throws ModeException  if the Subscription is not possible because of issues
     * related with the requested {@link Mode}.
     */
    @Nonnull default CompletionStage<MPNActivationHandler> newMpnActivation(MPNActivationInfo subscr)
            throws CreditsException, ItemsException, DataAdapterException, FieldsException, ModeException
    {
        throw new CreditsException(0, "Unsupported feature");
    }

    /**
     * Called by Lightstreamer to reactivate a Subscription to send Updates
     * as Push Notifications (with which we refer to both
     * Mobile Push Notifications and Web Push Notifications)
     * which was already authorized.
     * This is needed when the Client sends a Request to modify some parameters.
     * However, the Items, Data Adapter, and Fields involved in the MPN Subscription
     * cannot be modified by the Request, hence they are directly supplied, instead
     * of the references specified by the Client in the initial activation Request.
     *
     * <BR>Implementation note:<BR>
     * Should be non-blocking and behave asynchronously.
     * Synchronous throw of exceptions is available, but mainly for ease of documentation. 
     * However, the Server will still wait for the outcome in the Adapter Set's MPN REQUESTS
     * (or SET (or SERVER)) thread pool.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that throws a CreditsException;
     * this has the only goal of simplifying the implementation of the SessionRequestHandler
     * in the large majority of cases, in which Push Notification functionalities
     * are not provided.
     * 
     * @param subscr  Provides all the details of the requested MPN Subscription.
     * 
     * @return  A CompletionStage that provides a {@link MPNReactivationHandler}
     * instance, which confirms the authorization of the new Subscription
     * and provides all the authorized properties of the Subscription.
     * In case of errors, the CompletionStage should use one of the exceptions shown below.
     * 
     * @throws CreditsException  if the User is no longer enabled to leverage the MPN
     * support, or to perform the requested Subscription at the moment.
     * 
     * @throws ItemsException  if the Subscription is no longer possible because of issues
     * related with the requested Items
     * (it can be used also when some of the specified Items requires
     * a Selector or a Customizer, which are not supported in MPN Subscriptions).
     * 
     * @throws DataAdapterException  if the Subscription is no longer possible because of issues
     * related with the specified Data Adapter.
     * 
     * @throws FieldsException  if the Subscription is no longer possible because of issues
     * related with the requested Fields.
     * 
     * @throws ModeException  if the Subscription is no longer possible because of issues
     * related with the requested {@link Mode}.
     */
    @Nonnull default CompletionStage<MPNReactivationHandler> newMpnReactivation(MPNReactivationInfo subscr)
            throws CreditsException, ItemsException, DataAdapterException, FieldsException, ModeException
    {
        throw new CreditsException(0, "Unsupported feature");
    }

    /**
     * Called by Lightstreamer to forward a message received by a Client.
     * The interpretation of the message is up to the Metadata Adapter.
     * The Adapter can answer with a response message to be sent back to the
     * Client. If no response message is needed, a null value can be sent.
     * A message can also be refused.
     * <BR>
     * The outcome should be provided as soon as possible.
     * In fact, a slow implementation may cause the processing of other
     * messages of the same sequence to be delayed.
     * 
     * <BR>Implementation note:<BR>
     * Should be non-blocking and behave asynchronously.
     * Synchronous throw of exceptions is available, but mainly for ease of documentation. 
     * Anyway, the Server invokes the method in the MSG thread pool.
     * The number of asynchronous invocations concurrently pending can be limited
     * through the configuration of &lt;max_pending_requests&gt; for the
     * MSG thread pool.
     * 
     * @param message  A text message coming from the Client.
     * 
     * @return A CompletionStage that provides the final response to the
     * message (possibly null), thus confirming the successful elaboration.
     * In case of errors, the CompletionStage should use one of the exceptions shown below.
     * Note that a null response will be sent to the Client as an empty string
     * response message.
     * 
     * @throws CreditsException if the User was not enabled to send this
     * message or the message cannot be correctly managed.
     * 
     * @throws MessageException if the message content is unexpected.
     */
    @Nonnull CompletionStage</*@Nullable*/ String> userMessageAsync(String message)
            throws CreditsException, MessageException;

    /**
     * Called by Lightstreamer to check that a User is enabled to access
     * the specified Device in order to request Push Notifications (with which
     * we refer to both Mobile Push Notifications and Web Push Notifications).
     * The success of this method call is
     * a prerequisite for all MPN operations, including the activation of a
     * Subscription, the deactivation of a Subscription, the change of a Device
     * Token, etc. Some of these operations need a subsequent specific
     * authorization request (like {@link #newMpnActivation}). 
     * <BR>
     * Take particular precautions when authorizing Device access;
     * if possible, ensure the User is entitled to the specific platform, 
     * Device Token and application ID.
     * 
     * <BR>Implementation note:<BR>
     * Should be non-blocking and behave asynchronously.
     * Synchronous throw of exceptions is available, but mainly for ease of documentation. 
     * However, the Server will still wait for the outcome in the Adapter Set's MPN REQUESTS
     * (or SET (or SERVER)) thread pool.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that throws a CreditsException;
     * this has the only goal of simplifying the implementation of the SessionRequestHandler
     * in the large majority of cases, in which Push Notification functionalities
     * are not provided.
     * 
     * <BR><B>Edition Note:</B><BR>
     * Push Notifications is an optional feature, available
     * depending on Edition and License Type.
     * To know what features are enabled by your license, please see the License
     * tab of the Monitoring Dashboard (by default, available at /dashboard).
     * 
     * @param device  Provides all the details of the MPN Device.
     * 
     * @return  A CompletionStage that provides the confirmation of the
     * authorization to perform MPN Requests related to the specified Device.
     * In case of errors, the CompletionStage should use one of the exceptions shown below.
     * 
     * @throws CreditsException  if the User is not allowed to perform
     * MPN Requests related to the specified Device at the moment.
     * 
     * @throws MPNDataException if something is wrong in the parameters,
     * such as inconsistent information about the Device.
     */
    @Nonnull default CompletionStage<Void> notifyMpnDeviceAccess(MPNDeviceInfo device)
            throws CreditsException, MPNDataException
    {
        throw new CreditsException(0, "Unsupported feature");
    }

    /**
     * Called by Lightstreamer upon a Client Request to change the Device
     * Token associated to an MPN Device. The Device Token is needed
     * to ask the third-party Push Notification service to direct
     * push notifications to the physical Device.
     * If the authorization is granted, this also notifies the Metadata Adapter
     * that future Client Requests should be issued by specifying the new Device Token.
     * <BR>
     * Take particular precautions when authorizing Device Token changes,
     * if possible ensure the User is entitled to the new Device Token.
     * 
     * <BR>Implementation note:<BR>
     * Should be non-blocking and behave asynchronously.
     * Synchronous throw of exceptions is available, but mainly for ease of documentation. 
     * However, the Server will still wait for the outcome in the Adapter Set's MPN REQUESTS
     * (or SET (or SERVER)) thread pool.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that throws a CreditsException;
     * this has the only goal of simplifying the implementation of the SessionRequestHandler
     * in the large majority of cases, in which Push Notification functionalities
     * are not provided.
     * 
     * <BR><B>Edition Note:</B><BR>
     * Push Notifications is an optional feature, available
     * depending on Edition and License Type.
     * To know what features are enabled by your license, please see the License
     * tab of the Monitoring Dashboard (by default, available at /dashboard).
     * 
     * @param device  Provides all the details of the MPN Device.
     * 
     * @param newDeviceToken  The new Token being assigned to the Device.
     * 
     * @return  A CompletionStage that provides the confirmation of the
     * authorization to change the Device Token.
     * In case of errors, the CompletionStage should use one of the exceptions shown below.
     * 
     * @throws CreditsException  if the User is not allowed to change
     * the Device Token for the specified Device at the moment.
     * 
     * @throws MPNDataException if something is wrong in the parameters,
     * such as inconsistent information about the Device.
     */
    @Nonnull default CompletionStage<Void> notifyMpnDeviceTokenChange(MPNDeviceInfo device, String newDeviceToken)
            throws CreditsException, MPNDataException
    {
        throw new CreditsException(0, "Unsupported feature");
    }

    /**
     * Called by Lightstreamer at Session close.
     * No other callbacks will be invoked against this object and the objects
     * obtained through it.
     * However, trailing invocations related to Client Requests concurrently
     * in place will still be possible.
     * In this case, accepting them (for instance, {@link #newSubscription}),
     * would have no effect and the returned object would be aborted.
     * However, if the method may have side-effects on the Adapter, like
     * {@link #userMessageAsync}, the Adapter is responsible for checking
     * if the Session is still valid.
     * 
     * <BR>Implementation note:<BR>
     * Should be fast.
     * 
     * <BR>Implementation note:<BR>
     * The method has a default implementation that does nothing. It should be
     * overridden if the object creation involved any side effects to be reverted.
     */
    default void onClose() {
        // do nothing
    }

}
