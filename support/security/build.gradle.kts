plugins {
    id("conventions.spring-library")
}

dependencies {
    api(libs.starter.security)
    api(libs.starter.oauth2.resource)
}
