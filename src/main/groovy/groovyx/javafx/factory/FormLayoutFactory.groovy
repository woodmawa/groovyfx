package groovyx.javafx.factory

import groovyx.javafx.components.FormLayout

/**
 * {@code formLayout(responsive:, breakpoint:, validateOn:, validate:) { field(...) { } }}.
 * The fields add themselves, see {@link FormFieldFactory}.
 */
class FormLayoutFactory extends AbstractFXBeanFactory {

    FormLayoutFactory() {
        super(FormLayout)
    }

    @Override
    boolean isLeaf() { false }

    @Override
    boolean isHandlesNodeChildren() { true }  // <-- critical for setChild routing

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        def form = (FormLayout) super.newInstance(builder, name, value, attributes)
        form.formCheck = attributes.remove('validate') as Closure   // taken here: fxAttributes drops it
        form
    }
}
