package groovyx.javafx.components.palette

/**
 * Non-UI model class.
 * Not a JavaFX Node and does not require a SceneGraphBuilder factory.
 */

class PaletteGroup {
    boolean collapsible = true
    boolean expanded = true
    String label
    String icon        // optional, shown in the header
    /** Stays open when another section is opened. The view keeps this, and expanded, up to date. */
    boolean pinned = false
    List<PaletteItem> items = []
}