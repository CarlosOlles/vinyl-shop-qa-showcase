# syntax=docker/dockerfile:1
#
# Container image of the shop: the Spring Boot app with the built frontend inside
# (one deployable, ADR 0003). The same image runs locally (docker compose) and in
# the CI end-to-end jobs, so what CI tests is what anyone who clones the repo runs.
#
# Two ways to get the jar into the image, chosen with the JAR_SOURCE build argument:
#
#   JAR_SOURCE=source (default)
#       Gradle compiles the jar inside the build (stage jar-source). Needs nothing
#       but Docker, so `docker compose up --build` works on a fresh clone.
#
#   JAR_SOURCE=prebuilt
#       Copies the jar Gradle already built on the host from app/build/libs/
#       (stage jar-prebuilt). CI uses this after `./gradlew build`, so the code is
#       compiled and tested once and the image packages exactly that jar:
#
#           ./gradlew :app:bootJar
#           docker build --build-arg JAR_SOURCE=prebuilt -t vinyl-shop-app .
#
# BuildKit only builds the stages the final image needs, so with
# JAR_SOURCE=prebuilt the Gradle stage is skipped entirely.
# https://docs.docker.com/build/building/multi-stage/#differences-between-legacy-builder-and-buildkit

ARG JAR_SOURCE=source

# Base images are pinned to an exact Temurin release of Java 25 (D7, ADR 0006):
# every build gets the same JDK/JRE; bump the tag on purpose, never by a moving tag.

# --- Option 1: build the jar from source ------------------------------------
# Ubuntu (glibc) rather than Alpine (musl) here: the Gradle Node plugin downloads
# the official Node.js binary to build the frontend, and that binary needs glibc.
FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS jar-source
WORKDIR /workspace
# Build files first, sources last, so Docker can reuse the layers above when only
# code changes. api-tests is copied only for its build file: settings.gradle.kts
# includes the module, and Gradle fails when an included project folder is missing.
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle/ gradle/
COPY api-tests/build.gradle.kts api-tests/
COPY app/ app/
COPY frontend/ frontend/
# Only bootJar: the tests run in CI's own Gradle jobs, not inside the image build.
# The cache mounts keep the Gradle distribution, dependencies and npm cache between
# local builds without putting them in any image layer.
RUN --mount=type=cache,target=/root/.gradle \
    --mount=type=cache,target=/root/.npm \
    ./gradlew :app:bootJar --no-daemon --console=plain

# --- Option 2: reuse the jar Gradle built on the host ------------------------
# app/build.gradle.kts disables the plain jar, so build/libs holds exactly one jar.
# .dockerignore excludes build output except this folder.
FROM scratch AS jar-prebuilt
COPY app/build/libs/*.jar /workspace/app/build/libs/

# --- The chosen jar -----------------------------------------------------------
FROM jar-${JAR_SOURCE} AS jar

# --- Layered extraction -------------------------------------------------------
# Splits the fat jar into dependencies, loader, snapshot dependencies and our own
# classes, so a code change only replaces the small last layer of the image.
# Spring Boot's documented layout: https://docs.spring.io/spring-boot/reference/packaging/container-images/dockerfiles.html
FROM eclipse-temurin:25.0.5.1_2-jre-alpine AS extract
WORKDIR /builder
COPY --from=jar /workspace/app/build/libs/*.jar application.jar
RUN java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# --- Runtime ------------------------------------------------------------------
# Alpine JRE: the smallest Temurin runtime image, and it ships busybox wget for
# the Compose healthcheck.
FROM eclipse-temurin:25.0.5.1_2-jre-alpine
WORKDIR /application

# Never run as root: a compromised app then cannot modify the image's files.
RUN addgroup -S app && adduser -S -G app -H -h /application app

COPY --from=extract /builder/extracted/dependencies/ ./
COPY --from=extract /builder/extracted/spring-boot-loader/ ./
COPY --from=extract /builder/extracted/snapshot-dependencies/ ./
COPY --from=extract /builder/extracted/application/ ./

USER app

# JVM sized for a small container: 512 MB and under one CPU. The numbers come from
# the free server the shop was first planned for; it is not deployed, but the limit
# stays so that a change that needs much more memory is noticed (app/README.md,
# "JVM memory"). JAVA_TOOL_OPTIONS is read by the JVM itself, so an environment
# variable can still override it without rebuilding the image.
#   MaxRAMPercentage=75  heap from the container limit, not the host's RAM
#   UseSerialGC          cheapest collector in memory and threads on a fraction of a CPU
#   MaxMetaspaceSize     a class-loading leak fails clearly instead of an OOM kill
#   Xss512k              half the default stack per thread (Tomcat's pool)
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -XX:MaxMetaspaceSize=128m -Xss512k"

EXPOSE 8080

# No profile is set: the image runs with the defaults of application.yml, and the
# DB_* variables come from the environment.
# application.jar here is the thin jar from the extraction, not the fat jar.
ENTRYPOINT ["java", "-jar", "application.jar"]
