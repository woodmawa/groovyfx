package groovyx.javafx.components.palette

/**
 * Non-UI model class.
 * Not a JavaFX Node and does not require a SceneGraphBuilder factory.
 */

class PaletteItem {
    String id          // e.g. "class", "interface"
    String label       // UI text
    String icon        // optional iconName
    boolean enabled = true
    String tooltip
    /** Related tools, such as other kinds of line, that the entry opens to show. */
    List<PaletteItem> items = []
    /** Whether those are showing, and whether they stay so when another entry's are opened. The view keeps both up to date. */
    boolean expanded = false
    boolean pinned = false
    /** The one of itself and its related tools that was picked last, and so is offered first. Null is itself. */
    PaletteItem current
}