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

import com.lightstreamer.adapter.common.Mode;

/**
 * Identifies the available "diff" algorithms that can be specified
 * in {@link ItemListener#declareFieldDiffOrder}.
 * Such algorithms can be used by the Server to compute the difference
 * between a value and the previous one in order to send the Client this
 * difference, for "delta delivery" purpose.
 * <BR>
 * More algorithms may be added to the enumerative class in the future,
 * as their support is added to the Server.
 */
public enum DiffAlgorithm {
    
    /**
     * Computes the difference between two values that are valid JSON
     * string representations in JSON Patch format.
     * Note that this setting is ignored for the mandatory Fields
     * for {@link Mode#COMMAND} Mode named "key" and "command".
     */
    JSONPATCH,
    
    /**
     * Computes the difference between two values with Google's
     * "diff-match-patch" algorithm (the result is then serialized with
     * the custom "TLCP-diff" format). This algorithm applies to any strings,
     * only provided that they don't contain UTF-16 surrogate pairs.
     */
    DIFF_MATCH_PATCH,
    
    /**
     * Computes the difference between two values with a very simple
     * computation which only looks for a common prefix and/or a common suffix
     * among the old and new value. The result is then expressed with
     * the custom "TLCP-diff" format. This algorithm applies to any strings,
     * only provided that they don't contain UTF-16 surrogate pairs.
     */
    PREFIX_SUFFIX_DIFF
    
}
