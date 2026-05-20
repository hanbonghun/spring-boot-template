plugins {
    id("conventions.spring-library")
}

dependencies {
    api(libs.starter.actuator)
    api(libs.starter.otel)
    api(libs.otel.logback.appender)

    // Logstash JSON encoder for structured logs (one-line JSON per record)
    api("net.logstash.logback:logstash-logback-encoder:8.0")
}
