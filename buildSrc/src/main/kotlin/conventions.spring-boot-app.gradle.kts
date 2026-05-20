plugins {
    id("conventions.spring-library")
    id("org.springframework.boot")
}

// Spring Boot 4: layered jar by default for faster Docker builds
tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
    archiveClassifier.set("")
    layered { enabled.set(true) }
}

tasks.named<Jar>("jar") {
    enabled = true
    archiveClassifier.set("plain")
}
