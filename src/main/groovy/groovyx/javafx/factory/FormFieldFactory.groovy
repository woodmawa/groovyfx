package groovyx.javafx.factory

import groovyx.javafx.components.FormField
import groovyx.javafx.components.FormLayout
import javafx.scene.Node

/**
 * {@code field(label:, required:, validate:, name:) { control }} inside a {@code formLayout}.
 */
class FormFieldFactory extends AbstractFXBeanFactory {

    FormFieldFactory() {
        super(FormField, false) // leaf=false so field { } works
    }

    @Override
    boolean isLeaf() { false }

    @Override
    boolean isHandlesNodeChildren() { true }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attrs) {
        def field = new FormField()
        field.label = attrs.remove('label') ?: value?.toString()
        field.validate = attrs.remove('validate') as Closure   // taken here: fxAttributes drops it
        field
    }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) {
        if (parent instanceof FormField && child instanceof Node) {
            parent.content = (Node) child
        }
    }

    @Override
    void onNodeCompleted(FactoryBuilderSupport builder, Object parent, Object node) {
        def field = (FormField) node
        if (parent instanceof FormLayout && field.label && field.content) parent.addField(field)
    }
}
