import java.util.Calendar

plugins {
    id("org.openrewrite.build.recipe-library-base") version "latest.release"

    // License header management
    id("com.github.hierynomus.license") version "0.16.1"

    // Maven Central publishing
    `maven-publish`
    signing
    id("io.github.gradle-nexus.publish-plugin") version "2.0.0"

    // Configures artifact repositories used for dependency resolution to include maven central and nexus snapshots.
    // If you are operating in an environment where public repositories are not accessible, we recommend using a
    // virtual repository which mirrors both maven central and nexus snapshots.
    id("org.openrewrite.build.recipe-repositories") version "latest.release"
}

group = "dev.mboegie.openrewrite.recipes"
description = "OpenRewrite recipes used for various purposes by Merlin Bögershausen"
version = findProperty("version")!!

// Required for Maven Central: sources and javadoc JARs
java {
    withJavadocJar()
    withSourcesJar()
}

recipeDependencies {

}

dependencies {
    // The bom version can also be set to a specific version
    // https://github.com/openrewrite/rewrite-recipe-bom/releases
    implementation(platform("org.openrewrite.recipe:rewrite-recipe-bom:latest.release"))

    implementation("org.openrewrite:rewrite-java")
    implementation("org.openrewrite.recipe:rewrite-java-dependencies")
    implementation("org.openrewrite:rewrite-yaml")
    implementation("org.openrewrite:rewrite-xml")
    implementation("org.openrewrite.meta:rewrite-analysis")
    implementation("org.assertj:assertj-core:latest.release")

    // Refaster style recipes need the rewrite-templating annotation processor and dependency for generated recipes
    // https://github.com/openrewrite/rewrite-templating/releases
    annotationProcessor("org.openrewrite:rewrite-templating:latest.release")
    implementation("org.openrewrite:rewrite-templating")
    // The `@BeforeTemplate` and `@AfterTemplate` annotations are needed for refaster style recipes
    compileOnly("com.google.errorprone:error_prone_core:latest.release") {
        exclude("com.google.auto.service", "auto-service-annotations")
        exclude("io.github.eisop","dataflow-errorprone")
    }

    // The RewriteTest class needed for testing recipes
    testImplementation("org.openrewrite:rewrite-test") {
        exclude(group = "org.slf4j", module = "slf4j-nop")
    }

    // Support for parsing different Java versions
    testRuntimeOnly("org.openrewrite:rewrite-java-17")
    testRuntimeOnly("org.openrewrite:rewrite-java-21")
    testRuntimeOnly("org.openrewrite:rewrite-java-25")

    // Need to have a slf4j binding to see any output enabled from the parser.
    runtimeOnly("ch.qos.logback:logback-classic:1.5.+")
}

// Maven Central Publishing Configuration
publishing {
    publications {
        create<MavenPublication>("nebula") {
            from(components["java"])

            groupId = project.group.toString()
            artifactId = project.name
            version = project.version.toString()

            // Resolve dynamic versions (e.g., "1.5.+", "latest.release") to concrete versions in published POM
            versionMapping {
                usage("java-api") {
                    fromResolutionOf("runtimeClasspath")
                }
                usage("java-runtime") {
                    fromResolutionResult()
                }
            }

            pom {
                name.set("MBoegie OpenRewrite Misc reci[es")
                description.set(project.description)
                url.set("https://github.com/MBoegers/openrewrite-misc-recipes")
                inceptionYear.set("2026")

                licenses {
                    license {
                        name.set("The Apache License, Version 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        distribution.set("repo")
                    }
                }

                developers {
                    developer {
                        id.set("MBoegers")
                        name.set("Merlin Bögershausen")
                        url.set("https://mboegie.dev/")
                    }
                }

                scm {
                    connection.set("scm:git:https://github.com/MBoegers/openrewrite-misc-recipes.git")
                    developerConnection.set("scm:git:git@github.com:MBoegers/openrewrite-misc-recipes.git")
                    url.set("github.com/MBoegers/openrewrite-misc-recipes")
                }

                issueManagement {
                    system.set("GitHub Issues")
                    url.set("https://github.com/MBoegers/openrewrite-misc-recipes/issues")
                }
            }
        }
    }
}

// Nexus Publishing to Maven Central
nexusPublishing {
    repositories {
        sonatype {
            nexusUrl.set(uri("https://ossrh-staging-api.central.sonatype.com/service/local/"))
            snapshotRepositoryUrl.set(uri("https://central.sonatype.com/repository/maven-snapshots/"))
        }
    }
}

// GPG Signing Configuration
signing {
    // Enable signing only when publishing (not for local builds)
    isRequired = gradle.taskGraph.hasTask("publishToSonatype")

    // Use in-memory signing key from environment variables (for CI)
    val signingKey: String? by project
    val signingPassword: String? by project
    if (signingKey != null && signingPassword != null) {
        useInMemoryPgpKeys(signingKey, signingPassword)
    }

    sign(publishing.publications["nebula"])
}

// Ensure Javadoc doesn't fail the build on warnings
tasks.withType<Javadoc> {
    options {
        (this as StandardJavadocDocletOptions).addStringOption("Xdoclint:none", "-quiet")
    }
}

// License header configuration
license {
    header = file("gradle/licenseHeader.txt")
    ext["year"] = Calendar.getInstance().get(Calendar.YEAR)
    strictCheck = true

    // File type to comment style mappings
    mapping("java", "SLASHSTAR_STYLE")
    mapping("kt", "SLASHSTAR_STYLE")      // Kotlin
    mapping("kts", "SLASHSTAR_STYLE")     // Kotlin Script
    mapping("py", "SCRIPT_STYLE")         // Python (# comments)
    mapping("html", "XML_STYLE")          // HTML (<!-- --> comments)
    mapping("css", "SLASHSTAR_STYLE")     // CSS
    mapping("js", "SLASHSTAR_STYLE")      // JavaScript
    mapping("ts", "SLASHSTAR_STYLE")      // TypeScript

    exclude("**/package-info.java")
}