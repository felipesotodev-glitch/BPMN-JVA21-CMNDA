#!/bin/bash

# Script de inicio para Railway
# BPMN Approval System - Spring Boot 3.2.0 + Camunda 7.20.0 + Java 21

set -e  # Exit on any error

echo "=== Iniciando BPMN Approval System ==="
echo "Profile: ${SPRING_PROFILES_ACTIVE:-railway}"
echo "Port: ${PORT:-8080}"
echo "Database URL: ${DATABASE_URL:-No configurada}"
echo "MySQL User: ${MYSQL_USER:-No configurado}"

# Buscar el JAR: primero app.jar (Dockerfile), luego en target/ (nixpacks)
if [ -f "app.jar" ]; then
    JAR_FILE="app.jar"
elif [ -d "target" ]; then
    JAR_FILE=$(find target -name "BPMN-JVA21-CMNDA-*.jar" | head -1)
fi

if [ -z "$JAR_FILE" ]; then
    echo "ERROR: No se encontro el archivo JAR"
    ls -la
    ls -la target/ 2>/dev/null || true
    exit 1
fi

echo "Found JAR: $JAR_FILE"
echo "JAR size: $(du -h "$JAR_FILE")"

# Configurar Java options optimizadas para Railway
export JAVA_OPTS="${JAVA_OPTS:--Xmx512m -Xms256m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -Djava.awt.headless=true}"

# Asegurar que se use el perfil railway
export SPRING_PROFILES_ACTIVE=${SPRING_PROFILES_ACTIVE:-railway}

# Variables adicionales para logging
export LOGGING_LEVEL_ROOT=${LOGGING_LEVEL_ROOT:-INFO}
export LOGGING_LEVEL_COM_BPMN=${LOGGING_LEVEL_COM_BPMN:-INFO}

# Mostrar informacion de debug
echo "Java version:"
java -version

echo "Environment variables:"
env | grep -E "(SPRING|DATABASE|MYSQL|CAMUNDA|PORT|FRONTEND)" | sort || true

echo "Memory info:"
free -h 2>/dev/null || echo "free command not available"

echo "Starting application with JAR: $JAR_FILE"
echo "Command: java $JAVA_OPTS -jar $JAR_FILE"

# Ejecutar la aplicacion
exec java $JAVA_OPTS -jar "$JAR_FILE" 2>&1
