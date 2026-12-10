# Build from repo root so Render context includes backend/
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY docker/maven-settings.xml /root/.m2/settings.xml
COPY backend/pom.xml .

# Warm dependency cache (separate layer); tolerate transient mirror blips
RUN mvn -B -s /root/.m2/settings.xml \
    -Dmaven.wagon.http.retryHandler.count=10 \
    -Dmaven.wagon.http.retryHandler.requestSentEnabled=true \
    dependency:go-offline -DskipTests || true

COPY backend/src ./src
RUN mvn -B -s /root/.m2/settings.xml \
    -Dmaven.wagon.http.retryHandler.count=10 \
    -Dmaven.wagon.http.retryHandler.requestSentEnabled=true \
    -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --create-home --uid 10001 spendwise
COPY --from=build /app/target/spendwise-api-*.jar /app/app.jar
RUN chown spendwise:spendwise /app/app.jar
USER spendwise
EXPOSE 8080
ENV SPRING_PROFILES_ACTIVE=prod
HEALTHCHECK --interval=10s --timeout=5s --start-period=50s --retries=12 \
  CMD curl -fsS http://127.0.0.1:${PORT:-8080}/api/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
