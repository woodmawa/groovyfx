/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

import groovy.transform.CompileStatic

/** Where a shape is, and the size it was given. A width or height of -1 follows the shape's content. */
@CompileStatic
record ShapeGeometry(double x, double y, double width, double height) {}
