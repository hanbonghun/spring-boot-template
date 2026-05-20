plugins {
    id("conventions.spring-boot-app")
}

dependencies {
    implementation(project(":core:core-domain"))
    implementation(project(":clients:client-http"))
    implementation(project(":storage:storage-jpa"))
    implementation(project(":storage:storage-redis"))
    implementation(project(":support:observability"))
    implementation(project(":support:security"))

    implementation(libs.starter.web)
    implementation(libs.starter.validation)
    implementation(libs.starter.actuator)

    implementation(libs.modulith.starter.core)
    implementation(libs.modulith.starter.jpa)
    implementation(libs.modulith.actuator)
    implementation(libs.modulith.observability)
    runtimeOnly(libs.modulith.docs)

    // OpenAPI yaml/UI from annotations on controllers + DTOs.
    // - http://localhost:8080/swagger-ui/index.html  (interactive UI, local profile)
    // - http://localhost:8080/v3/api-docs            (OpenAPI 3 yaml/json)
    implementation(libs.springdoc.openapi.webmvc)

    testImplementation(libs.modulith.test)
    testImplementation(project(":tests:api-docs"))
}
