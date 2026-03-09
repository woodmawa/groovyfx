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

import javafx.scene.Node
import javafx.scene.control.Button
import javafx.scene.control.Separator
import javafx.scene.control.ToolBar

/**
 * A lightweight command bar (toolbar) with convenience DSL support.
 *
 * Usage via DSL:
 * <pre>
 *   commandBar {
 *       button('Save', onAction: { ... })
 *       separator()
 *       button('Cancel', onAction: { ... })
 *   }
 * </pre>
 *
 * Style class: {@code groovyfx-command-bar}
 */
class CommandBar extends ToolBar {

    CommandBar() {
        styleClass.add('groovyfx-command-bar')
    }

    /** Add a separator between groups of buttons. */
    void addSeparator() {
        items.add(new Separator())
    }

    /** Add a button from an action name and handler closure. */
    Button addAction(String label, Closure handler) {
        Button btn = new Button(label)
        btn.onAction = { e -> handler.call(e) }
        btn.styleClass.add('groovyfx-command-bar-button')
        items.add(btn)
        btn
    }

    /** Accept a child node (called by DSL factory). */
    void addChild(Node node) {
        items.add(node)
    }
}
