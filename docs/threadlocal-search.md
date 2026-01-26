# ThreadLocal Search Recipes

This package contains OpenRewrite recipes to analyze `ThreadLocal` usage patterns in your codebase. These recipes help you understand how `ThreadLocal` variables are used and identify candidates for migration to `ScopedValue` (available as a preview feature in Java 21+ and finalized in Java 25).

## Background

`ThreadLocal` has been the standard mechanism for thread-confined data in Java for many years. However, it has several drawbacks:

- **Memory leaks**: ThreadLocal values can persist longer than expected, especially in thread pools
- **Unbounded mutability**: Any code with access to a ThreadLocal can modify its value
- **Hidden data flow**: Makes it harder to reason about data dependencies

`ScopedValue` (JEP 481) addresses these issues by providing:
- Immutability within a scope
- Automatic cleanup when the scope ends
- Clear data flow through explicit scoping

## Available Recipes

### FindNeverMutatedThreadLocals

**Fully Qualified Name:** `dev.mboegie.openrewrite.recipes.threadlocal.search.FindNeverMutatedThreadLocals`

Finds `ThreadLocal` variables that are never mutated after initialization. These are the **best candidates** for migration to `ScopedValue` as they are effectively immutable.

**What it detects:**
- ThreadLocal fields that are initialized but never have `set()` or `remove()` called on them
- ThreadLocal fields that are never reassigned after declaration

**Example:**
```java
// This will be detected - ThreadLocal is only read, never mutated
private static final ThreadLocal<User> currentUser = ThreadLocal.withInitial(() -> null);

public User getUser() {
    return currentUser.get();  // Only reading
}
```

### FindThreadLocalsMutatedOnlyInDefiningScope

**Fully Qualified Name:** `dev.mboegie.openrewrite.recipes.threadlocal.search.FindThreadLocalsMutatedOnlyInDefiningScope`

Finds `ThreadLocal` variables that are only mutated within their defining class or during initialization (constructor/static initializer). These **may be candidates** for migration with some refactoring.

**What it detects:**
- Private ThreadLocal fields mutated only via constructors or static initializers
- Private ThreadLocal fields mutated only within the same class

**Example:**
```java
public class RequestContext {
    // This will be detected - only mutated within this class
    private static final ThreadLocal<String> requestId = new ThreadLocal<>();

    public static void setRequestId(String id) {
        requestId.set(id);  // Mutation within defining class
    }

    public static String getRequestId() {
        return requestId.get();
    }
}
```

### FindThreadLocalsMutableFromOutside

**Fully Qualified Name:** `dev.mboegie.openrewrite.recipes.threadlocal.search.FindThreadLocalsMutableFromOutside`

Finds `ThreadLocal` variables that can be mutated from outside their defining class. These have the **highest risk** and require careful analysis before migration.

**What it detects:**
- Non-private ThreadLocal fields (public, protected, or package-private)
- ThreadLocal fields that are actually mutated from other classes

**Example:**
```java
public class SharedContext {
    // This will be detected - non-private, can be mutated from anywhere
    public static final ThreadLocal<Config> config = new ThreadLocal<>();
}

// In another class:
SharedContext.config.set(myConfig);  // External mutation
```

## Data Table

All recipes produce a data table named `dev.mboegie.openrewrite.recipes.threadlocal.search.table.ThreadLocals` with the following columns:

| Column | Description |
|--------|-------------|
| Source file | The file containing the ThreadLocal declaration |
| Class name | Fully qualified class name |
| Field name | Name of the ThreadLocal field |
| Access modifier | private, protected, public, or package-private |
| Field modifiers | Additional modifiers (static, final) |
| Mutation type | How the ThreadLocal is mutated |
| Message | Detailed analysis message |

## Usage Examples

### Run all ThreadLocal analysis

Create a composite recipe in your `rewrite.yml`:

```yaml
type: specs.openrewrite.org/v1beta/recipe
name: dev.mboegie.FindAllThreadLocals
displayName: Find all ThreadLocal usage patterns
description: Analyzes all ThreadLocal variables and categorizes them by mutation pattern.
recipeList:
  - dev.mboegie.openrewrite.recipes.threadlocal.search.FindNeverMutatedThreadLocals
  - dev.mboegie.openrewrite.recipes.threadlocal.search.FindThreadLocalsMutatedOnlyInDefiningScope
  - dev.mboegie.openrewrite.recipes.threadlocal.search.FindThreadLocalsMutableFromOutside
```

### Run with Moderne CLI

```bash
mod run . --recipe dev.mboegie.openrewrite.recipes.threadlocal.search.FindNeverMutatedThreadLocals
```

### Run with Maven

```bash
mvn rewrite:run -Drewrite.activeRecipes=dev.mboegie.openrewrite.recipes.threadlocal.search.FindNeverMutatedThreadLocals
```

### Run with Gradle

```bash
./gradlew rewriteRun -Drewrite.activeRecipe=dev.mboegie.openrewrite.recipes.threadlocal.search.FindNeverMutatedThreadLocals
```

## Migration Strategy

**Important:** These recipes are search/analysis tools only. Migration from `ThreadLocal` to `ScopedValue` requires **manual, thoughtful engineering work**. Each case needs careful consideration of the specific usage patterns, threading model, and architectural implications. There is no automated transformation - these recipes help you understand your codebase to plan the migration.

When planning a migration from `ThreadLocal` to `ScopedValue`, consider the following approach:

1. **Run `FindNeverMutatedThreadLocals` first** - These are your quick wins. ThreadLocals that are never mutated can often be directly replaced with ScopedValue.

2. **Analyze `FindThreadLocalsMutatedOnlyInDefiningScope` results** - These may require restructuring to use `ScopedValue.where(...).run(...)` patterns.

3. **Carefully review `FindThreadLocalsMutableFromOutside` results** - These require the most work and may indicate design patterns that need rethinking.

## Related Resources

- [JEP 481: Scoped Values](https://openjdk.org/jeps/481)
- [OpenRewrite Documentation](https://docs.openrewrite.org/)
- [ThreadLocal vs ScopedValue comparison](https://docs.oracle.com/en/java/javase/21/core/scoped-values.html)
