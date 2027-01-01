/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2021 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package groovyx.javafx.components

import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.geometry.Bounds
import javafx.geometry.Pos
import javafx.scene.layout.StackPane
import javafx.scene.paint.Color
import javafx.scene.paint.Paint
import javafx.scene.shape.FillRule
import javafx.scene.shape.SVGPath

/**
 * A modern Icon component that supports SVG paths.
 *
 * DSL:
 *   icon(name: "info", size: 24, fill: Color.DODGERBLUE)
 *   icon(path: "check")   // alias for name
 *   icon(iconName: "add")
 */
class Icon extends StackPane {

    private final SVGPath svg = new SVGPath()

    private final StringProperty iconName = new SimpleStringProperty(this, "iconName")
    private final ObjectProperty<Paint> fill = new SimpleObjectProperty<>(this, "fill", Color.BLACK)
    private final DoubleProperty size = new SimpleDoubleProperty(this, "size", 16d)

    // NOTE: These must be full, valid JavaFX SVGPath 'content' strings.
    private static final Map<String, String> LIBRARY = [
            // Material-ish (valid as JavaFX SVGPath content)
            "check"  : "M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z",
            "add"    : "M19 13H13V19H11V13H5V11H11V5H13V11H19z",
            "info"   : "M11 7H13V9H11z M11 11H13V17H11z M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2z",
            "warning": "M1 21H23L12 2 1 21z M13 18H11V16H13z M13 14H11V10H13z",
            // Material Design icons, Apache License 2.0
            "close"  : "M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z",
            "save"   : "M17 3H5c-1.11 0-2 .9-2 2v14c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V7l-4-4zm-5 16c-1.66 0-3-1.34-3-3s1.34-3 3-3 3 1.34 3 3-1.34 3-3 3zm3-10H5V5h10v4z",
            "open"   : "M10 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2h-8l-2-2z",
            "edit"   : "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04c.39-.39.39-1.02 0-1.41l-2.34-2.34c-.39-.39-1.02-.39-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z",
            "delete" : "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z",
            "undo"   : "M12.5 8c-2.65 0-5.05.99-6.9 2.6L2 7v9h9l-3.62-3.62c1.39-1.16 3.16-1.88 5.12-1.88 3.54 0 6.55 2.31 7.6 5.5l2.37-.78C21.08 11.03 17.15 8 12.5 8z",
            "redo"   : "M18.4 10.6C16.55 8.99 14.15 8 11.5 8c-4.65 0-8.58 3.03-9.96 7.22L3.9 16c1.05-3.19 4.05-5.5 7.6-5.5 1.95 0 3.73.72 5.12 1.88L13 16h9V7l-3.6 3.6z",
            "search" : "M15.5 14h-.79l-.28-.27C15.41 12.59 16 11.11 16 9.5 16 5.91 13.09 3 9.5 3S3 5.91 3 9.5 5.91 16 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z",
            "clock"  : "M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm.5-13H11v6l5.25 3.15.75-1.23-4.5-2.67z",
            "expand" : "M7.41 8.59L12 13.17l4.59-4.58L18 10l-6 6-6-6 1.41-1.41z",
            // Drawn for GroovyFX: diagrams and editing
            "zoomIn": "M10 3a7 7 0 1 0 0 14a7 7 0 1 0 0 -14z M10 5a5 5 0 1 1 0 10a5 5 0 1 1 0 -10z M14.5 15.9l1.4 -1.4l5.6 5.6l-1.4 1.4z M9 7h2v2h2v2h-2v2h-2v-2h-2v-2h2z",
            "zoomOut": "M10 3a7 7 0 1 0 0 14a7 7 0 1 0 0 -14z M10 5a5 5 0 1 1 0 10a5 5 0 1 1 0 -10z M14.5 15.9l1.4 -1.4l5.6 5.6l-1.4 1.4z M7 9h6v2h-6z",
            "zoomToFit": "M3 3h6v2h-4v4h-2z M15 3h6v6h-2v-4h-4z M3 15h2v4h4v2h-6z M19 15h2v6h-6v-2h4z M8 8h8v8h-8z",
            "grid": "M3 3h18v2h-18z M3 11h18v2h-18z M3 19h18v2h-18z M3 5h2v14h-2z M11 5h2v14h-2z M19 5h2v14h-2z",
            "pointer": "M6 2v17l4.5 -4.2l2.8 6.4l2.6 -1.1l-2.8 -6.3h6z",
            "toFront": "M8 8h13v13h-13z M3 3h12v3h-2v-1h-8v8h1v2h-3z",
            "toBack": "M8 8h13v13h-13z M10 10v9h9v-9z M3 3h12v3h-9v9h-3z",
            "group": "M5 5h9v9h-9z M7 7v5h5v-5z M10 10h9v9h-9z M12 12v5h5v-5z M1 1h4v4h-4z M1 19h4v4h-4z M19 1h4v4h-4z M19 19h4v4h-4z",
            "ungroup": "M2 2h9v9h-9z M4 4v5h5v-5z M13 13h9v9h-9z M15 15v5h5v-5z",
            "selectAll": "M3 3h4v2h-4z M10 3h4v2h-4z M17 3h4v2h-4z M3 19h4v2h-4z M10 19h4v2h-4z M17 19h4v2h-4z M3 5h2v2h-2z M19 5h2v2h-2z M3 10h2v4h-2z M19 10h2v4h-2z M3 17h2v2h-2z M19 17h2v2h-2z M8 8h8v8h-8z",
            "box": "M3 5h18v14h-18z M5 7v10h14v-10z",
            "ellipse": "M12 5a9 7 0 1 0 0 14a9 7 0 1 0 0 -14z M12 7a7 5 0 1 1 0 10a7 5 0 1 1 0 -10z",
            "frame": "M3 4h18v16h-18z M4.5 5.5v13.0h15.0v-13.0z M4.5 5.5h7v4h-7z",
            "line": "M3.3 19.3l16 -16l1.4 1.4l-16 16z",
            "arrow": "M3.3 19.3L16.6 6H10V4H20V14H18V7.4L4.7 20.7z",
            "elbow": "M3 5h10v12h4v-3l5 4l-5 4v-3h-6v-12h-8z",
            "fill": "M12 2.5C9 7 5.5 10.6 5.5 14.6a6.5 6.5 0 0 0 13 0C18.5 10.6 15 7 12 2.5z",
            "stroke": "M4 13L14 3l4 4L8 17H4z M3 19h18v3h-18z",
            "copy": "M8 7h12v14h-12z M10 9v10h8v-10z M4 3h11v2h-9v12h-2z",
            "paste": "M5 4h4v-2h6v2h4v17h-14z M7 6v13h10v-13h-2v2h-6v-2z",
            "note": "M4 3h12l4 4v14h-16z M6 5v14h12v-10h-4v-4z",
            "pin": "M8 2h8v2h-1v6l3 3v2h-5v7h-2v-7h-5v-2l3 -3v-6h-1z"
    ].asImmutable()

