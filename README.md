# OpenRewrite Misc Recipes

A collection of [OpenRewrite](https://docs.openrewrite.org/) recipes used for workshops and migrations, bundled and released for easier distribution.

## Available Recipe Packages

### ThreadLocal Search Recipes

Recipes to search for `ThreadLocal` variables and analyze their usage patterns. These are useful when planning a migration from `ThreadLocal` to `ScopedValue` (Java 25+).

| Recipe | Description |
|--------|-------------|
| `FindNeverMutatedThreadLocals` | Finds ThreadLocals that are never mutated after initialization - prime candidates for `ScopedValue` |
| `FindThreadLocalsMutatedOnlyInDefiningScope` | Finds ThreadLocals only mutated within their defining class |
| `FindThreadLocalsMutableFromOutside` | Finds ThreadLocals that can be mutated from outside their defining class - highest risk |

See the [ThreadLocal Search Recipes documentation](docs/threadlocal-search.md) for detailed usage instructions.

## Usage

### Maven

Add the recipe dependency to the rewrite-maven-plugin configuration:

```xml
<project>
    <build>
        <plugins>
            <plugin>
                <groupId>org.openrewrite.maven</groupId>
                <artifactId>rewrite-maven-plugin</artifactId>
                <version>RELEASE</version>
                <configuration>
                    <activeRecipes>
                        <recipe>dev.mboegie.openrewrite.recipes.threadlocal.search.FindNeverMutatedThreadLocals</recipe>
                    </activeRecipes>
                </configuration>
                <dependencies>
                    <dependency>
                        <groupId>dev.mboegie.openrewrite.recipes</groupId>
                        <artifactId>openrewrite-misc-recipes</artifactId>
                        <version>RELEASE</version>
                    </dependency>
                </dependencies>
            </plugin>
        </plugins>
    </build>
</project>
```

Then run: `mvn rewrite:run`

### Gradle

Add the dependency to your `build.gradle` or `build.gradle.kts`:

```groovy
plugins {
    id("java")
    id("org.openrewrite.rewrite") version("latest.release")
}

repositories {
    mavenCentral()
}

dependencies {
    rewrite("dev.mboegie.openrewrite.recipes:openrewrite-misc-recipes:latest.release")
}

rewrite {
    activeRecipe("dev.mboegie.openrewrite.recipes.threadlocal.search.FindNeverMutatedThreadLocals")
}
```

Then run: `./gradlew rewriteRun`

## Local Development

To test recipes locally, publish to your local Maven repository:

```bash
./gradlew publishToMavenLocal
```

## License

This project is licensed under the Apache License 2.0.

## Author

Merlin Bögershausen - [mboegie.dev](https://mboegie.dev/)
