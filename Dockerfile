# syntax=docker/dockerfile:1

# --- Build stage: compile the React frontend + Spring Boot backend into one executable jar.
# The `prod` Maven profile runs the frontend build (via frontend-maven-plugin) and bundles the
# output into the jar's static resources, so the single jar serves both the UI and the API. ---
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Cache Maven dependencies first so source-only changes don't re-download the world.
COPY pom.xml .
RUN mvn -q -B dependency:go-offline

# Build. Tests run in CI, not in the image build, so skip them here for speed.
COPY . .
RUN mvn -q -B -Pprod -DskipTests clean package

# --- Runtime stage: a small JRE image that just runs the jar. ---
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

# Run as an unprivileged user. The base image defaults to root, which means a remote-code
# execution bug anywhere in the app would run as root inside the container. Nothing here needs
# privilege: the app only binds a high port (8080) and reads its own jar.
RUN useradd --system --uid 10001 --no-create-home appuser \
    && chown appuser:appuser /app/app.jar
USER 10001

# App Runner routes to this port; server.port defaults to 8080 (override with PORT).
EXPOSE 8080

# MaxRAMPercentage lets the JVM use most of a small container's memory (e.g. App Runner 0.5 GB).
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
