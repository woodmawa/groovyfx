package groovyx.javafx

import groovyx.javafx.components.Stepper
import groovyx.javafx.components.StepperStep
import spock.lang.Specification

class StepperSpec extends Specification {

    def "Stepper has correct style class"() {
        when:
        def stepper = new Stepper()

        then:
        stepper.styleClass.contains('groovyfx-stepper')
    }

    def "starts with currentIndex 0"() {
        when:
        def stepper = new Stepper()

        then:
        stepper.currentIndex == 0
    }

    def "addStep increases step count"() {
        given:
        def stepper = new Stepper()

        when:
        stepper.addStep(new StepperStep("Step 1"))
        stepper.addStep(new StepperStep("Step 2"))

        then:
        stepper.steps.size() == 2
    }

    def "next() advances to next step"() {
        given:
        def stepper = new Stepper()
        stepper.addStep(new StepperStep("Step 1"))
        stepper.addStep(new StepperStep("Step 2"))

        when:
        stepper.next()

        then:
        stepper.currentIndex == 1
    }

    def "next() on last step fires onComplete"() {
        given:
        def stepper = new Stepper()
        stepper.addStep(new StepperStep("Only step"))
        boolean completed = false
        stepper.onComplete = { completed = true }

        when:
        stepper.next()

        then:
        completed
    }

    def "previous() goes back"() {
        given:
        def stepper = new Stepper()
        stepper.addStep(new StepperStep("Step 1"))
        stepper.addStep(new StepperStep("Step 2"))
        stepper.setCurrentIndex(1)

        when:
        stepper.previous()

        then:
        stepper.currentIndex == 0
    }

    def "previous() does not go below 0"() {
        given:
        def stepper = new Stepper()
        stepper.addStep(new StepperStep("Step 1"))

        when:
        stepper.previous()

        then:
        stepper.currentIndex == 0
    }

    def "next() blocked by invalid step in linear mode"() {
        given:
        def stepper = new Stepper()
        def invalidStep = new StepperStep("Step 1")
        invalidStep.setValid(false)
        stepper.addStep(invalidStep)
        stepper.addStep(new StepperStep("Step 2"))

        when:
        stepper.next()

        then:
        stepper.currentIndex == 0
    }

    def "next() not blocked in non-linear mode"() {
        given:
        def stepper = new Stepper()
        stepper.linear = false
        def invalidStep = new StepperStep("Step 1")
        invalidStep.setValid(false)
        stepper.addStep(invalidStep)
        stepper.addStep(new StepperStep("Step 2"))

        when:
        stepper.next()

        then:
        stepper.currentIndex == 1
    }

    def "StepperStep label and valid properties"() {
        when:
        def step = new StepperStep("My Step")

        then:
        step.label == "My Step"
        step.valid == true
    }
}
