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

import java.util.Map;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Provides all the details of a Client Request to open a new Session. 
 *
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter, but only to be used during {@link MetadataAdapter#loginAsync}.
 */
@ParametersAreNonnullByDefault
public interface LoginInfo {

    /**
     * Provides the User name included in the Request.
     * This is an optional Request parameter.
     * 
     * @return  A User name or null.
     */
    @Nullable String getUser();

    /**
     * Provides the password included in the Request.
     * This is an optional Request parameter.
     * 
     * @return  A password or null.
     */
    @Nullable String getPassword();

    /**
     * Provides the HTTP headers included in the Client Request.
     * In case the Request is carried by a message on a Websocket, the headers
     * of the HTTP request initiating the related Websocket handshake are meant.
     * 
     * @return  A Map that contains a name-value pair for each HTTP header.
     * The header names are reported in lower-case form.
     * For headers defined multiple times, a unique name-value pair is reported,
     * where the value is a concatenation of all the supplied header values,
     * separated by a ",".
     */
    @Nonnull Map<String, String> getHttpHeaders();

    /**
     * Provides various information about the Client Request context.
     * The context includes the hosting socket connection and the hosting HTTP
     * request. In case the Request is carried by a message on a Websocket,
     * the hosting HTTP request is the one initiating the related Websocket
     * handshake. Available properties are:
     * <ul>
     * <li>"REMOTE_IP" - string representation of the remote IP related to the
     * current connection; it may be a proxy address</li>
     * <li>"REMOTE_PORT" - string representation of the remote port related
     * to the current connection</li>
     * <li>"USER_AGENT" - the user-agent as declared in the current Request
     * HTTP header</li>
     * <li>"FORWARDING_INFO" - the comma-separated list of addresses forwarded
     * by intermediaries, obtained from the X-Forwarded-For HTTP header,
     * related to the Request; intermediate proxies usually set
     * this header to supply connection routing information.
     * Note that if the number of forwards to be considered local to the Server
     * environment has been specified through the &lt;skip_local_forwards&gt;
     * configuration element, in order to better determine the remote address,
     * then these forwards will not be included in the list.</li>
     * <li>"LOCAL_SERVER" - the name of the specific server socket that handles
     * the current connection, as configured through the &lt;http_server&gt;
     * or &lt;https_server&gt; element</li>
     * <li>"CLIENT_TYPE" - the type of Client API in use. The value may be null
     * for some old Client APIs</li>
     * <li>"CLIENT_VERSION" - the signature, including version and build number,
     * of the Client API in use. The signature may be only partially complete,
     * or even null, for some old Client APIs and for some custom Clients</li>
     * </ul>
     * 
     * @return  A Map which provides the values of the available properties.
     * Properties with a null value are also possible.
     */
    @Nonnull Map<String, String> getClientContext();

    /**
     * Provides the Client "principal", obtained by the Client TLS certificate
     * when the socket connection that hosts the Request is on a TLS listening port
     * and the Server has been instructed to acquire the principal through
     * the &lt;use_client_auth&gt; configuration flag.
     * <BR>
     * Note that in case Client certificate authentication is not
     * forced on a listening port through &lt;force_client_auth&gt;, a Client
     * Request issued on that port may not be authenticated, hence it may
     * have no principal associated.
     * 
     * @return clientPrincipal the identification name reported in the Client
     * TLS certificate, when available; or null in all other cases.
     */
    @Nullable String getClientPrincipal();

}
