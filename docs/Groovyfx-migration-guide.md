# GroovyFX Migration Guide

This document outlines **important changes and migration notes**
for users upgrading to the modern GroovyFX (JavaFX 27 / Groovy 6).

---

## Supported runtimes

### Before
- Java 8–11
- Groovy 2.x–3.x
- Older JavaFX versions

### Now
- Java **27** or later
- Groovy **6.x**
- OpenJFX **27.x**

Groovy 6 treats `val` as a keyword in declarations: a local variable called `val` that is
reassigned no longer compiles, so rename it.

JDK 27 no longer contains the `jdk.jsobject` module. If you use `WebView` or `HTMLEditor`, add
the JavaFX copy of it as shown in
[Getting Started](../src/docs/asciidoc/getting_started.adoc). Without it, the application fails to
start on the module path, and `HTMLEditor` crashes the JVM on the classpath.

---

## JavaFX initialization changes

### Previous behavior
- JavaFX initialized implicitly
- Use of Swing / JFXPanel in some cases
- Platform.exit() sometimes invoked during tests

### Current behavior
- JavaFX initialized explicitly via Platform.startup
- Startup is idempotent
- No Swing dependencies
- Platform.exit() is never called automatically

Impact:
- Tests are reliable and CI-friendly
- JavaFX lifecycle is predictable

---

## Container semantics fixes

Several controls previously accepted incorrect child structures.
These have been corrected to match JavaFX semantics.

| Control     | Correct behavior |
|-------------|------------------|
| TabPane     | children → tabs  |
| SplitPane  | children → items |
| Accordion  | children → panes |
| ToolBar    | children → items |
| ButtonBar  | children → buttons |
| ScrollPane | children → content |

Code relying on incorrect child routing must be updated.

---

## Items DSL changes

### Legacy (unsupported)
```groovy
listView {
    items('A', 'B')
}
```

### Current (supported)
```groovy
listView(items: ['A', 'B'])
```

Rationale:
- `items` is not a visual node
- Attribute-based assignment is consistent across controls

---

## Changes from 1.3.0 to 1.4.0

- `scene { }` adds the library's default stylesheet, ahead of your own. Use
  `scene(defaultStylesheet: false)` to keep a scene as it was.
- The ribbon's File menu no longer comes with sample items (Open, Save As, Print, Exit) that did
  nothing. Fill it with `backstage('File') { menuItem(...) }`.
- `components.action.Action` is deprecated and is now an `appsupport.Action`. Its `enabled` and
  `selected` are plain values: write `action.enabled = false` for `action.enabled.set(false)`, and use
  `enabledProperty()` to bind.
- A field and its error message in a `formLayout` now share one box in the grid's second column, so
  code that looked for the control among the form's direct children should use `form.fields`.
- `alert`, `confirm` and `prompt` are now methods of the builder. If a script has a method or an `id`
  with one of those names, give it another.

---

## Deprecated or removed behavior

- No reliance on internal JavaFX APIs
- No implicit wrapping of multiple content nodes
- No legacy Bintray / JCenter dependencies

---

## What did NOT change

- Core GroovyFX DSL style
- SceneGraphBuilder entry point
- Closure-based event handlers

---

## Migration strategy

1. Update Java, Groovy, and JavaFX versions
2. Update DSL usage to use attribute-based items
3. Review container usage for corrected semantics
4. Run test suite to validate behavior

---

## Getting help

If you encounter issues:
- Review contract tests for supported behavior
- Check DSL patterns documentation
- File an issue with a minimal reproducible example
