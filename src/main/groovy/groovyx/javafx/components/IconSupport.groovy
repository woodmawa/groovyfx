package groovyx.javafx.components

import groovyx.javafx.factory.ActionFactory
import javafx.scene.control.Labeled

/** What the two icon buttons share. */
class IconSupport {

    /** Shows a built-in icon, SVG path data or an image on the control, or clears it when there is none. */
    static void show(Labeled control, String icon, Double size) {
        if (!icon) {
            control.graphic = null
        } else if (icon ==~ /(?i).+\.(png|gif|jpe?g|bmp)/) {
            ActionFactory.setIcon(control, icon)
        } else {
            def graphic = new Icon(iconName: icon)
            if (size != null) graphic.size = size
            control.graphic = graphic
        }
    }
}