    /** The names that can be used instead of SVG path data. */
    static Set<String> getBuiltInNames() { LIBRARY.keySet() }
    static boolean isBuiltIn(String name) { LIBRARY.containsKey(name) }

    Icon() {
        alignment = Pos.CENTER
        children.add(svg)

        svg.styleClass.add("icon-shape")
        fill.addListener { _, _, n -> useFill() }
        svg.fillRule = FillRule.NON_ZERO

        // Keep the control itself sized; makes layout predictable in VBox/HBox/etc.
        // Also makes it easier to click/align if you later add tooltips etc.
        size.addListener { _, _, n ->
            double s = (n as Number).doubleValue()
            setMinSize(s, s)
            setPrefSize(s, s)
            setMaxSize(s, s)
            rescaleToFit()
        }
        // initialize size box
        double s0 = size.get()
        setMinSize(s0, s0)
        setPrefSize(s0, s0)
        setMaxSize(s0, s0)

        iconName.addListener { _, _, n ->
            String key = n as String
            if (key && LIBRARY.containsKey(key)) {
                svg.content = LIBRARY[key]
            } else {
                // Allow passing raw SVG path data directly via iconName/path/name
                svg.content = key ?: ""
            }
            rescaleToFit()
        }
    }

    // --- Primary API ---
    StringProperty iconNameProperty() { iconName }
    String getIconName() { iconName.get() }
    void setIconName(String name) { iconName.set(name) }

    ObjectProperty<Paint> fillProperty() { fill }
    Paint getFill() { fill.get() }
    void setFill(Paint p) {
        fill.set(p)
        useFill()
    }

    /** Without a fill of its own, an icon takes its colour from the stylesheet. */
    private void useFill() {
        svg.styleClass.remove("icon-shape")
        svg.fill = fill.get()
    }

    DoubleProperty sizeProperty() { size }
    double getSize() { size.get() }
    void setSize(double v) { size.set(v) }

    /** Set raw SVG path content directly. */
    void setContent(String content) {
        svg.content = content ?: ""
        rescaleToFit()
    }

    // --- DSL aliases ---
    String getPath() { getIconName() }
    void setPath(String p) { setIconName(p) }

    String getName() { getIconName() }
    void setName(String n) { setIconName(n) }

    // --- internals ---
    private void rescaleToFit() {
        // If content is empty/invalid, bounds can be 0; avoid divide-by-zero.
        Bounds b = svg.layoutBounds
        double w = b?.width ?: 0d
        double h = b?.height ?: 0d
        if (w <= 0d || h <= 0d) {
            svg.scaleX = 1d
            svg.scaleY = 1d
            return
        }

        double s = size.get()
        // Fit inside square, leaving a tiny padding so strokes/edges don’t clip.
        double pad = Math.max(1d, s * 0.06d)
        double target = Math.max(1d, s - pad)

        double scale = Math.min(target / w, target / h)
        svg.scaleX = scale
        svg.scaleY = scale
    }
}
