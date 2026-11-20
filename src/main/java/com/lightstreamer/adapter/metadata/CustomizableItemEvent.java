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
 * Used to provide the details of an Update Event in order to apply a Customizer.
 * Specifies the Update Event as dispatched by the Preprocessor to the ItemEventBuffer
 * in relation to an active Item Subscription.
 * Moreover, it allows for modifications of Field values, including the
 * introduction of new Fields, and Field removal.
 * <BR>
 * Note that the full State of the Item is reported, that is,
 * not only the Fields whose value is being changed by this Update.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter, but only to be used by a Customizer
 * received through {@link SubscribedItemConfiguration#getCustomizer}.
 */
@ParametersAreNonnullByDefault
public interface CustomizableItemEvent extends ItemEvent {

    /**
     * Sets the value of a named Field; null is a legal value too and
     * specifies that the Field should be removed from the Item State.
     *
     * @param  fieldName  A Field name.
     * @param  value  the new value for the Field, or null.
     */
    void setValue(String fieldName, @Nullable String value);

}
