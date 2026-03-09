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
package groovyx.javafx.extension

import javafx.scene.Node
import javafx.scene.input.DragEvent
import javafx.scene.input.MouseEvent
import javafx.scene.input.TransferMode

/**
 * Groovy extension methods on {@code Node} for fluent drag-and-drop wiring.
 *
 * <pre>{@code
 * label("Drag me").draggable(transferMode: TransferMode.COPY) { db ->
 *     db.setString("hello")
 * }
 *
 * pane.dropTarget(acceptModes: [TransferMode.COPY]) { event ->
 *     println event.dragboard.string
 *     event.setDropCompleted(true)
 * }
 *
 * node.onDragEnterStyle("drag-over")
 * }</pre>
 */
class DragDropExtension {

    /**
     * Make this node a drag source.
     *
     * @param options optional {@code Map} — {@code transferMode: TransferMode} (default COPY)
     * @param onDragDetected closure receiving the {@code Dragboard} to populate
     */
    static Node draggable(Node self, Map options = [:], Closure onDragDetected) {
        TransferMode mode = (options?.transferMode as TransferMode) ?: TransferMode.COPY
        TransferMode[] modes = [mode] as TransferMode[]
        self.setOnDragDetected { MouseEvent e ->
            def db = self.startDragAndDrop(modes)
            onDragDetected.call(db)
            e.consume()
        }
        self
    }

    /**
     * Make this node a drop target.
     *
     * @param options optional {@code Map} — {@code acceptModes: List<TransferMode>} (default [COPY])
     * @param onDragDropped closure receiving the {@code DragEvent}
     */
    static Node dropTarget(Node self, Map options = [:], Closure onDragDropped) {
        List acceptModes = options?.acceptModes as List ?: [TransferMode.COPY]
        TransferMode[] accept = acceptModes as TransferMode[]
        self.setOnDragOver { DragEvent e ->
            if (e.gestureSource != self && !e.dragboard.empty) {
                e.acceptTransferModes(accept)
            }
            e.consume()
        }
        self.setOnDragDropped { DragEvent e ->
            onDragDropped.call(e)
            e.consume()
        }
        self
    }

    /**
     * Add/remove a CSS class when the user drags over this node.
     *
     * @param cssClass CSS class to add on drag-enter, remove on drag-exit
     */
    static Node onDragEnterStyle(Node self, String cssClass) {
        self.setOnDragEntered { DragEvent e ->
            if (!self.styleClass.contains(cssClass)) {
                self.styleClass.add(cssClass)
            }
            e.consume()
        }
        self.setOnDragExited { DragEvent e ->
            self.styleClass.remove(cssClass)
            e.consume()
        }
        self
    }
}
