# Groovy @CompileStatic & GString Pitfalls — Reference

_Read this when you encounter compile errors under @CompileStatic, or before writing
any Groovy code that uses map literals, closures with type parameters, or GStrings
in shell/script contexts._

---

## 1. @CompileStatic — Map Literal Type Inference

### The problem
Under `@CompileStatic`, Groovy cannot infer `Map<String, Object>` from a map literal
that contains mixed value types. The `<<` operator then fails with a deeply nested type
error (`GroovyCastException` or a compile-time type mismatch).

### The rule — always wrap + cast with parentheses
```groovy
// WRONG — will not compile under @CompileStatic
Map<String, Object> result = [key: "value", count: 42]
results << [key: "value", count: 42]

// CORRECT — parentheses required; 'as' without them binds to only the last value
Map<String, Object> result = ([key: "value", count: 42] as Map<String, Object>)
results << ([key: "value", count: 42] as Map<String, Object>)
```

Why parentheses? Without them, `[key: "value", count: 42] as Map<String, Object>` is
parsed as `[key: "value", count: (42 as Map<String, Object>)]` — the cast binds to the
last value only.

### Lists of maps — every element needs the cast
```groovy
// WRONG
List<Map<String, Object>> rows = [[a: 1], [b: 2]]

// CORRECT
List<Map<String, Object>> rows = [
    ([a: 1] as Map<String, Object>),
    ([b: 2] as Map<String, Object>)
]
```

---

## 2. @CompileStatic — Closure Return Types

### The problem
`@CompileStatic` does not infer the return type of a closure assigned to a variable.
Groovy infers `Closure<Object>` which then fails when the closure is passed to a method
expecting `Closure<Boolean>` etc.

### The rule — annotate the closure parameter type explicitly
```groovy
// WRONG — @CompileStatic can't verify this
def predicate = { String s -> s.length() > 3 }
list.findAll(predicate)

// CORRECT
Closure<Boolean> predicate = { String s -> s.length() > 3 }
list.findAll(predicate)
```

---

## 3. @CompileStatic — Dynamic Dispatch via `respondsTo` / `hasProperty`

### The problem
`@CompileStatic` prohibits calls to `respondsTo()`, `hasProperty()`, and `metaClass`
because these are dynamic at compile time. Code that uses these for factory introspection
must be guarded or moved outside `@CompileStatic` scope.

### The rule — use `@CompileDynamic` locally or try/catch
```groovy
// Option A: annotate the one method that needs dynamic dispatch
@CompileDynamic
private Class getBeanClass(factory) {
    factory?.respondsTo('getBeanClass') ? factory.getBeanClass() : null
}

// Option B: wrap in try/catch (BlueprintSupport pattern already uses this)
try {
    def factories = this.getRegisteredFactories()
    factories?.each { String name, factory ->
        if (factory?.respondsTo('getBeanClass') || factory?.hasProperty('beanClass')) {
            // ...
        }
    }
} catch (Exception ignored) {
    // fall back to static index
}
```

---

## 4. GString Interpolation — Shell and Script Contexts

### The problem
Groovy GStrings (`"..."`) eagerly interpolate `${expression}` and `$variable` at the point
the string is evaluated, **not** when it is used. When building shell scripts or Python
scripts as string literals in Groovy code, this causes:
- `{}` in Python dict literals / f-strings / set comprehensions being stripped
- PowerShell variable references `$var` being replaced with empty string
- `${env:PATH}` in PowerShell being expanded (or failing) at Groovy compile time

### The rules

**Rule 1 — Use single-quoted strings for script literals**
```groovy
// WRONG — Groovy interpolates ${name} before Python sees it
String script = "print(f'Hello {name}')"

// CORRECT — single quotes: no interpolation
String script = 'print(f"Hello {name}")'
```

**Rule 2 — When you need Groovy variable substitution AND script braces, escape or separate**
```groovy
// Escape braces that belong to the script language (Python)
String name = "World"
String script = "greeting = 'Hello'\nprint(greeting)"  // avoid braces entirely
// OR: build the script string in parts using single-quote blocks
String script = 'data = {' + "'key': '" + groovyVar + "'}"
```

**Rule 3 — For powershell, always use the temp-file approach (already implemented)**
`ExecuteService.doPowershell()` writes to a temp `.ps1` file and uses `-File`. This is the
correct pattern. Never revert to `-Command`.

**Rule 4 — For python, always use the temp-file approach (already implemented)**
`ExecuteService.doPython()` writes to a temp `.py` file and invokes `python <file>`.
This is the correct pattern. Never revert to `-c`.

---

## 5. Trait Compilation — Common Mistakes

