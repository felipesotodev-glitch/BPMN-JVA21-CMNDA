# ============================================================================
# BPMN-JVA21-CMNDA - Dockerfile para Railway
# Spring Boot 3.2.0 + Camunda 7.20.0 + Java 21
# Multi-stage build: Maven build → JRE runtime
# ============================================================================

# Stage 1: Build con Maven
FROM maven:3.9-eclipse-temurin-21-alpine AS build

WORKDIR /app

# Copiar archivos de Maven primero (layer caching)
COPY pom.xml ./

# Descargar dependencias (cache layer si no cambia pom.xml)
RUN mvn dependency:go-offline -B || true

# Copiar codigo fuente
COPY src ./src

# Build de produccion (skip tests para deploy)
RUN mvn clean package -DskipTests -B

# Stage 2: Runtime con JRE
FROM eclipse-temurin:21-jre-alpine

# Instalar curl para health checks
RUN apk add --no-cache curl bash

# Directorio de trabajo
WORKDIR /app

# Copiar el JAR desde el stage de build
COPY --from=build /app/target/BPMN-JVA21-CMNDA-*.jar app.jar

# Copiar script de inicio
COPY start.sh /app/start.sh
RUN chmod +x /app/start.sh

# Crear usuario no-root por seguridad
RUN addgroup -S spring && adduser -S spring -G spring

# Crear directorio de logs
RUN mkdir -p /app/logs && chown -R spring:spring /app

USER spring:spring

# Exponer puerto (Railway asigna PORT dinamicamente)
EXPOSE 8080

# Variables de entorno por defecto
ENV SPRING_PROFILES_ACTIVE=railway
ENV JAVA_OPTS="-Xmx512m -Xms256m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -Djava.awt.headless=true"

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=120s --retries=3 \
    CMD curl -f http://localhost:${PORT:-8080}/api/process/health || exit 1

# Usar script de inicio
CMD ["/app/start.sh"]
