plugins {
    id("conventions.spring-library")
}

dependencies {
    api(project(":core:core-domain"))
    implementation(libs.starter.data.jpa)
    implementation(libs.starter.flyway)
    runtimeOnly(libs.flyway.mysql)
    runtimeOnly("com.h2database:h2")
    runtimeOnly("com.mysql:mysql-connector-j")

    // QueryDSL (Jakarta variant, compatible with Hibernate 7)
    implementation("${libs.querydsl.jpa.get()}:jakarta")
    annotationProcessor("${libs.querydsl.apt.get()}:jakarta")
    annotationProcessor("jakarta.annotation:jakarta.annotation-api")
    annotationProcessor("jakarta.persistence:jakarta.persistence-api")
}

// Place QueryDSL-generated Q-classes under build/generated and add to source set
val generatedDir = layout.buildDirectory.dir("generated/sources/annotationProcessor/java/main")
sourceSets {
    named("main") {
        java.srcDir(generatedDir)
    }
}
tasks.named<JavaCompile>("compileJava") {
    options.generatedSourceOutputDirectory.set(generatedDir)
}
tasks.named<Delete>("clean") {
    delete(generatedDir)
}
