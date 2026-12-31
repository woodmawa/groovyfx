package groovyx.javafx.components

import groovyx.javafx.appsupport.Action
import groovyx.javafx.appsupport.ActionBinding
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.scene.control.ToggleButton

/**
 * A toggle button with an {@link Icon}, given directly by {@code iconName} or taken from an
 * {@link Action}. Its selected state and the action's follow each other.
 */
class IconToggleButton extends ToggleButton {

    // Optional Action binding
    final ObjectProperty<Action> actionProperty = new SimpleObjectProperty<>(this, 'action')
    private ActionBinding binding

    private String iconName
    private Double iconSize

    IconToggleButton() { this(null, null) }

    IconToggleButton(String text, String iconName = null) {
        super(text)
        actionProperty.addListener { obs, old, action ->
            binding?.dispose()
            binding = action ? new ActionBinding(this, action, [skipName: getText() as boolean, skipIcon: true]) : null
            showIcon()
            action?.iconProperty()?.addListener { o, was, now -> if (getAction().is(action)) showIcon() }
        }
        setIconName(iconName)
    }

    void setAction(Action a) { actionProperty.set(a) }
    Action getAction() { actionProperty.get() }

    String getIconName() { iconName }
    void setIconName(String name) { iconName = name; showIcon() }

    Double getIconSize() { iconSize }
    void setIconSize(Double size) { iconSize = size; showIcon() }

    private void showIcon() {
        IconSupport.show(this, iconName ?: getAction()?.icon, iconSize)
    }
}
