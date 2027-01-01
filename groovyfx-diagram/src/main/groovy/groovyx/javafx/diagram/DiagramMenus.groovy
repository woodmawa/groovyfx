/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import groovyx.javafx.appsupport.Action
import groovyx.javafx.appsupport.Dialogs
import groovyx.javafx.components.ColorPanel
import javafx.beans.InvalidationListener
import javafx.scene.control.ButtonType
import javafx.scene.control.ContextMenu
import javafx.scene.control.Dialog
import javafx.scene.control.Menu
import javafx.scene.control.MenuButton
import javafx.scene.control.MenuItem
import javafx.scene.control.SeparatorMenuItem
import javafx.scene.input.ContextMenuEvent
import javafx.scene.paint.Color
import javafx.scene.shape.Rectangle

/** Ready-made menus for a {@link DiagramSurface}. They act on whatever is selected. */
@CompileStatic
final class DiagramMenus {

    /** Pale enough for text to be read on them. */
    static final Map<String, Color> FILLS = named(White: '#ffffff', Grey: '#e4e7eb', Yellow: '#fff3b0', Amber: '#ffe2a8',
            Red: '#ffd0cc', Green: '#cdebc8', Blue: '#cfe2ff', Lilac: '#dccfff')

    /** Strong enough to be seen on a light or a dark diagram. */
    static final Map<String, Color> LINES = named(Grey: '#80868b', Amber: '#c77700', Red: '#d93025', Green: '#2e9e4f',
            Blue: '#3b82e0', Purple: '#8e5bd6')

    private DiagramMenus() {}

    private static Map<String, Color> named(Map<String, String> colours) {
        colours.collectEntries { String name, String web -> [name, Color.web(web)] }.asImmutable() as Map<String, Color>
    }

    /** Colours for the inside of the selected shapes. */
    static List<MenuItem> fillItems(DiagramSurface surface) {
        items(surface, 'Fill colour', FILLS, { Color c -> surface.fillSelection(c) }) { surface.selectedShapes.findResult { it.fill } }
    }

    /** Colours for the selected connectors and the outlines of the selected shapes. */
    static List<MenuItem> lineItems(DiagramSurface surface) {
        items(surface, 'Line colour', LINES, { Color c -> surface.strokeSelection(c) }) { surface.selection.findResult { it.stroke } }
    }

    private static List<MenuItem> items(DiagramSurface surface, String title, Map<String, Color> colours, Closure apply, Closure<Color> now) {
        List<MenuItem> items = []
        colours.each { String name, Color colour ->
            Rectangle sample = new Rectangle(20, 12, colour)
            sample.stroke = Color.GRAY
            MenuItem item = new MenuItem(name, sample)
            item.setOnAction { apply.call(colour) }
            items << item
        }
        MenuItem other = new MenuItem('More colours…')
        other.setOnAction {
            Color picked = ask(surface, title, now.call() ?: colours.values().first())
            if (picked != null) apply.call(picked)
        }
        MenuItem standard = new MenuItem('Default')
        standard.setOnAction { apply.call((Color) null) }
        items << new SeparatorMenuItem() << other << standard
        items
    }

    private static Color ask(DiagramSurface surface, String title, Color start) {
        ColorPanel panel = new ColorPanel()
        panel.showOpacity = false
        panel.value = start
        Dialog<ButtonType> dialog = new Dialog<>()
        dialog.title = title
        dialog.dialogPane.content = panel
        dialog.dialogPane.buttonTypes.addAll(ButtonType.OK, ButtonType.CANCEL)
        Dialogs.prepare(dialog, surface)
        dialog.showAndWait().orElse(null) == ButtonType.OK ? panel.value : null
    }

    /** A submenu that is only enabled while there is something selected to colour. */
    static Menu fillMenu(DiagramSurface surface) {
        Menu menu = new Menu('Fill colour')
        menu.items.addAll(fillItems(surface))
        whileUsable(surface) { boolean shapes, boolean any -> menu.disable = !shapes }
        menu
    }

    static Menu lineMenu(DiagramSurface surface) {
        Menu menu = new Menu('Line colour')
        menu.items.addAll(lineItems(surface))
        whileUsable(surface) { boolean shapes, boolean any -> menu.disable = !any }
        menu
    }

    /** The same menus as buttons for a toolbar. */
    static MenuButton fillButton(DiagramSurface surface) {
        MenuButton button = new MenuButton('Fill')
        button.items.addAll(fillItems(surface))
        whileUsable(surface) { boolean shapes, boolean any -> button.disable = !shapes }
        button
    }

    static MenuButton lineButton(DiagramSurface surface) {
        MenuButton button = new MenuButton('Line')
        button.items.addAll(lineItems(surface))
        whileUsable(surface) { boolean shapes, boolean any -> button.disable = !any }
        button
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
