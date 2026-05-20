# Multi-stage Spring Boot 4 image with layered JAR extraction.
# Build cache uses the layered jar so changing only app code → only the application
# layer is rebuilt in subsequent runs.
#
# Build:  docker build -t spring-boot-template:local .
# Run:    docker run --rm -p 8080:8080 \
#           -e SPRING_PROFILES_ACTIVE=dev \
#           -e DB_URL=... -e DB_USER=... -e DB_PASSWORD=... \
#           -e OTEL_EXPORTER_OTLP_ENDPOINT=http://host.docker.internal:4318 \
#           spring-boot-template:local

# ---------- Stage 1: build ----------
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

# Copy whole repo (we use .dockerignore to keep the context small).
COPY . .

# Build the bootJar. Skip tests — CI runs them; image build should be fast & deterministic.
RUN ./gradlew --no-daemon :core:core-api:bootJar -x test

# Extract layers so each goes in its own image layer (cacheable independently).
RUN java -Djarmode=layertools -jar core/core-api/build/libs/*.jar extract --destination layered

# ---------- Stage 2: runtime ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Non-root user; never run JVM as root in containers.
RUN addgroup -S app && adduser -S app -G app
USER app

# Layers ordered most-stable → least-stable for cache-friendly rebuilds.
COPY --from=build --chown=app:app /workspace/layered/dependencies/          ./
COPY --from=build --chown=app:app /workspace/layered/spring-boot-loader/    ./
COPY --from=build --chown=app:app /workspace/layered/snapshot-dependencies/ ./
COPY --from=build --chown=app:app /workspace/layered/application/           ./

EXPOSE 8080

# Liveness uses actuator. Adjust path if you change /actuator base.
HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
  CMD wget --quiet --spider http://localhost:8080/actuator/health/liveness || exit 1

# Layer-aware launcher. MaxRAMPercentage respects container memory limits.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-XX:+UseZGC", "org.springframework.boot.loader.launch.JarLauncher"]
