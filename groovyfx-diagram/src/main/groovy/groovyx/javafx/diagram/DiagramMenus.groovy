/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import groovyx.javafx.appsupport.Action
import groovyx.javafx.components.ColorButton
import groovyx.javafx.components.ColorSelector
import javafx.beans.InvalidationListener
import javafx.beans.value.ChangeListener
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.ContextMenu
import javafx.scene.control.CustomMenuItem
import javafx.scene.control.Menu
import javafx.scene.control.MenuItem
import javafx.scene.control.SeparatorMenuItem
import javafx.scene.input.ContextMenuEvent
import javafx.scene.paint.Color

/** Ready-made menus for a {@link DiagramSurface}. They act on whatever is selected. */
@CompileStatic
final class DiagramMenus {

    private DiagramMenus() {}

    /** A submenu that is only enabled while there is something selected to colour. */
    static Menu fillMenu(DiagramSurface surface) {
        Menu menu = new Menu('Fill colour')
        menu.items.add(inMenu(fillSelector(surface)))
        whileUsable(surface) { boolean shapes, boolean any -> menu.disable = !shapes }
        menu
    }

    static Menu lineMenu(DiagramSurface surface) {
        Menu menu = new Menu('Line colour')
        menu.items.add(inMenu(lineSelector(surface)))
        whileUsable(surface) { boolean shapes, boolean any -> menu.disable = !any }
        menu
    }

    /** The same as buttons for a toolbar. */
    static ColorButton fillButton(DiagramSurface surface) {
        ColorButton button = new ColorButton(icon: 'fill', title: 'Fill colour', text: 'Fill')
        setUpFill(button.selector, surface)
        button.selector.onSelect = { Color c -> button.popover.hide(); fill(surface, c, button.selector) }
        follow(surface) { button.value = firstFill(surface) }
        whileUsable(surface) { boolean shapes, boolean any -> button.disable = !shapes }
        button
    }

    static ColorButton lineButton(DiagramSurface surface) {
        ColorButton button = new ColorButton(icon: 'stroke', title: 'Line colour', text: 'Line')
        button.onSelect = { Color c -> surface.strokeSelection(c) }
        follow(surface) { button.value = surface.selection.findResult { DiagramElement e -> e.stroke } }
        whileUsable(surface) { boolean shapes, boolean any -> button.disable = !any }
        button
    }

    // ---- colours

    private static ColorSelector fillSelector(DiagramSurface surface) {
        ColorSelector selector = new ColorSelector(title: 'Fill colour')
        setUpFill(selector, surface)
        selector.onSelect = { Color c -> fill(surface, c, selector) }
        follow(surface) { selector.value = firstFill(surface) }
        selector
    }

    private static ColorSelector lineSelector(DiagramSurface surface) {
        ColorSelector selector = new ColorSelector(title: 'Line colour')
        selector.onSelect = { Color c -> surface.strokeSelection(c) }
        follow(surface) { selector.value = surface.selection.findResult { DiagramElement e -> e.stroke } }
        selector
    }

    private static Color firstFill(DiagramSurface surface) { DiagramLooks.solid(surface.selectedShapes.findResult { DiagramShape s -> s.fill }) }

    /** What a fill offers besides its colour. */
    private static void setUpFill(ColorSelector selector, DiagramSurface surface) {
        CheckBox match = new CheckBox('Change line colour to match')
        match.id = 'matchLine'
        selector.addExtra(match)
        Button more = new Button('Gradient and transparency\u2026')
        more.styleClass.setAll('button', 'groovyfx-colour-command')
        more.maxWidth = Double.MAX_VALUE
        more.setOnAction {
            selector.beforeDialog?.call()
            DiagramLooks.askFade(surface)
        }
        selector.children.add(more)
    }

    private static void fill(DiagramSurface surface, Color colour, ColorSelector selector) {
        CheckBox match = (CheckBox) selector.lookup('#matchLine') ?: (CheckBox) selector.children.find { it.id == 'matchLine' }
        DiagramLooks.fill(surface, colour, match.selected)
    }

    private static MenuItem inMenu(ColorSelector selector) {
        CustomMenuItem item = new CustomMenuItem(selector, false)     // a click between the swatches leaves it open
        Closure close = {
            ContextMenu menu = item.parentPopup
            while (menu?.ownerWindow instanceof ContextMenu) menu = (ContextMenu) menu.ownerWindow
            menu?.hide()
        }
        selector.beforeDialog = close
        Closure choose = selector.onSelect
        selector.onSelect = { Color c -> close.call(); choose.call(c) }
        item
    }

    /** Run now, and whenever the selection or anything on the surface changes. */
    private static void follow(DiagramSurface surface, Closure update) {
        InvalidationListener listener = { update.call() } as InvalidationListener
        surface.selection.addListener(listener)
        surface.revisionProperty().addListener({ a, b, c -> update.call() } as ChangeListener<Number>)
        update.call()
    }

    private static void whileUsable(DiagramSurface surface, Closure update) {
        Closure now = { update.call(!surface.selectedShapes.isEmpty(), !surface.selection.isEmpty()) }
        surface.selection.addListener({ now.call() } as InvalidationListener)
        now.call()
    }

    /**
     * Show a menu on a right click, or the keyboard's menu key: colours, grouping, stacking, delete.
     * Returns it so that more can be added.
     */
    static ContextMenu install(DiagramSurface surface) {
        ContextMenu menu = new ContextMenu()
        menu.items.addAll(fillMenu(surface), lineMenu(surface), new SeparatorMenuItem(),
                item(surface.groupAction), item(surface.ungroupAction), item(surface.toFrontAction), item(surface.toBackAction),
                new SeparatorMenuItem(), item(surface.deleteAction), item(surface.selectAllAction))
        surface.addEventHandler(ContextMenuEvent.CONTEXT_MENU_REQUESTED) { ContextMenuEvent e ->
            menu.hide()
            menu.show(surface, e.screenX, e.screenY)
            e.consume()
        }
        surface.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_PRESSED) { menu.hide() }
        menu
    }

    private static MenuItem item(Action action) {
        MenuItem item = new MenuItem()
        item.textProperty().bind(action.nameProperty())
        item.disableProperty().bind(action.enabledProperty().not())
        // The surface answers to the keys itself, so an accelerator here would only run things twice
        item.setOnAction { action.fire() }
        item
    }
}
