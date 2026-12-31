/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.appsupport

import javafx.scene.control.Alert
import javafx.scene.control.ButtonBar
import javafx.scene.control.ButtonType
import javafx.scene.control.Dialog
import javafx.scene.control.TextInputDialog
import javafx.scene.Node
import javafx.stage.Window

/**
 * Messages and questions. In the DSL these are {@code alert}, {@code confirm} and {@code prompt}.
 *
 * <p>All of them wait for the answer, belong to the window in use, and take its stylesheets.
 * Options: {@code title}, {@code header}, {@code owner} (a window, or any node in it).</p>
 */
final class Dialogs {

    private static final Map<String, ButtonType> STANDARD = [
            ok    : ButtonType.OK, cancel: ButtonType.CANCEL, yes: ButtonType.YES, no: ButtonType.NO,
            close : ButtonType.CLOSE, apply: ButtonType.APPLY, finish: ButtonType.FINISH,
            next  : ButtonType.NEXT, previous: ButtonType.PREVIOUS].asImmutable()

    private Dialogs() {}

    /** Show a message. Extra option {@code type}: information (default), warning or error. */
    static void alert(Map options = [:], Object message) {
        messageDialog(options, message, options.type ?: 'information', ['OK']).showAndWait()
    }

    /**
     * Ask before doing something. True only when the first button was pressed.
     * Extra option {@code buttons}, such as {@code ['Delete', 'Cancel']}; {@code ['OK', 'Cancel']} by default.
     */
    static boolean confirm(Map options = [:], Object message) {
        def dialog = messageDialog(options, message, options.type ?: 'confirmation', options.buttons ?: ['OK', 'Cancel'])
        def accept = dialog.buttonTypes[0]
        dialog.showAndWait().orElse(null).is(accept)
    }

    /** Ask for a line of text. Null when cancelled. Extra option {@code value}: the text to start with. */
    static String prompt(Map options = [:], Object message) {
        def dialog = new TextInputDialog(options.value?.toString() ?: '')
        dialog.contentText = message?.toString()
        dialog.headerText = options.header
        dialog.title = options.title ?: 'Question'
        prepare(dialog, options.owner)
        dialog.showAndWait().orElse(null)
    }

    static Alert messageDialog(Map options, Object message, Object type, List buttons) {
        def dialog = new Alert(Alert.AlertType.valueOf(type.toString().toUpperCase()), message?.toString(),
                buttonTypes(buttons) as ButtonType[])
        if (options.title) dialog.title = options.title
        dialog.headerText = options.header
        prepare(dialog, options.owner)
        dialog
    }

    /** The first button accepts, so it answers to Enter; "Cancel" and the like answer to Escape. */
    static List<ButtonType> buttonTypes(List buttons) {
        if (!buttons) throw new IllegalArgumentException('A dialog needs at least one button')
        buttons.withIndex().collect { button, i ->
            if (button instanceof ButtonType) return button
            STANDARD[button.toString().toLowerCase()] ?:
                    new ButtonType(button.toString(), i == 0 ? ButtonBar.ButtonData.OK_DONE : ButtonBar.ButtonData.OTHER)
        }
    }

    /** Give a dialog an owner, if it has none, and the owner's look. */
    static void prepare(Dialog dialog, Object owner = null) {
        if (dialog.owner == null) {
            def window = owner instanceof Node ? owner.scene?.window : owner
            window = window ?: Window.windows.find { it.focused } ?: Window.windows.find { it.showing }
            // a menu or popover closes when the dialog opens, so belong to the window beneath it
            while (window instanceof javafx.stage.PopupWindow) window = window.ownerWindow
            if (window) dialog.initOwner(window as Window)
        }
        Theme.copy(dialog.owner?.scene, dialog.dialogPane.stylesheets)
    }
}
