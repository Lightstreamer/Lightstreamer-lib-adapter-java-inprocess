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

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import com.lightstreamer.adapter.data.DataAdapter;
import com.lightstreamer.adapter.metadata.MetadataAdapter;

/**
 * Thrown by {@link MetadataAdapter#init} and
 * {@link DataAdapter#init} if there is a problem that prevents
 * the correct behavior of the Adapter.
 * If this exception occurs, Lightstreamer Server must give up the startup.
 */
@ParametersAreNonnullByDefault
public class InitException extends Exception {

    /**
     * Constructs the exception with a supplied error message text.
     *
     * @param msg  The detail message.
     */
    public InitException(String msg) {
        super(msg);
    }

    /**
     * Constructs the exception with a supplied error message text and cause.
     * Cause information is for logging purpose.
     *
     * @param msg  The detail message.
     * @param cause  An optional cause.
     */
    public InitException(String msg, @Nullable Throwable cause) {
        super(msg, cause);
    }

}