### 5.1 Abstract method resolution in traits
Traits in GroovyFX declare `abstract void registerFactory(String, Factory)` to bridge to
`FactoryBuilderSupport`. The abstract method **must** be declared in each trait that calls
`registerFactory`. Without it, `@CompileStatic` cannot resolve the call.

```groovy
// Each trait that calls registerFactory must declare:
abstract void registerFactory(String name, Factory factory)
abstract void registerFactory(String name, String group, Factory factory)
```

### 5.2 Trait `this` reference under @CompileStatic
Within a trait, `this` resolves to the implementing class at runtime. But under
`@CompileStatic`, calling a method declared `abstract` in the same trait is fine. Calling
a method that only exists on the concrete class (SGB) is not visible to the trait — use
an abstract declaration for any such bridge method.

### 5.3 Property access across trait boundaries
Traits cannot access `private` fields of the implementing class. Use `protected` or provide
an abstract getter in the trait:
```groovy
// In trait — declare what you need
abstract boolean isInitialized()
abstract Stage getPrimaryStage()
```

---

## 6. JPMS / module-info.java — Required for Every New Package

### The rule
Every new package that contains:
- Classes used by external code → needs `exports groovyx.javafx.yourpackage`
- Classes whose properties/methods are accessed via Groovy reflection/DSL → needs `opens groovyx.javafx.yourpackage to org.apache.groovy`
- Classes used by JavaFX reflection (FXML, CSS, skin) → needs `opens groovyx.javafx.yourpackage to javafx.graphics, javafx.fxml`

### Current exports (as of v1.3.0)
```java
exports groovyx.javafx;
exports groovyx.javafx.beans;
exports groovyx.javafx.builder;
exports groovyx.javafx.components;
exports groovyx.javafx.components.action;
exports groovyx.javafx.spi;
exports groovyx.javafx.appsupport;

opens groovyx.javafx            to javafx.graphics, javafx.fxml, org.apache.groovy;
opens groovyx.javafx.beans      to org.apache.groovy;
opens groovyx.javafx.builder    to org.apache.groovy;
opens groovyx.javafx.components to javafx.graphics, javafx.fxml, org.apache.groovy;
opens groovyx.javafx.appsupport to org.apache.groovy;
```

### Missing opens = runtime failure, not compile failure
The module compiler will NOT warn you if `opens` is missing. The failure happens at runtime
when Groovy tries to reflectively set a property on a component instance:
`InaccessibleObjectException: Unable to make field ... accessible: module org.groovyfx
does not open groovyx.javafx.components to org.apache.groovy`

---

## 7. File Editing Discipline — Patch vs Replace

### When to use `replace`
- Replacing a complete method body (you have the whole old text)
- Single string substitution that is unique in the file
- Changing an import or a constant value

### When to use `patch`
- Inserting lines at a specific position
- Replacing a line range where you know exact line numbers (verified with `get_method`)
- CRLF files (where `replace` will silently fail to match `\r\n` with `\n`)

### CRLF detection before editing
```
file_read action=head path=<file> options.lines=5
```
If the response content contains `\r\n` (visible as blank lines between every line in some
viewers, or as `\r` in raw output), the file is CRLF. Use `patch`. If LF, use `replace`.

### The post-edit verification rule
After EVERY write, immediately read back the affected region:
```
file_read action=range path=<file> options.startLine=<N> options.maxLines=20
```
Check: brace balance, no duplicate section headers, correct indentation.
Catching a problem now costs one tool call. Catching it at compile time costs a full
rebuild cycle plus debugging.

---

## 8. Common Compile Error → Root Cause Map

| Error message | Root cause | Fix |
|---------------|-----------|-----|
| `Cannot call ... with arguments [LinkedHashMap]` | Map literal not cast under @CompileStatic | Wrap in `()` and cast |
| `groovy.lang.MissingMethodException: No signature of method ... is applicable for argument types: (LinkedHashMap)` | Same — runtime version | Same fix |
| `InaccessibleObjectException: does not open ... to org.apache.groovy` | Missing `opens` in module-info.java | Add opens for the package |
| `InaccessibleObjectException: does not export ...` | Missing `exports` in module-info.java | Add exports for the package |
| `Cannot resolve symbol 'registerFactory'` in trait | Missing abstract bridge declaration | Add `abstract void registerFactory(String, Factory)` to trait |
| Patch applied but wrong lines changed | Line numbers shifted after previous edit | Re-read file with `get_method` before every patch |
| `replace` returns `not found` | CRLF file, `\r\n` vs `\n` mismatch | Use `patch` with line numbers instead |
| Python script braces stripped or `SyntaxError: '(' was never closed` | GString interpolation ate `{}` | Ensure python execution uses temp-file path (already in ExecuteService) |
