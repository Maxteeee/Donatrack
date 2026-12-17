FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /app

ARG SERVICE_NAME=notificaciones-service

COPY . .

RUN mvn clean package -pl ${SERVICE_NAME} -am -DskipTests

FROM eclipse-temurin:21-jre

# Version pinned for reproducible local instrumentation (HTTP, AMQP, JVM and Logback).
ADD --chmod=0444 https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v2.33.1/opentelemetry-javaagent.jar /opt/opentelemetry-javaagent.jar
WORKDIR /app

ARG SERVICE_NAME=notificaciones-service

COPY --from=builder /app/${SERVICE_NAME}/target/*.jar app.jar

EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]