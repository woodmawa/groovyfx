# GroovyFX — Claude Code Standing Orders
_Read this before any action. Non-negotiable._

---

## 1. Environment — Hard Constraints

| Fact | Rule |
|------|------|
| Windows project, Linux CC container | **No bash file access.** `/mnt/c/` does NOT exist. |
| Build tool | Claude may run Gradle builds, tests and demos (Will, 2026-12-31), through `groovy-filesystem:execute action=powershell` with `gradlew.bat`, or the AW `gradle-test-summary` flow for tests. If those tools are not in the session, do not build: say so. |
| File I/O | ALL reads and writes go through `groovy-filesystem` MCP tools only. |
| Execution | Use `groovy-filesystem:execute action=powershell` or `action=groovy` for any Windows-side scripting. `action=python` is available but see §5 for `{}` escaping. |
| Module system | Project uses JPMS (`module-info.java`). Any new package must be exported AND opened in `src/module-info/java/module-info.java` or runtime reflection will fail. |

---

## 2. Session Start Sequence — Do This First, Every Time

```
1. context_lifecycle  action=start
2. context_read       scope=project  action=context  groupId=groovyfx  knownHash=<last_stable_hash if provided>
3. context_read       scope=session  action=resume
```

Steps 2 and 3 load project conventions, parity gap state, component inventory, and prior
session decisions. **Skip these and you will repeat work or make mistakes that are already
documented.**

---

## 3. Critical Groovy / @CompileStatic Rules — Cheatsheet

Full detail in `.claude/groovy-compilestatic-pitfalls.md`. Minimum to hold in memory:

### 3.1 Map literals need explicit cast under @CompileStatic
```groovy
// WRONG — type inference fails, << operator breaks
results << [key: value]

// CORRECT — parentheses + cast, always
results << ([key: value] as Map<String, Object>)
result = ([key: val] as Map<String, Object>)
```

### 3.2 GString `${}` and `$var` — dangerous in shell/script contexts
When passing Groovy strings to `execute action=powershell` or `action=python`, any `${...}`
in the script body is interpolated by Groovy **before** the script runs. Use single-quoted
strings (`'...'`) for script literals, or write scripts to temp files.
- `action=powershell` uses `-File tempfile.ps1` — safe
- `action=python` uses temp `.py` file — safe  
- `action=bash` uses `-c script` inline — **braces will be eaten**

### 3.3 Trait abstract bridge — never call `registerFactory` directly in traits
Traits cannot call `FactoryBuilderSupport.registerFactory()` directly. The abstract bridge
method `abstract void registerFactory(String, Factory)` in each trait delegates to SGB.
Traits call `this.registerFactory(...)` — that resolves to the SGB override at runtime.

### 3.4 `@CompileStatic` on trait methods
All trait methods that access `getFactories()` or SGB internals must handle the
return type explicitly — Groovy's type inference across trait boundaries is weaker than
within a single class. Prefer explicit casts over `def`.

---

## 4. GroovyFX Project Conventions

### 4.1 Adding a new DSL component — checklist (always all 4 steps)
1. **Component** — `src/main/groovy/groovyx/javafx/components/MyComponent.groovy`
   - Extend `Control` (or appropriate JavaFX base)
   - Set `AccessibleRole` in constructor
   - Properties as `XxxProperty` with `getXxx()`/`setXxx()`/`xxxProperty()` triple
2. **Factory** — `src/main/groovy/groovyx/javafx/factory/MyComponentFactory.groovy`
   - Implement `groovy.util.AbstractFactory`
   - Override `newInstance()`, `setChild()` if it accepts child nodes
3. **Register** — `src/main/groovy/groovyx/javafx/builder/ControlRegistrations.groovy`
   - Add `registerFactory("myComponent", new MyComponentFactory())` in `registerComponentWidgets()`
4. **module-info.java** — if component is in a new package, add `exports` + `opens` to
   `src/module-info/java/module-info.java`

### 4.2 Trait structure — which trait owns what
| Trait | Owns |
|-------|------|
| `CoreRegistrations` | Pane/layout/scene/stage/tab/dialog |
| `ControlRegistrations` | All controls including new components — **this is where new registerFactory calls go** |
| `VisualRegistrations` | Shapes, effects, transforms |
| `MediaWebRegistrations` | WebView, media player |
| `AnimationRegistrations` | Timeline, transitions |
| `BlueprintSupport` | Blueprint record/replay; `buildBlueprintTypeIndex()` |
| `AddonSupport` | ServiceLoader SPI addon loading |
| `UtilityMethods` | Shared helpers used by multiple traits |

### 4.3 DSL keyword naming conventions
- Component name: `PascalCase` (class)
- DSL keyword: `camelCase` matching the class name minus the last word if it's "Factory"
- Factory class: `{ComponentName}Factory`
- Child items: singular of the parent concept — `step` for `stepper`, `crumb` for `breadcrumb`, `tag` for `tagInput`

### 4.4 Property triple pattern — every DSL-accessible property needs all three
```groovy
private final StringProperty label = new SimpleStringProperty(this, "label", "")
String getLabel() { label.get() }
void setLabel(String v) { label.set(v) }
StringProperty labelProperty() { label }
```

---

## 5. File Editing Rules

1. **Before every patch/replace** — run `file_read action=get_method` (or `range`) to get the
   current content AND the `file_content_hash`. Pass `expectedHash` on every write.
2. **Prefer `replace` over `patch`** for multi-line method edits. `replace` fails loudly if
   `oldText` not found. `patch` silently misaligns if line numbers have shifted.
3. **After any write** — immediately `range`-read the affected lines to verify brace balance
   before moving to the next edit.
4. **CRLF check before editing any pre-existing file** — run `file_read action=head` and
   check for `\r\n`. CRLF files: use `patch` with line numbers. LF files: use `replace`.
5. **Never sequential `replace` calls** on the same file without re-reading between them.
   Use `multi_replace` for multiple changes to the same file in one operation.

---

## 6. Session End

```
context_lifecycle action=end
```

Always call this. It indexes the session in SQLite and enables resumption next time.
