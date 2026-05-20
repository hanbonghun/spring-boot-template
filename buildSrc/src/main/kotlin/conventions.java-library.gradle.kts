plugins {
    `java-library`
    id("com.diffplug.spotless")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-parameters", "-Xlint:all,-processing,-serial"))
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}

// CI-friendly test segregation: `gradle unitTest` runs only fast tests under .../unit/
val unitTest = tasks.register<Test>("unitTest") {
    description = "Runs fast tests with no Spring context"
    group = "verification"
    useJUnitPlatform { includeTags("unit") }
    shouldRunAfter("test")
}

spotless {
    java {
        target("src/**/*.java")
        // Spring Java Format — same rules as Spring Framework / Boot upstream.
        // Run `./gradlew spotlessApply` to auto-fix.
        importOrder("java", "javax", "jakarta", "org", "com", "")
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
        indentWithSpaces(4)
    }
}

tasks.named("check") {
    dependsOn(unitTest, "spotlessCheck")
}
