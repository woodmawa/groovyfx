/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import javafx.beans.InvalidationListener
import javafx.beans.property.ObjectProperty
import javafx.geometry.Pos
import javafx.scene.Node
import javafx.scene.control.Button
import javafx.scene.layout.HBox
import javafx.scene.layout.VBox
import javafx.scene.paint.Color
import javafx.scene.shape.Rectangle

/**
 * A button with the present colour under its icon, which opens a {@link ColorSelector}.
 *
 * <pre>{@code colorButton(icon: 'edit', title: 'Fill colour', onSelect: { colour -> surface.fillSelection(colour) })}</pre>
 *
 * <p>{@link #getSelector()} has the other settings, and {@link #addExtra} puts more choices under the swatches.
 * Style class: {@code groovyfx-color-button}</p>
 */
class ColorButton extends Button {

    final ColorSelector selector = new ColorSelector()
    final Popover popover = new Popover()
    private final VBox mark = new VBox(2d)
    private final Rectangle strip = new Rectangle(16, 4)

    /** Called with the colour that was chosen, or null for the default. */
    Closure onSelect

    ColorButton() {
        styleClass.add('groovyfx-color-button')
        strip.stroke = Color.gray(0.5, 0.6)
        strip.strokeWidth = 0.5
        mark.alignment = Pos.CENTER
        mark.children.add(strip)
        def box = new HBox(4d, mark, new Icon(iconName: 'expand', size: 9))
        box.alignment = Pos.CENTER
        setGraphic(box)
        def show = { strip.fill = getValue() ?: Color.TRANSPARENT } as InvalidationListener
        valueProperty().addListener(show)
        show.invalidated(null)
        popover.add(selector)
        selector.beforeDialog = { popover.hide() }
        selector.onSelect = { Color colour ->
            popover.hide()
            onSelect?.call(colour)
        }
        setOnAction { popover.toggle(this) }
    }

    void setIcon(Object icon) {
        mark.children.setAll(icon instanceof Node ? icon : new Icon(iconName: icon.toString(), size: 14), strip)
    }

    String getTitle() { selector.title }
    void setTitle(String title) {
        selector.title = title
        accessibleText = title
        tooltip = new javafx.scene.control.Tooltip(title)
    }

    /** Put something of your own between the swatches and the default. */
    void addExtra(Node node) { selector.addExtra(node) }

    Color getValue() { selector.getValue() }
    void setValue(Color colour) { selector.setValue(colour) }
    ObjectProperty<Color> valueProperty() { selector.valueProperty() }

    boolean getShowOpacity() { selector.showOpacity }
    void setShowOpacity(boolean show) { selector.showOpacity = show }
    boolean isAllowDefault() { selector.allowDefault }
    void setAllowDefault(boolean allow) { selector.allowDefault = allow }
    void setPalette(Object colours) { selector.setPalette(colours) }
}
