/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

/** Something on a {@link DiagramSurface} that can be selected: a shape or a connector. */
interface DiagramElement {

    String getId()

    boolean isSelected()

    /** Called by the surface. To select something, use {@link DiagramSurface#select}. */
    void setSelected(boolean selected)

    /** Whether a click at this point of the diagram picks the element up. */
    boolean hits(double x, double y, double tolerance)
}
