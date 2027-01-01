/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.factory

import groovyx.javafx.components.EditTable

/** {@code editTable(rows:, onProblem:) { textColumn('Name', read:, write:) }}. */
class EditTableFactory extends AbstractNodeFactory {

    EditTableFactory() { super(EditTable) }

    @Override
    Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) { new EditTable() }

    @Override
    void setChild(FactoryBuilderSupport builder, Object parent, Object child) { }

    /** {@code textColumn}, {@code choiceColumn} and {@code checkColumn}. */
    static class Column extends AbstractFactory {
        private final String kind

        Column(String kind) { this.kind = kind }

        @Override
        boolean isLeaf() { true }

        @Override
        Object newInstance(FactoryBuilderSupport builder, Object name, Object value, Map attributes) {
            def table = builder.current
            if (!(table instanceof EditTable)) throw new IllegalArgumentException("A $name belongs in an editTable")
            def options = new LinkedHashMap(attributes)
            attributes.clear()
            table."${kind}Column"(options, value as String)
        }
    }
}
