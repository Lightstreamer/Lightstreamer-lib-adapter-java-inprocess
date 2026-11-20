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
import com.lightstreamer.adapter.metadata.MetadataAdapter;

/**
 * Thrown by the {@link DataAdapter#getItemManager} and
 * {@link MetadataAdapter#loginAsync} methods if the Request cannot be satisfied
 * because of a temporary issue.
 * This may cause the originating Client Request to fail with the suggestion to retry later.
 */
@ParametersAreNonnullByDefault
public class AvailabilityException extends Exception {

    /**
     * Constructs the exception with a supplied error message text.
     *
     * @param msg  The detail message.
     */
    public AvailabilityException(String msg) {
        super(msg);
    }

}
