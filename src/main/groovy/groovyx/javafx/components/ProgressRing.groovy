/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2025 the original author or authors.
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
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.scene.AccessibleRole
import javafx.scene.control.ProgressIndicator
import javafx.scene.layout.StackPane

/**
 * A declarative progress ring / spinner wrapper around {@code ProgressIndicator}.
 *
 * <pre>{@code
 * progressRing()                          // indeterminate spinner
 * progressRing(progress: 0.75)            // 75% ring
 * progressRing(ringStyle: "spinner")      // explicit spinner variant
 * }</pre>
 *
 * CSS style classes applied to the inner {@code ProgressIndicator}:
 * <ul>
 *   <li>{@code progress-ring} — default ring style</li>
 *   <li>{@code progress-spinner} — when {@code ringStyle = "spinner"}</li>
 * </ul>
 *
 * Outer style class: {@code groovyfx-progress-ring}
 */
class ProgressRing extends StackPane {

    private final DoubleProperty progress = new SimpleDoubleProperty(this, 'progress', -1.0)
    private final StringProperty ringStyle = new SimpleStringProperty(this, 'ringStyle', 'ring')
    private final DoubleProperty radius = new SimpleDoubleProperty(this, 'radius', 24.0)

    private final ProgressIndicator indicator

    ProgressRing() {
        setAccessibleRole(AccessibleRole.PROGRESS_INDICATOR)
        indicator = new ProgressIndicator(-1.0)
        indicator.styleClass.add('progress-ring')
        children.add(indicator)
        styleClass.add('groovyfx-progress-ring')

        indicator.progressProperty().bind(progress)
        indicator.prefWidthProperty().bind(radius.multiply(2))
        indicator.prefHeightProperty().bind(radius.multiply(2))

        ringStyle.addListener { obs, old, newVal ->
            indicator.styleClass.removeAll('progress-ring', 'progress-spinner')
            indicator.styleClass.add(newVal == 'spinner' ? 'progress-spinner' : 'progress-ring')
        }
    }

    double getProgress() { progress.get() }
    void setProgress(double v) { progress.set(v) }
    DoubleProperty progressProperty() { progress }

    String getRingStyle() { ringStyle.get() }
    void setRingStyle(String v) { ringStyle.set(v) }
    StringProperty ringStyleProperty() { ringStyle }

    double getRadius() { radius.get() }
    void setRadius(double v) { radius.set(v) }
    DoubleProperty radiusProperty() { radius }
}
