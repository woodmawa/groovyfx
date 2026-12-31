/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2021 the original author or authors.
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

import javafx.animation.TranslateTransition
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.css.PseudoClass
import javafx.scene.AccessibleRole
import javafx.scene.control.Control
import javafx.scene.control.Skin
import javafx.scene.control.SkinBase
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.layout.StackPane
import javafx.scene.paint.Color
import javafx.scene.shape.Circle
import javafx.scene.shape.Rectangle
import javafx.util.Duration

/**
 * A modern ToggleSwitch component.
 */
class ToggleSwitch extends Control {
    private final BooleanProperty selected = new SimpleBooleanProperty(this, "selected", false)

    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected")

    ToggleSwitch() {
        getStyleClass().add("toggle-switch")
        setFocusTraversable(true)
        setAccessibleRole(AccessibleRole.TOGGLE_BUTTON)
        selected.addListener { obs, old, now -> pseudoClassStateChanged(SELECTED, now) }
        addEventHandler(KeyEvent.KEY_PRESSED) { KeyEvent e ->
            if (e.code == KeyCode.SPACE) {
                setSelected(!isSelected())
                e.consume()
            }
        }
    }

    BooleanProperty selectedProperty() { selected }
    boolean isSelected() { selected.get() }
    void setSelected(boolean selected) { this.selected.set(selected) }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new ToggleSwitchSkin(this)
    }

    private static class ToggleSwitchSkin extends SkinBase<ToggleSwitch> {
        private final StackPane container = new StackPane()
        private final Rectangle background = new Rectangle(40, 20)
        private final Circle thumb = new Circle(8)
        private final TranslateTransition transition = new TranslateTransition(Duration.millis(150), thumb)

        ToggleSwitchSkin(ToggleSwitch control) {
            super(control)

            background.setArcWidth(20)
            background.setArcHeight(20)
            // Fallback colours; groovyfx.css sets the themed ones
            background.setFill(trackColour(control.isSelected()))
            background.getStyleClass().add("toggle-switch-track")

            thumb.setFill(Color.WHITE)
            thumb.getStyleClass().add("toggle-switch-thumb")
            thumb.setTranslateX(control.isSelected() ? 10 : -10)

            container.getChildren().addAll(background, thumb)
            getChildren().add(container)

            container.setOnMouseClicked {
                control.requestFocus()
                control.setSelected(!control.isSelected())
            }

            control.selectedProperty().addListener { obs, old, selected ->
                background.setFill(trackColour(selected))
                transition.setToX(selected ? 10 : -10)
                transition.playFromStart()
            }
        }

        private static Color trackColour(boolean selected) {
            Color.web(selected ? "#4caf50" : "#bdbdbd")
        }
    }
}
