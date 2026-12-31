package groovyx.javafx.components.action

import javafx.event.ActionEvent
import javafx.event.EventHandler

/**
 * The older name for an action, kept so existing code compiles. It is now an ordinary
 * {@link groovyx.javafx.appsupport.Action}, so it also works with buttons and menu items.
 *
 * <p>{@code enabled} and {@code selected} are plain values here now; use {@code enabledProperty()}
 * and {@code selectedProperty()} to bind them.</p>
 *
 * @deprecated use {@link groovyx.javafx.appsupport.Action}, or {@code fxaction} in the DSL
 */
@Deprecated
class Action extends groovyx.javafx.appsupport.Action {

    private Closure handler

    String getText() { getName() }
    void setText(String text) { setName(text) }

    Closure getHandler() { handler }
    void setHandler(Closure handler) {
        this.handler = handler
        setOnAction(handler == null ? null : { ActionEvent e ->
            handler.maximumNumberOfParameters == 0 ? handler.call() : handler.call(e)
        } as EventHandler<ActionEvent>)
    }
}
