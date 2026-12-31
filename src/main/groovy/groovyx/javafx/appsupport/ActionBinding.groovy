/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.appsupport

import groovyx.javafx.factory.ActionFactory
import javafx.beans.value.ChangeListener
import javafx.beans.value.ObservableValue
import javafx.event.ActionEvent
import javafx.event.EventHandler

/**
 * Keeps one control (button, toggle, menu item...) in step with an {@link Action} until disposed.
 *
 * <p>Text, tooltip, icon, accelerator and enabled state follow the action. The selected state goes
 * both ways, so ticking a check menu item also ticks the toolbar toggle that shares its action.</p>
 *
 * <p>Pass e.g. {@code [skipName: true]} to leave part of the control alone.</p>
 */
class ActionBinding {

    final Object control
    final Action action
    private final List<Closure> releases = []

    ActionBinding(Object control, Action action, Map skip = [:]) {
        this.control = control
        this.action = action

        if (!skip.skipOnAction && has('onActionProperty')) {
            EventHandler<ActionEvent> handler = { ActionEvent e -> action.fire(e) } as EventHandler<ActionEvent>
            control.onAction = handler
            releases << { if (control.onAction.is(handler)) control.onAction = null }
        }
        if (!skip.skipName && has('textProperty')) {
            follow(action.nameProperty()) { control.text = it }
        }
        if (!skip.skipDescription && has('tooltipProperty')) {
            follow(action.descriptionProperty()) { if (it || control.tooltip) ActionFactory.setTooltip(control, it) }
        }
        if (!skip.skipAccelerator && has('acceleratorProperty')) {
            follow(action.acceleratorProperty()) { control.accelerator = it }
        }
        if (!skip.skipIcon && has('graphicProperty')) {
            follow(action.iconProperty()) { if (it) ActionFactory.setIcon(control, it) }
        }
        if (!skip.skipSelected && has('selectedProperty')) {
            follow(action.selectedProperty()) { control.selected = it }
            follow(control.selectedProperty()) { action.selected = it }
        }
        if (!skip.skipEnabled && has('disableProperty')) {
            follow(action.enabledProperty()) { control.disable = !it }
        }
    }

    /** Stop following the action. The control keeps the state it has now. */
    void dispose() {
        releases*.call()
        releases.clear()
    }

    private boolean has(String property) {
        control.metaClass.respondsTo(control, property)
    }

    private void follow(ObservableValue source, Closure apply) {
        def listener = { obs, old, now -> apply(now) } as ChangeListener
        source.addListener(listener)
        releases << { source.removeListener(listener) }
        apply(source.value)
    }
}
