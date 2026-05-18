# syntax=docker/dockerfile:1

ARG RUNTIME_BASE=inkwell/eureka-server:latest
FROM ${RUNTIME_BASE}

ARG MODULE
ARG SERVICE_PORT=8080

USER root
WORKDIR /app

COPY --chown=spring:spring ${MODULE}/target/*.jar app.jar

USER spring:spring

EXPOSE ${SERVICE_PORT}

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
