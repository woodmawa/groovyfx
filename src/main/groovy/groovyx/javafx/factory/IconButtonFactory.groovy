package groovyx.javafx.factory

import groovyx.javafx.appsupport.Action
import groovyx.javafx.components.IconButton

/**
 * {@code iconButton(name: 'save')}, {@code iconButton('Save', name: 'save')} or
 * {@code iconButton(saveAction)}.
 */
class IconButtonFactory extends AbstractNodeFactory {
    IconButtonFactory() {
        this(IconButton)
    }

    protected IconButtonFactory(Class buttonClass) {
        super(buttonClass)
    }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attrs) {
        // map DSL aliases to iconName
        def icon = attrs.remove('name') ?: attrs.remove('glyph')
        if (icon && !attrs.containsKey('iconName')) {
            attrs.iconName = icon
        }

        def button = super.newInstance(builder, name, value, attrs)
        if (value instanceof Action) button.action = value
        else if (value instanceof CharSequence) button.text = value.toString()
        return button
    }
}
