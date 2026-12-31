/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.geometry.Bounds
import javafx.geometry.Rectangle2D
import javafx.scene.AccessibleRole
import javafx.scene.Node
import javafx.scene.control.Label
import javafx.scene.layout.VBox
import javafx.stage.Popup
import javafx.stage.PopupWindow
import javafx.stage.Screen

/**
 * A small panel that opens beside a control and closes on Escape or a click elsewhere.
 *
 * <pre>{@code
 * button('Filter') {
 *     popover(title: 'Filter by', position: 'bottom') { checkBox('Open only') }
 * }
 * }</pre>
 *
 * <p>Inside a button it opens when the button is pressed. Anywhere else, call {@link #toggle()} or
 * {@link #open(Node)}. {@code position} is bottom, top, left or right; where there is no room
 * the opposite side is used.</p>
 *
 * <p>Style classes: {@code groovyfx-popover}, {@code groovyfx-popover-title}.</p>
 */
class Popover extends Popup {

    private static final double GAP = 4
    private static final Map<String, String> OPPOSITE = [bottom: 'top', top: 'bottom', left: 'right', right: 'left']

    private final StringProperty title = new SimpleStringProperty(this, 'title')
    private final Label titleLabel = new Label()
    private final VBox panel = new VBox()
    private String position = 'bottom'

    /** The node it opens beside, unless {@link #open(Node)} names another. */
    Node anchorNode

    Popover() {
        // setters and getters throughout: PopupWindow has private fields with the same names
        setAutoHide(true)
        setHideOnEscape(true)
        setAnchorLocation(PopupWindow.AnchorLocation.CONTENT_TOP_LEFT)   // leaves the shadow out
        panel.styleClass.add('groovyfx-popover')
        panel.accessibleRole = AccessibleRole.PARENT
        panel.accessibleTextProperty().bind(title)
        titleLabel.styleClass.add('groovyfx-popover-title')
        titleLabel.textProperty().bind(title)
        titleLabel.visibleProperty().bind(title.isNotEmpty())
        titleLabel.managedProperty().bind(titleLabel.visibleProperty())
        panel.children.add(titleLabel)
        getContent().add(panel)
    }

    void add(Node node) { panel.children.add(node) }

    VBox getPanel() { panel }

    void open(Node beside = anchorNode) {
        if (beside?.scene?.window == null) {
            throw new IllegalStateException('A popover needs an anchor that is on screen')
        }
        Bounds at = beside.localToScreen(beside.layoutBounds)
        show(beside, at.minX, at.maxY + GAP)
        place(at)   // its size is only known once it is showing
    }

    void toggle(Node beside = anchorNode) {
        if (isShowing()) hide() else open(beside)
    }

    private void place(Bounds at) {
        double w = panel.layoutBounds.width, h = panel.layoutBounds.height
        Rectangle2D area = (Screen.getScreensForRectangle(at.minX, at.minY, at.width, at.height)[0] ?: Screen.primary).visualBounds
        def spots = [
                bottom: [at.minX, at.maxY + GAP], top: [at.minX, at.minY - h - GAP],
                right : [at.maxX + GAP, at.minY], left: [at.minX - w - GAP, at.minY]]
        def fits = { String side ->
            def (x, y) = spots[side]
            side in ['top', 'bottom'] ? y >= area.minY && y + h <= area.maxY : x >= area.minX && x + w <= area.maxX
        }
        def side = fits(position) || !fits(OPPOSITE[position]) ? position : OPPOSITE[position]
        def (x, y) = spots[side]
        setAnchorX(Math.max(area.minX, Math.min(x as double, area.maxX - w)))
        setAnchorY(Math.max(area.minY, Math.min(y as double, area.maxY - h)))
    }

    String getPosition() { position }
    void setPosition(String side) {
        def wanted = side?.toLowerCase()
        if (!OPPOSITE.containsKey(wanted)) {
            throw new IllegalArgumentException("Unknown popover position '$side'. Use one of ${OPPOSITE.keySet()}")
        }
        position = wanted
    }

    String getTitle() { title.get() }
    void setTitle(String text) { title.set(text) }
    StringProperty titleProperty() { title }
}
