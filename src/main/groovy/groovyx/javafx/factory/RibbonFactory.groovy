package groovyx.javafx.factory

import groovyx.javafx.components.Ribbon
import groovyx.javafx.components.RibbonBackstageButton
import groovyx.javafx.components.RibbonQuickAccessBar
import groovyx.javafx.components.RibbonTab

class RibbonFactory extends AbstractFXBeanFactory {
    RibbonFactory() { super(Ribbon) }

    @Override
    void setChild(Object parent, Object child) {
        if (child instanceof RibbonTab) {
            parent.tabs.add(child)
        } else if (child instanceof RibbonQuickAccessBar) {
            parent.setQuickAccess(child)
        } else if (child instanceof RibbonBackstageButton) {
            parent.setBackstage(child)
        }
    }
}
