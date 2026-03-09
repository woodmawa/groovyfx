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
package groovyx.javafx.components

import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import javafx.event.ActionEvent
import javafx.event.EventHandler
import javafx.scene.control.MenuItem
import javafx.scene.control.SplitMenuButton

/**
 * A split button combining a primary action button with a dropdown menu of secondary actions.
 *
 * Thin DSL wrapper around JavaFX {@code SplitMenuButton}.
 *
 * Style class: {@code groovyfx-split-button}
 */
class SplitButton extends SplitMenuButton {

    SplitButton() {
        styleClass.add('groovyfx-split-button')
    }

    SplitButton(String text) {
        this()
        setText(text)
    }

    /** Add a menu item to the dropdown section. */
    void addMenuItem(String label, Closure handler) {
        MenuItem item = new MenuItem(label)
        item.onAction = { e -> handler.call(e) }
        items.add(item)
    }
}
