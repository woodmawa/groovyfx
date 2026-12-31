/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.factory

import groovyx.javafx.components.PropertyItem
import groovyx.javafx.components.PropertySheet

/** {@code propertySheet(target:, undoManager:, onEdit:) { propertyItem(...) }}. */
class PropertySheetFactory extends AbstractNodeFactory {

    PropertySheetFactory() { super(PropertySheet) }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        def sheet = new PropertySheet()
        sheet.undoManager = attributes.remove('undoManager')
        sheet.onEdit = attributes.remove('onEdit') as Closure
        sheet.setTarget(attributes.remove('target') ?: value)
        sheet
    }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
        if (child instanceof PropertyItem) parent.getItems().add(child)
        else super.setChild(builder, parent, child)
    }

    /** {@code propertyItem('Name', property: 'name', category:, description:, type:, options:, editable:, validate:, read:, write:)}. */
    static class Item extends AbstractFXBeanFactory {

        Item() { super(PropertyItem, true) }

        @Override
        Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
            // all taken here: the default handling would run or drop the closures
            def item = new PropertyItem(new LinkedHashMap(attributes))
            attributes.clear()
            if (value != null) item.name = value.toString()
            item
        }
    }
}
