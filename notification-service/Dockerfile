# syntax=docker/dockerfile:1
# Build stage with all the development dependencies
FROM maven:3.8.4-openjdk-17 AS builder
WORKDIR /app
COPY pom.xml .
# --mount=type=cache persists Maven's local repo across builds in a
# Docker-managed cache volume, independent of Docker's normal layer cache -
# added 2026-08-11 after 3 straight builds died to transient Maven Central
# network flakes (DNS failure, SSL handshake reset) during `package`, which
# downloads plugin-internal transitive deps (commons-compress, zstd-jni,
# etc.) that `dependency:resolve` below never touches. Without this, a
# FAILED `RUN` layer is never cached by Docker either, so every retry
# re-downloaded the entire tree from scratch and paid the same 13-30min
# network-flake risk again. With it, only what's missing/new needs to be
# fetched on a retry.
RUN --mount=type=cache,target=/root/.m2 mvn dependency:resolve
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn clean package -DskipTests

# Final minimal runtime
FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser:appgroup
COPY --from=builder --chown=appuser:appgroup /app/target/*.jar /app/application.jar
# Configure security options
RUN chmod 400 /app/application.jar
EXPOSE 8833
ENTRYPOINT ["java", "-jar", "/app/application.jar"]
