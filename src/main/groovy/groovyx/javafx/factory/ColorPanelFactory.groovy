/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.factory

import javafx.scene.paint.Color

/** {@code colorPanel(value:, palette:, showOpacity:)} and {@code colorField}, {@code colorSelector} and {@code colorButton} with the same attributes. */
class ColorPanelFactory extends AbstractNodeFactory {

    ColorPanelFactory(Class beanClass) { super(beanClass) }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        def node = beanClass.getDeclaredConstructor().newInstance()
        if (attributes.containsKey('showOpacity')) node.setShowOpacity(attributes.remove('showOpacity') as boolean)
        def palette = attributes.remove('palette')
        if (palette) node.setPalette(palette instanceof Map && !(node.respondsTo('setPalette', Collection)) ? palette : palette as List)
        def colour = attributes.containsKey('value') ? attributes.remove('value') : value
        if (colour != null) node.setValue(colour instanceof Color ? colour : Color.web(colour.toString()))
        node
    }

    @Override
    boolean isLeaf() { true }
}
