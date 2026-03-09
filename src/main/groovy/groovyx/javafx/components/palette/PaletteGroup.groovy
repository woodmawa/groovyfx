package groovyx.javafx.components.palette

/**
 * Non-UI model class.
 * Not a JavaFX Node and does not require a SceneGraphBuilder factory.
 */

class PaletteGroup {
    boolean collapsible = true
    boolean expanded = true
    String label
    List<PaletteItem> items = []
}