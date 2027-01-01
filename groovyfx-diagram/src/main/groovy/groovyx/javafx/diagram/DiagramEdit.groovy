/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic

/** One finished edit, passed to {@code onEdit}. */
@CompileStatic
class DiagramEdit {
    String description
    List<DiagramElement> added = []
    List<DiagramElement> removed = []
    /** Moved, resized, reconnected, bent, grouped. */
    List<DiagramElement> changed = []
    boolean reordered
}
