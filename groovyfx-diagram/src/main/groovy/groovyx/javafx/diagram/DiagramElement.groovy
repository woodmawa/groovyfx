/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import javafx.scene.paint.Color

/** Something on a {@link DiagramSurface} that can be selected: a shape or a connector. */
interface DiagramElement {

    String getId()

    boolean isSelected()

    /** The colour of the line or outline, or null to leave it to the stylesheet. */
    Color getStroke()
    void setStroke(Color colour)

    /** Lettering, line and corners. {@link DiagramLook#DEFAULT} leaves them all to the stylesheet; never null. */
    DiagramLook getLook()
    void setLook(DiagramLook look)

    /** Called by the surface. To select something, use {@link DiagramSurface#select}. */
    void setSelected(boolean selected)

    /** Whether a click at this point of the diagram picks the element up. */
    boolean hits(double x, double y, double tolerance)
}
