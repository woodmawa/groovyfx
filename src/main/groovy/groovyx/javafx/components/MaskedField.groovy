/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package groovyx.javafx.components

import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.scene.control.TextField
import javafx.scene.input.KeyEvent

/**
 * A text field that enforces a positional input mask.
 *
 * Mask characters:
 * <ul>
 *   <li>{@code #} — digit (0-9)</li>
 *   <li>{@code A} — letter (a-z, A-Z)</li>
 *   <li>{@code *} — any character</li>
 *   <li>Any other character — literal (displayed, not editable)</li>
 * </ul>
 *
 * Example: {@code mask: '##/##/####'} for a date field.
 *
 * Style class: {@code groovyfx-masked-field}
 */
class MaskedField extends TextField {

    private final StringProperty mask = new SimpleStringProperty(this, 'mask', '')

    MaskedField() {
        styleClass.add('groovyfx-masked-field')
        addEventFilter(KeyEvent.KEY_TYPED) { KeyEvent e ->
            handleKeyTyped(e)
        }
        maskProperty().addListener { obs, oldMask, newMask -> applyMaskTemplate(newMask) }
    }

    MaskedField(String mask) {
        this()
        setMask(mask)
    }

    private void handleKeyTyped(KeyEvent e) {
        String ch = e.character
        if (ch == null || ch.isEmpty() || ch == '\b') return

        String currentMask = getMask()
        if (!currentMask) return

        int pos = caretPosition
        if (pos >= currentMask.length()) {
            e.consume()
            return
        }

        // Advance past literal characters
        while (pos < currentMask.length() && !isEditablePosition(currentMask, pos)) {
            pos++
        }

        if (pos >= currentMask.length()) {
            e.consume()
            return
        }

        char maskChar = currentMask.charAt(pos)
        if (!charMatchesMask(ch.charAt(0), maskChar)) {
            e.consume()
        }
    }

    private boolean isEditablePosition(String mask, int pos) {
        char c = mask.charAt(pos)
        c == '#' || c == 'A' || c == '*'
    }

    private boolean charMatchesMask(char input, char maskChar) {
        switch (maskChar) {
            case '#': return Character.isDigit(input)
            case 'A': return Character.isLetter(input)
            case '*': return true
            default:  return false
        }
    }

    private void applyMaskTemplate(String mask) {
        if (!mask) { clear(); return }
        StringBuilder template = new StringBuilder()
        for (char c : mask.toCharArray()) {
            if (c == '#' || c == 'A' || c == '*') {
                template.append('_')
            } else {
                template.append(c)
            }
        }
        setText(template.toString())
        positionCaret(0)
    }

    String getMask() { mask.get() }
    void setMask(String m) { mask.set(m) }
    StringProperty maskProperty() { mask }
}
