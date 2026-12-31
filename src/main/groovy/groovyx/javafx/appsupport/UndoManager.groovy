/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.appsupport

import groovy.transform.CompileStatic
import javafx.beans.property.ReadOnlyBooleanProperty
import javafx.beans.property.ReadOnlyBooleanWrapper
import javafx.beans.value.WritableValue
import javafx.scene.input.KeyCombination

/**
 * An undo and redo history.
 *
 * <pre>{@code
 * def history = new UndoManager()
 * history.execute('Rename', { item.name = 'New' }, { item.name = 'Old' })
 * history.change('Resize', shape.widthProperty(), 200)     // remembers the old value itself
 * history.group('Align') { ... several of the above ... }  // one step to undo
 *
 * button(history.undoAction)      // text, shortcut and enabled state follow the history
 * menuItem(history.redoAction)
 * }</pre>
 *
 * <p>Use it from the JavaFX application thread.</p>
 */
@CompileStatic
class UndoManager {

    /** Something that can be done and undone. */
    interface Command {
        void execute()
        void undo()
        String getDescription()
    }

    /** The oldest steps are forgotten beyond this many. */
    int limit = 200

    private final Deque<Step> done = new ArrayDeque<>()
    private final Deque<Step> undone = new ArrayDeque<>()
    private List<Command> openGroup
    private boolean running

    // The step that was on top when markSaved() was called; NEVER once that point is unreachable
    private static final Object NEVER = new Object()
    private Object savedAt = null

    private final ReadOnlyBooleanWrapper canUndo = new ReadOnlyBooleanWrapper(this, 'canUndo', false)
    private final ReadOnlyBooleanWrapper canRedo = new ReadOnlyBooleanWrapper(this, 'canRedo', false)
    private final ReadOnlyBooleanWrapper modified = new ReadOnlyBooleanWrapper(this, 'modified', false)

    final Action undoAction = historyAction('undo', 'Shortcut+Z') { undo() }
    final Action redoAction = historyAction('redo', 'Shortcut+Y') { redo() }

    UndoManager() { refresh() }

    /** Do the command now and remember it. Anything that was undone can no longer be redone. */
    void execute(Command command) { execute(command, null) }

    /**
     * As {@link #execute(Command)}, but consecutive commands with the same {@code mergeKey} become
     * one step to undo. Use it for a drag, or for typing in one field, and call {@link #endMerge()}
     * when the drag ends.
     */
    void execute(Command command, Object mergeKey) {
        if (running) {
            throw new IllegalStateException('A command cannot start another command. Use group to combine them.')
        }
        run { command.execute() }

        if (openGroup != null) {
            openGroup.add(command)
            return
        }
        undone.clear()
        Step top = done.peekLast()
        if (mergeKey != null && top != null && top.mergeKey == mergeKey && !savedAt.is(top)) {
            top.commands.add(command)
        } else {
            push(new Step(command.description, [command] as List<Command>, mergeKey))
        }
        refresh()
    }

    void execute(String description, Closure redo, Closure undo, Object mergeKey = null) {
        execute(new ClosureCommand(description, redo, undo), mergeKey)
    }

    /** Set a property (or any writable value) and remember the value it had. No step if it is the same. */
    void change(String description, WritableValue target, Object newValue, Object mergeKey = null) {
        Object oldValue = target.value
        if (oldValue == newValue) return
        execute(description, { target.setValue(newValue) }, { target.setValue(oldValue) }, mergeKey)
    }

    /**
     * Everything executed inside the closure becomes one step. If the closure fails, what it had
     * already done is undone before the failure is passed on.
     */
    void group(String description, Closure work) {
        if (openGroup != null) {   // already inside a group: just join it
            work.call()
            return
        }
        List<Command> commands = []
        openGroup = commands
        try {
            work.call()
        } catch (Throwable t) {
            run { commands.reverseEach { Command c -> c.undo() } }
            throw t
        } finally {
            openGroup = null
        }
        if (commands.isEmpty()) return
        undone.clear()
        push(new Step(description, commands, null))
        refresh()
    }

    /** The next command starts a new step, even if its merge key matches. */
    void endMerge() { done.peekLast()?.mergeKey = null }

    void undo() {
        if (done.isEmpty() || openGroup != null) return
        Step step = done.peekLast()
        run { step.commands.reverseEach { Command c -> c.undo() } }
        done.removeLast()
        step.mergeKey = null
        undone.addLast(step)
        refresh()
    }

    void redo() {
        if (undone.isEmpty() || openGroup != null) return
        Step step = undone.peekLast()
        run { step.commands.each { Command c -> c.execute() } }
        undone.removeLast()
        done.addLast(step)
        refresh()
    }

    /** Forget the whole history. The present state counts as saved. */
    void clear() {
        done.clear()
        undone.clear()
        markSaved()
    }

    /** Remember this point as saved: {@code modified} is false here, and again after undoing back to it. */
    void markSaved() {
        savedAt = done.peekLast()
        refresh()
    }

    boolean isCanUndo() { canUndo.get() }
    ReadOnlyBooleanProperty canUndoProperty() { canUndo.readOnlyProperty }

    boolean isCanRedo() { canRedo.get() }
    ReadOnlyBooleanProperty canRedoProperty() { canRedo.readOnlyProperty }

    boolean isModified() { modified.get() }
    ReadOnlyBooleanProperty modifiedProperty() { modified.readOnlyProperty }

    /** What can be undone, most recent first. */
    List<String> getUndoDescriptions() { done.collect { Step s -> s.description }.reverse() }

    private void push(Step step) {
        done.addLast(step)
        while (done.size() > Math.max(1, limit)) {
            Step dropped = done.removeFirst()
            // undoing everything now stops just after the dropped step, never before it
            if (savedAt == null) savedAt = NEVER
            else if (savedAt.is(dropped)) savedAt = null
        }
    }

    private void run(Closure work) {
        running = true
        try {
            work.call()
        } finally {
            running = false
        }
    }

    private void refresh() {
        canUndo.set(!done.isEmpty())
        canRedo.set(!undone.isEmpty())
        modified.set(!done.peekLast().is(savedAt))
        undoAction.enabled = canUndo.get()
        redoAction.enabled = canRedo.get()
        undoAction.name = done.isEmpty() ? 'Undo' : "Undo ${done.peekLast().description}".toString()
        redoAction.name = undone.isEmpty() ? 'Redo' : "Redo ${undone.peekLast().description}".toString()
    }

    private static Action historyAction(String id, String keys, Closure work) {
        Action action = new Action()
        action.id = id
        action.icon = id
        action.accelerator = KeyCombination.valueOf(keys)
        action.onAction = { work.call() }
        action
    }

    private static class Step {
        final String description
        final List<Command> commands
        Object mergeKey

        Step(String description, List<Command> commands, Object mergeKey) {
            this.description = description
            this.commands = commands
            this.mergeKey = mergeKey
        }
    }

    private static class ClosureCommand implements Command {
        final String description
        private final Closure redo
        private final Closure undo

        ClosureCommand(String description, Closure redo, Closure undo) {
            this.description = description
            this.redo = redo
            this.undo = undo
        }

        void execute() { redo.call() }
        void undo() { undo.call() }
    }
}
