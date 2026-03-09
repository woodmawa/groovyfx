# groovy-swing Dependency Audit

**Date audited:** 2026-03-09  
**Version:** 1.1.0  
**Status:** TRACKED — not removed in v1.1, targeted for v1.2

## Summary

The `groovy-swing` dependency is present in `build.gradle` solely because
`SceneGraphBuilder extends FactoryBuilderSupport`, and `FactoryBuilderSupport`
is declared in the `groovy-swing` module.

## Evidence

Grep for `groovy.swing` or `SwingBuilder` in `src/main/groovy`:

| File | Usage |
|------|-------|
| `SceneGraphBuilder.groovy` | `class SceneGraphBuilder extends FactoryBuilderSupport` (line 82) |
| `factory/CollectionFactory.groovy` | **No import** — already a custom replacement, comment only |

No actual `groovy.swing.*` imports exist in production source. The
dependency is entirely structural via inheritance.

## Path to removal (v1.2)

1. Extract a `GroovyFXBuilderSupport` abstract base class that reimplements
   the parts of `FactoryBuilderSupport` that GroovyFX actually uses.
2. Change `SceneGraphBuilder` to extend `GroovyFXBuilderSupport`.
3. Remove `groovy-swing` from `build.gradle` dependencies.

Key `FactoryBuilderSupport` features used by SceneGraphBuilder:
- `registerFactory(String, Factory)` — factory registration
- `getRegisteredFactories()` — factory lookup (used by Blueprint)
- `resolveFactory(name, attrs, value)` — overridden in SceneGraphBuilder
- `build(Closure)` — DSL execution
- Attribute delegation, node lifecycle hooks (`setChild`, `onNodeCompleted`)

## Files to NOT change in v1.1

- `build.gradle` — keep `groovy-swing` dependency
- `SceneGraphBuilder.groovy` — keep `extends FactoryBuilderSupport`
- `module-info.java` — no change to module requires
