package groovyx.javafx.components

import javafx.scene.control.MenuButton

/**
 * The Ribbon's "File" menu. Fill it with menu items, usually built from actions:
 * <pre>{@code
 * ribbon {
 *     backstage('File') {
 *         menuItem(openAction)
 *         menuItem(saveAction)
 *     }
 * }
 * }</pre>
 */
class RibbonBackstageButton extends MenuButton {

    RibbonBackstageButton() {
        super("File")
        getStyleClass().addAll("ribbon-backstage", "ribbon-header-holder")
        setFocusTraversable(false)
    }
}
