/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.components

import groovy.transform.CompileStatic

/**
 * Formatted text as a small, safe part of HTML: paragraphs, headings, lists, tables, links, fonts and colours.
 *
 * <p>{@link #clean} keeps that and drops the rest. Scripts, pictures, frames and anything else that could run or
 * fetch something go, so text from a file someone else made can be shown in a web view.</p>
 */
@CompileStatic
final class SimpleHtml {

    private static final Set<String> TAGS = ['p', 'br', 'b', 'strong', 'i', 'em', 'u', 's', 'strike', 'sub', 'sup', 'font', 'span', 'div',
            'h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'ul', 'ol', 'li', 'blockquote', 'hr', 'a', 'code', 'pre',
            'table', 'thead', 'tbody', 'tr', 'td', 'th'] as Set<String>
    /** These go together with what is inside them. */
    private static final Set<String> HIDDEN = ['head', 'script', 'style', 'title', 'iframe', 'object', 'noscript', 'template', 'svg', 'math', 'textarea', 'select'] as Set<String>
    private static final Set<String> ATTRIBUTES = ['align', 'dir', 'color', 'face', 'size', 'colspan', 'rowspan', 'border'] as Set<String>
    private static final Set<String> STYLES = ['color', 'background-color', 'font-family', 'font-size', 'font-weight', 'font-style',
            'text-align', 'text-decoration', 'text-indent', 'margin-left', 'vertical-align', 'list-style-type'] as Set<String>

    private SimpleHtml() {}

    /** What is inside the body, with only what is allowed. Null and text that shows nothing give an empty string. */
    static String clean(String html) {
        if (!html) return ''
        StringBuilder out = new StringBuilder()
        String hiding = null
        (html =~ /(?s)<!--.*?-->|<\/?[a-zA-Z][^>]*>|<|[^<]+/).each { Object found ->
            String token = found.toString()
            def tag = token =~ /(?s)^<(\/?)([a-zA-Z][a-zA-Z0-9]*)(.*)>$/
            if (!tag.matches()) {
                if (hiding == null && !token.startsWith('<!--')) out << (token == '<' ? '&lt;' : token)
                return
            }
            boolean end = tag.group(1) == '/'
            String name = tag.group(2).toLowerCase(Locale.ROOT)
            if (hiding != null) {
                if (end && name == hiding) hiding = null
            } else if (name in HIDDEN) {
                if (!end && !tag.group(3).trim().endsWith('/')) hiding = name
            } else if (name in TAGS) {
                out << (end ? "</$name>" : "<$name${attributes(tag.group(3))}>")
            }
        }
        String kept = out.toString().trim()
        plain(kept).isBlank() && !kept.contains('<hr') ? '' : kept
    }

    private static String attributes(String text) {
        StringBuilder out = new StringBuilder()
        (text =~ /(?s)([a-zA-Z-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'>]+))/).each { Object m ->
            List<String> part = (List<String>) m
            String name = part[1].toLowerCase(Locale.ROOT), value = (part[2] ?: part[3] ?: part[4] ?: '').trim()
            if (name == 'style') value = style(value)
            else if (name == 'href') value = value ==~ /(?i)(https?:|mailto:)[^\s"'<>]+/ ? value : ''
            else if (!(name in ATTRIBUTES) || !(value ==~ /[\w\s#%.,'-]+/)) value = ''
            if (value) out << " $name=\"$value\""
        }
        out.toString()
    }

    private static String style(String text) {
        text.replace('&quot;', "'").split(';').collect { String s -> s.trim() }.findAll { String s ->
            int colon = s.indexOf(':')
            colon > 0 && s.substring(0, colon).trim().toLowerCase(Locale.ROOT) in STYLES &&
                    s.substring(colon + 1) ==~ /[\w\s#%.,()'-]+/ && !(s =~ /(?i)url\s*\(|expression/).find()
        }.join('; ')
    }

    /** The words alone, with a line for each paragraph. */
    static String plain(String html) {
        if (!html) return ''
        html.replaceAll(/(?i)<br[^>]*>|<\/(p|div|li|h[1-6]|tr|blockquote)>/, '\n').replaceAll(/(?s)<[^>]*>/, '')
                .replace('&nbsp;', ' ').replace('\u00a0', ' ').replace('&lt;', '<').replace('&gt;', '>').replace('&quot;', '"').replace('&#39;', "'").replace('&amp;', '&')
                .trim()
    }
}
