plugins {
    id("conventions.spring-library")
}

// Shared test infrastructure for any module that wants to run @SpringBootTest + MockMvc.
// REST Docs / OpenAPI generation lives elsewhere (Springdoc, in core-api).
dependencies {
    api(libs.starter.test)
    api(libs.spring.boot.webmvc.test)   // @AutoConfigureMockMvc (SB 4.0 split)
}
