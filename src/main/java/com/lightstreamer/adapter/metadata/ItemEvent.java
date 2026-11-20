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

import java.util.Set;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Used to provide the details of an Update Event in order to apply a Selector or Customizer.
 * Specifies the Update Event as dispatched by the Preprocessor to the ItemEventBuffer
 * in relation to an active Item Subscription.
 * <BR>
 * Note that the full State of the Item is reported, that is,
 * not only the Fields whose value is being changed by this Update.
 * 
 * <BR>Lifecycle note:<BR>
 * Sent by the Server to the Adapter, but only to be used by a Selector
 * received through {@link SubscribedItemConfiguration#getSelector}
 * or by a Customizer
 * received through {@link SubscribedItemConfiguration#getCustomizer}.
 * 
 * @see CustomizableItemEvent
 */
public interface ItemEvent {

    /**
     * Returns the names of the Fields involved in the Update, which, as said,
     * represent the full State of the Item.
     * However, if a reduced set of available Fields was requested
     * (see above), then only those Fields will be returned.
     * Note that the result only refers to the original Update Event and it is
     * not affected by current modifications due to a Customizer being applied.
     * 
     * <BR>Interoperability Note:<BR>
     * This information may not be available, but this is possible only
     * if the Data Adapter is of an old type and supplied the Update Event
     * through a non-common interface (IndexedItemEvent).
     *
     * @return  a Set containing all the Field names.
     * 
     * @throws UnsupportedOperationException  If the information is not
     * available (see above).
     */
    @Nonnull Set<String> getFieldNames();

    /**
     * Returns the value of a named Field as a String object; null is a legal
     * value too and indicates that the Field is missing from the current
     * Item State.
     * However, if a reduced set of available Fields was requested
     * (see above), then the value of Fields not requested will not be available.
     * If the Update is being modified by a Customizer, the modified value
     * is reported.
     *
     * @param  fieldName  A Field name.
     * @return  a Field value, or null.
     */
    @Nullable String getValue(String fieldName);

    /**
     * Allows to distinguish between Events that carry the Item initial State
     * (i&#46;e&#46; the Snapshot) and real-time Events that carry State Updates.
     *
     * @return  true if the Event belongs to the Item Snapshot.
     */
    boolean isSnapshot();

}
