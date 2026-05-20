plugins {
    id("conventions.spring-library")
}

dependencies {
    implementation(libs.starter.data.redis)
    implementation("tools.jackson.core:jackson-databind")

    // Netty native DNS resolver for macOS (silences the noisy startup warning when
    // running locally on Mac; on Linux containers this dependency is silently ignored).
    val osName = System.getProperty("os.name").lowercase()
    val osArch = System.getProperty("os.arch")
    if (osName.contains("mac")) {
        val classifier = if (osArch == "aarch64") "osx-aarch_64" else "osx-x86_64"
        runtimeOnly("io.netty:netty-resolver-dns-native-macos::$classifier")
    }
}
