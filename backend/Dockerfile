# syntax=docker/dockerfile:1

# --- Build: compila el jar (sin tests: los corre el CI) ---
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Dependencias primero, para que la capa se reutilice si solo cambia el código.
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp package -DskipTests \
    && cp target/*.jar app.jar

# --- Runtime: solo el JRE, usuario sin privilegios ---
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S prestapp && adduser -S prestapp -G prestapp
WORKDIR /app
COPY --from=build --chown=prestapp:prestapp /app/app.jar app.jar
USER prestapp

ENV TZ=America/Argentina/Buenos_Aires \
    SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Duser.timezone=America/Argentina/Buenos_Aires"

EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD wget -qO- http://127.0.0.1:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
