package groovyx.javafx.factory

import groovyx.javafx.components.RibbonBackstageButton
import javafx.scene.control.MenuItem

/** {@code backstage('File') { menuItem(openAction) ... }}: the script's items replace the sample ones. */
class RibbonBackstageFactory extends AbstractFXBeanFactory {
    RibbonBackstageFactory() { super(RibbonBackstageButton) }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
        def button = super.newInstance(builder, name, value, attributes)
        if (value instanceof CharSequence) button.text = value.toString()
        button
    }

    @Override
    void setChild(Object parent, Object child) {
        if (child instanceof MenuItem) {
            parent.items.add(child)
        }
    }
}
