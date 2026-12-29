# Build stage
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /app

COPY gradlew gradlew
COPY gradle/ gradle/
COPY build.gradle settings.gradle ./
RUN chmod +x gradlew
# Cache dependencies before copying source
RUN ./gradlew dependencies --no-daemon --quiet 2>/dev/null || true

COPY src/ src/
# Maven Central answers 429 (Too Many Requests) to bursts from CI runners: retry with backoff.
# Tests are still skipped only here, as before; the failure of every attempt fails the build.
RUN for i in 1 2 3 4 5; do ./gradlew bootJar --no-daemon -x test && exit 0; echo "bootJar attempt $i failed, retrying"; sleep $((i * 30)); done; exit 1

# Runtime stage
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S spring && adduser -S spring -G spring
USER spring

COPY --from=builder /app/build/libs/*.jar app.jar

ENV SPRING_PROFILES_ACTIVE=railway

EXPOSE 8080

ENTRYPOINT ["java", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:InitialRAMPercentage=50.0", \
  "-jar", "app.jar"]
