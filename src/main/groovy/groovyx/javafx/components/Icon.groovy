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
            "expand" : "M7.41 8.59L12 13.17l4.59-4.58L18 10l-6 6-6-6 1.41-1.41z"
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
