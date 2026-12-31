/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.factory

import groovyx.javafx.components.Popover
import javafx.event.ActionEvent
import javafx.scene.Node
import javafx.scene.control.ButtonBase

/**
 * {@code popover(title:, position:, anchor:) { content }}. The anchor is the enclosing node unless given.
 */
class PopoverFactory extends AbstractFXBeanFactory {

    PopoverFactory() { super(Popover, false) }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        def popover = new Popover()
        popover.title = attributes.remove('title') ?: value?.toString()
        def position = attributes.remove('position')
        if (position) popover.position = position.toString()
        popover.anchorNode = attributes.remove('anchor') as Node
        popover
    }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
        if (child instanceof Node) parent.add(child)
    }

    @Override
    void setParent(FactoryBuilderSupport builder, Object parent, Object popover) {
        if (!(parent instanceof Node) || popover.anchorNode) return
        popover.anchorNode = parent
        if (parent instanceof ButtonBase) {
            parent.addEventHandler(ActionEvent.ACTION) { popover.toggle() }
        }
    }
}
