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

import javafx.beans.property.BooleanProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import javafx.css.PseudoClass
import javafx.geometry.Insets
import javafx.geometry.Pos
import javafx.scene.AccessibleRole
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.layout.BorderPane
import javafx.scene.layout.HBox
import javafx.scene.layout.Priority
import javafx.scene.layout.Region
import javafx.scene.layout.StackPane
import javafx.scene.layout.VBox

/**
 * A multi-step wizard (stepper) component.
 *
 * <p>DSL usage:</p>
 * <pre>{@code
 * stepper {
 *     step(label: "Account") { label("Step 1 content") }
 *     step(label: "Profile") { label("Step 2 content") }
 *     step(label: "Review")  { label("Step 3 content") }
 *     onComplete { println "Completed!" }
 * }
 * }</pre>
 *
 * Step indicators use CSS pseudo-classes {@code :completed}, {@code :active}, {@code :pending}.
 *
 * Style class: {@code groovyfx-stepper}
 */
class Stepper extends BorderPane {

    static final PseudoClass COMPLETED = PseudoClass.getPseudoClass('completed')
    static final PseudoClass ACTIVE    = PseudoClass.getPseudoClass('active')
    static final PseudoClass PENDING   = PseudoClass.getPseudoClass('pending')

    private final ObservableList<StepperStep> steps = FXCollections.observableArrayList()
    private final IntegerProperty currentIndex = new SimpleIntegerProperty(this, 'currentIndex', 0)
    private final BooleanProperty linear = new SimpleBooleanProperty(this, 'linear', true)
    private final ObjectProperty<Closure> onComplete = new SimpleObjectProperty<>(this, 'onComplete')

    private HBox stepIndicatorBar
    private StackPane contentArea
    private Button prevBtn
    private Button nextBtn

    Stepper() {
        setAccessibleRole(AccessibleRole.PAGE_TAB_LIST)
        styleClass.add('groovyfx-stepper')

        stepIndicatorBar = new HBox(8)
        stepIndicatorBar.alignment = Pos.CENTER
        stepIndicatorBar.padding = new Insets(12, 16, 12, 16)
        stepIndicatorBar.styleClass.add('groovyfx-stepper-header')

        contentArea = new StackPane()
        contentArea.styleClass.add('groovyfx-stepper-content')
        VBox.setVgrow(contentArea, Priority.ALWAYS)

        prevBtn = new Button('Previous')
        prevBtn.styleClass.add('groovyfx-stepper-prev')
        prevBtn.onAction = { previous() }

        nextBtn = new Button('Next')
        nextBtn.styleClass.add('groovyfx-stepper-next')
        nextBtn.onAction = { next() }

        Region spacer = new Region()
        HBox.setHgrow(spacer, Priority.ALWAYS)
        HBox navBar = new HBox(8, prevBtn, spacer, nextBtn)
        navBar.alignment = Pos.CENTER_RIGHT
        navBar.padding = new Insets(12, 16, 12, 16)
        navBar.styleClass.add('groovyfx-stepper-nav')

        VBox centerBox = new VBox(contentArea, navBar)
        VBox.setVgrow(contentArea, Priority.ALWAYS)

        top = stepIndicatorBar
        center = centerBox

        currentIndex.addListener { obs, old, newVal -> refreshUI() }
    }

    /** Add a step; called by {@code StepperStepFactory.setChild}. */
    void addStep(StepperStep step) {
        steps.add(step)
        refreshUI()
    }

    /** Advance to the next step. Fires {@code onComplete} closure on the last step. */
    void next() {
        int idx = getCurrentIndex()
        if (getLinear()) {
            StepperStep step = idx < steps.size() ? steps[idx] : null
            if (step && !step.getValid()) return
        }
        if (idx < steps.size() - 1) {
            setCurrentIndex(idx + 1)
        } else {
            Closure handler = getOnComplete()
            if (handler) handler.call()
        }
    }

    /** Go back to the previous step. */
    void previous() {
        int idx = getCurrentIndex()
        if (idx > 0) setCurrentIndex(idx - 1)
    }

    private void refreshUI() {
        stepIndicatorBar.children.clear()
        int idx = getCurrentIndex()

        for (int i = 0; i < steps.size(); i++) {
            StepperStep step = steps[i]

            Label circle = new Label(String.valueOf(i + 1))
            circle.styleClass.add('groovyfx-stepper-circle')
            circle.pseudoClassStateChanged(COMPLETED, i < idx)
            circle.pseudoClassStateChanged(ACTIVE,    i == idx)
            circle.pseudoClassStateChanged(PENDING,   i > idx)

            Label lbl = new Label(step.getLabel())
            lbl.styleClass.add('groovyfx-stepper-label')

            VBox indicator = new VBox(4, circle, lbl)
            indicator.alignment = Pos.CENTER
            stepIndicatorBar.children.add(indicator)

            if (i < steps.size() - 1) {
                Region sep = new Region()
                sep.styleClass.add('groovyfx-stepper-separator')
                HBox.setHgrow(sep, Priority.ALWAYS)
                sep.minHeight = 2
                stepIndicatorBar.children.add(sep)
            }
        }

        contentArea.children.clear()
        if (idx < steps.size() && steps[idx].getContent() != null) {
            contentArea.children.add(steps[idx].getContent())
        }

        prevBtn.setDisable(idx == 0)
        nextBtn.setText(idx == steps.size() - 1 ? 'Finish' : 'Next')
    }

    ObservableList<StepperStep> getSteps() { steps }

    int getCurrentIndex() { currentIndex.get() }
    void setCurrentIndex(int v) { currentIndex.set(v) }
    IntegerProperty currentIndexProperty() { currentIndex }

    boolean getLinear() { linear.get() }
    void setLinear(boolean v) { linear.set(v) }
    BooleanProperty linearProperty() { linear }

    Closure getOnComplete() { onComplete.get() }
    void setOnComplete(Closure v) { onComplete.set(v) }
    ObjectProperty<Closure> onCompleteProperty() { onComplete }
}
