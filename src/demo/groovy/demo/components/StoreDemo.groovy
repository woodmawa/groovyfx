package demo.components

import groovyx.javafx.GroovyFX
import groovyx.javafx.Store
import javafx.beans.binding.Bindings

import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Demonstrates the GroovyFX reactive Store API.
 * Shows reducers, dispatch, select (derived values), and subscribe.
 */
GroovyFX.start {
    // --- Set up the store ---
    def appStore = new Store([count: 0, messages: []])

    appStore.addReducer("increment") { s -> s + [count: s.count + 1] }
    appStore.addReducer("decrement") { s -> s + [count: s.count - 1] }
    appStore.addReducer("reset")     { s -> [count: 0, messages: s.messages] }
    appStore.addReducer("addMsg")    { s, msg -> s + [messages: s.messages + msg] }

    // Derived selector — updates whenever state changes
    def countText = appStore.select { "Count: ${it.count}".toString() }
    def msgCount  = appStore.select { "Messages: ${it.messages.size()}".toString() }

    // Subscribe for side effects
    appStore.subscribe { state ->
        if (state.count == 10) println "Reached 10!"
    }

    // --- Build the UI ---
    stage(title: "Store API Demo", width: 400, height: 350, show: true) {
        scene {
            vbox(padding: 15, spacing: 12) {
                label(text: "Reactive Store Demo", style: "-fx-font-size: 16; -fx-font-weight: bold")

                def countLabel = label(text: "Count: 0")
                countLabel.textProperty().bind(
                    Bindings.createStringBinding({ countText.value }, countText)
                )

                def msgLabel = label(text: "Messages: 0")
                msgLabel.textProperty().bind(
                    Bindings.createStringBinding({ msgCount.value }, msgCount)
                )

                hbox(spacing: 8) {
                    button(text: "+", onAction: { appStore.dispatch("increment") })
                    button(text: "-", onAction: { appStore.dispatch("decrement") })
                    button(text: "Reset", onAction: { appStore.dispatch("reset") })
                    button(text: "Add Msg", onAction: {
                        def time = LocalTime.now().format(DateTimeFormatter.ofPattern('HH:mm:ss'))
                        appStore.dispatch("addMsg", "Message at $time")
                    })
                }

                label(text: "State JSON:")
                def stateLabel = label(text: "{}")
                stateLabel.wrapText = true
                appStore.subscribe { state ->
                    javafx.application.Platform.runLater {
                        stateLabel.text = "count=${state.count}, msgs=${state.messages.size()}"
                    }
                }
            }
        }
    }
}
