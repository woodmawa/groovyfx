/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic
import javafx.scene.input.DataFormat

/** Something dropped on the surface, or placed there with {@link DiagramSurface#armPlace}. */
@CompileStatic
class DiagramDrop {
    /** What was dropped. From a {@code paletteView} it is the id of the item. */
    Object data
    /** The format it came in, or null if it was placed with a click. */
    DataFormat format
    double x
    double y
    /** The top shape under the pointer, or null. The inside of a frame doesn't count as being over it. */
    DiagramShape target
    /** The frames around the point, from the back of the stacking order to the front. */
    List<DiagramFrame> frames = []
}
