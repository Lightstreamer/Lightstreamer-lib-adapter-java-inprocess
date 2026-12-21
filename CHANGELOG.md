# Lightstreamer Changelog - SDK for Java In-Process Adapters v9+


## 9.0.0.alpha.1 (to be released)

*Compatible with Lightstreamer Server since 8.0.0.alpha.1*
*Not compatible with code developed with the previous version.*

Completely redefined the Java interface, with different package names and classes, to follow a different approach, object-based rather than callback-based.
See the [API Reference](https://lightstreamer.com/api/ls-adapter-inprocess/9.0.0.alpha.1/) and the available [Documentation](docs/) for details.
To avoid confusion between the two kinds of interfaces, we will refer to Java In-Process Adapter SDK since version 9 also as the Java In-Process Adapter SDK v9+.

**Main Changes**

Most of the functionalities available in the previous version 8.1.0 have been kept, but the way to exploit them has changed.
- With regard to the Metadata Adapter, all the authorization and interpretation requests regarding each session, each subscription, and each MPN activation are now carried out through dedicated objects.
The main object, of class *com.lightstreamer.adapter.metadata.MetadataAdapter*, features a *loginAsync* method, which is consulted for client authentication upon requests of a new session.
If the authentication is successful, an object implementing interface *SessionRequestHandler* should be returned, to handle all session-related authorization.
Upon each request of subscription within the session, a dedicated object implementing class *SubscriptionHandler* should be returned. Similarly for requests of MPN activation.
- With regard to the Data Adapter, all the information and subscription handling regarding each item are now carried out through dedicated objects.
The main object, of class *com.lightstreamer.adapter.data.DataAdapter*, features a *getItemManager* method, which should return, for each item name, a suitable object implementing interface *ItemManager*.
The previous *forceSubscription* and *unforceSubscription* methods are now on a separate listener, *EnforcingListener*, and are now asynchronous.

For the preserved functionalities, finding the dedicated class and method should be quite straightforward. In some cases, the new method may differ slightly.
- The authorization of new session has been merged with user authentication in *loginAsync*. Once an object implementing interface *SessionRequestHandler* is returned, the session is established.
- The authorization of subscriptions is now done during submission of the request, in *newSubscription*.
- The authorization of MPN activations and reactivations are done with dedicated requests, *newMpnActivation* and *newMpnReactivation*, and through dedicated supporting classes.

The delivered library is built for Java 17 runtime. This is also the default option for custom builds, as it is the minimum runtime requirement for Lightstreamer Server 8.0.
However, the source code is still compatible with Java 8, to support legacy build environments.

**Functionalities Discontinued**

- The use of "group IDs" and "schema names" to define a subscription request through custom names to be expanded into lists of items and fields is no longer available.
Now the lists of items and fields involved in a subscription request should be specified as such by the clients and will be received by the Metadata Adapter as lists.
It is still possible for the Metadata Adapter to modify each name received into the "real" item name or field name used by the Data Adapter, to be returned to the kernel.<br/>
In order to submit subscription requests in this way, the client interfaces have changed accordingly.
In fact, if a Metadata Adapter leverages the new Java In-Process Adapter SDK v9+, the Server will only accept interactions from clients based on TLCP version 2.6.0 or above.
This restriction can be relieved on a per-Adapter basis through a proper compatibility flag, but with further conditions to be met. See the Server documentation for details.
Note that the restriction doesn't regard Data Adapters.

- Three item-related methods, that were part of the MetadataProvider interface, namely *getMinSourceFrequency*, *getDistinctSnapshotLength*, and *modeMayBeAllowed*, are now competence of the Data Adapter through *ItemManager*.
As a consequence, if a Metadata Adapter leveraging these methods is upgraded, a parallel upgrade of the associated Data Adapters will be needed.

- The LiteralBasedProvider class, as a ready-made Metadata Adapter with minimal functionalities, is no longer provided.
For the various interfaces and abstract classes to be implemented, most of the methods have a default implementation, but the main authentication and authorization methods require explicit implementations.

- Only kept the possibility for Data Adapter to provide update events as *Map* objects. Alternative structures are no longer available.
Such objects, once passed, can no longer be modified by Adapter code (they can only be passed unchanged in multiple invocations). However, *HashMap* objects will no longer be modified internally.
Moreover, only *String* objects can now be supplied as field values. The support for *byte[]* objects as efficient representations of ISO-Latin strings has been dropped.

- Dropped the submission of *min* and *max* attributes of client subscription requests for subscription authorization.
Also discontinued the submission for authorization of more than one subscription (previously through an array of *TableInfo* objects to *notifyNewTables*).
In fact, those kinds of subscription requests are no longer possible for the supported clients.

- Dropped the possibility to opt-out from receiving notifications of subscription lifecycle events (previously *wantsTablesNotifications*), as these no longer cause overhead.

- Removed the *ConflictingSessionException*. In case of refusal of a new session, *loginAsync* can issue a *CreditsException* but cannot ask for the termination of another session.

- Removed the *NotificationException*. Any Adapter invocation that is deemed unexpected should throw an unchecked exception, such as *IllegalStateException* or *IllegalArgumentException*.

**Functionalities Added**

- It is now possible for a Metadata Adapter to modify the name of the Data Adapter received in a subscription request.
In practice, the kernel will not submit the subscribed items to a Data Adapter with the name specified in the request, but will ask the related *SubscriptionHandler* object.

- Extended the use of selectors. Now, based on the selector specified in the subscription request, even if missing, the *SubscriptionHandler* can assign a selector *Predicate* or none to each item.
As for the customizer, *enableUpdateCustomization* is no longer needed, as the *SubscriptionHandler* can assign a customizer as a *Consumer* or none to each item.

- Both Data and Metadata Adapters can provide health state information that will be forwarded to the clients, through a *StateListener*.
For Data Adapters, this also absorbs the previously available *failure* method and *FailureException*.
The Server behavior upon Adapter failure can be configured, but note that the default behavior is not the Server shutdown as with older Adapters, but the shutdown of the single Adapter involved.

- Both Data and Metadata Adapters feature a *shutdown* method. This enables dynamic unplugging of the Adapter.

- Introduced method *onDataAdapterAvailable* for Metadata Adapters, to notify the Data Adapters configured for the Adapter Set.
Together with method *onDataAdapterUnavailable*, this also enables dynamic plugging and unplugging of the Data Adapters.

- Added methods for Data Adapters to provide notifications of the unavailability of the update flow for a single item.

- Introduced the *AvailabilityException* in the main methods of the Data and Metadata Adapter, to ask the Server and the Client to retry.
For the Metadata Adapter, this replaces the *ResourceUnavailableException*.


# Previous Versions

See the full [changelog](https://github.com/Lightstreamer/Lightstreamer-lib-adapter-java-inprocess/blob/8.1.0/CHANGELOG.md).


