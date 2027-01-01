/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.factory

/** For a control without children, whose attributes are all plain properties. */
class PlainNodeFactory extends AbstractNodeFactory {

    PlainNodeFactory(Class beanClass) { super(beanClass) }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        beanClass.getDeclaredConstructor().newInstance()
    }

    @Override
    boolean isLeaf() { true }
}
