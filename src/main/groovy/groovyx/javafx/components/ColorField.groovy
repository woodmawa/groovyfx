/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import javafx.beans.property.ObjectProperty
import javafx.scene.control.Button
import javafx.scene.paint.Color
import javafx.scene.shape.Rectangle

/**
 * A button that shows a colour and opens a {@link ColorPanel} to change it.
 *
 * <pre>{@code colorField(value: Color.TOMATO, showOpacity: false)}</pre>
 *
 * <p>{@link #getPanel()} is the panel, for its palette and other settings.
 * Style class: {@code groovyfx-color-field}</p>
 */
class ColorField extends Button {

    final ColorPanel panel = new ColorPanel()
    final Popover popover = new Popover()

    ColorField() {
        styleClass.add('groovyfx-color-field')
        def sample = new Rectangle(28, 14)
        sample.stroke = Color.GRAY
        sample.fillProperty().bind(valueProperty())
        setGraphic(sample)
        setAlignment(javafx.geometry.Pos.CENTER_LEFT)
        valueProperty().addListener { o, before, now -> setText(now ? ColorPanel.toHex(now as Color) : 'None') }
        setText(ColorPanel.toHex(getValue()))
        popover.add(panel)
        setOnAction { popover.toggle(this) }
    }

    Color getValue() { panel.value }
    void setValue(Color colour) { panel.value = colour }
    ObjectProperty<Color> valueProperty() { panel.valueProperty() }

    boolean getShowOpacity() { panel.showOpacity }
    void setShowOpacity(boolean show) { panel.showOpacity = show }

    void setPalette(Collection colours) { panel.setPalette(colours) }
}
