plugins {
    id("conventions.java-library")
}

// Pure domain: no Spring, no JPA, no web. Only the JDK + tiny libs that don't drag in frameworks.
dependencies {
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.assertj:assertj-core:3.26.3")
}
