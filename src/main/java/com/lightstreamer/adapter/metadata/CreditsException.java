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

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Thrown by various Metadata Adapter methods if some functionality
 * cannot be allowed to the supplied User. This may occur if the User is not
 * granted some resource or if the User would exceed the granted amount.
 * Different kinds of problems can be distinguished through an error code
 * and an error description, which will be forwarded by the Server to the Client.
 */
@ParametersAreNonnullByDefault
public class CreditsException extends Exception {
    private final int clientErrorCode;
    private final String clientErrorMsg;

    /**
     * Constructs a CreditsException with supplied error message text and
     * with an error code and an optional description text to be forwarded
     * to the Client. If the description text for the Client is not supplied,
     * a generic one will be provided by the Server. 
     *
     * @param clientErrorCode  Error code that can be used to distinguish the
     * kind of problem. It must be a negative integer, or zero to mean an
     * unspecified problem.
     * 
     * @param msg  The detail message.
     * 
     * @param clientErrorMsg  An error description to be forwarded to the Client,
     * or null.
     * <BR>
     * The message is free, but if it is not in simple ASCII or if it is
     * multiline, it might be slightly altered by the Server when it should
     * be sent to very old non-TLCP Clients.
     */
    public CreditsException(String msg, int clientErrorCode, @Nullable String clientErrorMsg) {
        super(msg);
        if (clientErrorCode > 0) {
            clientErrorCode = 0;
        }
        this.clientErrorCode = clientErrorCode;
        this.clientErrorMsg = clientErrorMsg;
    }

    /**
     * Constructs a CreditsException with supplied error code and
     * description text to be forwarded to the Client.
     * The description text is also used as the internal detail message text.
     *
     * @param clientErrorCode  Error code that can be used to distinguish the
     * kind of problem. It must be a negative integer, or zero to mean an
     * unspecified problem.
     * 
     * @param clientErrorMsg  An error description to be forwarded to the Client.
     * <BR>
     * The message is free, but if it is not in simple ASCII or if it is
     * multiline, it might be slightly altered by the Server when it should
     * be sent to very old non-TLCP Clients.
     */
    public CreditsException(int clientErrorCode, String clientErrorMsg) {
        this(clientErrorMsg, clientErrorCode, clientErrorMsg);
    }

    /**
     * Returns the error code to be forwarded to the Client.
     *
     * @return  an error code as a negative integer, or zero to mean an unspecified error.
     */
    public int getClientErrorCode() {
        return clientErrorCode;
    }

    /**
     * Returns the error detail message to be forwarded to the Client.
     *
     * @return error detail message.
     */
    public @Nullable String getClientErrorMsg() {
        return clientErrorMsg;
    }

}
