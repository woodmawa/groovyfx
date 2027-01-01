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
}