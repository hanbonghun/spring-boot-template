plugins {
    id("conventions.java-library")
    id("io.spring.dependency-management")
}

// BOM coordinates are kept in sync with gradle/libs.versions.toml manually.
// Convention plugins live in buildSrc and cannot reliably consume the version
// catalog before its accessors are generated, so we duplicate the small set
// of BOMs needed here.
dependencyManagement {
    imports {
        mavenBom("org.springframework.boot:spring-boot-dependencies:4.0.2")
        mavenBom("org.springframework.modulith:spring-modulith-bom:2.0.6")
    }
}

dependencies {
    "testImplementation"("org.springframework.boot:spring-boot-starter-test")
}
