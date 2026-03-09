/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package groovyx.javafx.factory

import groovyx.javafx.components.TagInput

/**
 * Factory for the {@link TagInput} component.
 *
 * Supported attributes: {@code placeholder}, {@code tags} (List&lt;String&gt;).
 */
class TagInputFactory extends AbstractNodeFactory {

    TagInputFactory() {
        super(TagInput)
    }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        TagInput field = new TagInput()
        if (attributes.containsKey('placeholder')) {
            field.setPlaceholder(attributes.remove('placeholder') as String)
        }
        if (attributes.containsKey('tags')) {
            def tags = attributes.remove('tags')
            if (tags instanceof Iterable) {
                tags.each { field.addTag(it as String) }
            }
        }
        return field
    }

    @Override
    boolean isLeaf() { true }
}
