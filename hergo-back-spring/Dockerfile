# --- Étape 1 : compilation (les tests sont exécutés par le pipeline CI avant la construction) ---
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# --- Étape 2 : image d'exécution minimale, sans droits root ---
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S hergo && adduser -S hergo -G hergo && mkdir -p /app/uploads && chown hergo:hergo /app/uploads
COPY --from=build /app/target/*.jar app.jar
USER hergo
ENV UPLOAD_DIR=/app/uploads
EXPOSE 5000
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:5000/api/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
