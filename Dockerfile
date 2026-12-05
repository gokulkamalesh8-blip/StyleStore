# ── Stage 1: Build Spring Boot JAR ─────────────────────────────────────────
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw clean package -DskipTests -B

# ── Stage 2: Minimal Java 21 Runtime ───────────────────────────────────────
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# Install mysql-client for real mysqldump scheduled backups & curl for healthcheck
RUN apt-get update \
    && apt-get install -y --no-install-recommends default-mysql-client curl \
    && rm -rf /var/lib/apt/lists/*

# Run as non-root user
RUN useradd --system --uid 1001 stylestore \
    && mkdir -p /app/backups \
    && chown -R stylestore:stylestore /app
USER stylestore

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD curl -fsS http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
