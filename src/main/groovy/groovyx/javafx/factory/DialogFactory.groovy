/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.factory

import groovyx.javafx.appsupport.Dialogs
import groovyx.javafx.components.FormDialog
import javafx.scene.Node

/**
 * {@code dialog(title:, header:, buttons:, result:, owner:) { content }}, shown with {@code open()}.
 */
class DialogFactory extends AbstractFXBeanFactory {

    DialogFactory() { super(FormDialog, false) }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        def dialog = new FormDialog()
        dialog.title = attributes.remove('title') ?: value?.toString()
        dialog.headerText = attributes.remove('header')
        def buttons = attributes.remove('buttons')
        if (buttons) dialog.setButtons(buttons as List)
        dialog.answer = attributes.remove('result') as Closure
        def owner = attributes.remove('owner')
        if (owner) Dialogs.prepare(dialog, owner)
        dialog
    }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
        if (child instanceof Node) parent.add(child)
    }
}
