#!/bin/bash

# Script de inicio para Railway
# BPMN Approval System - Spring Boot 3.2.0 + Camunda 7.20.0 + Java 21

set -e  # Exit on any error

echo "=== Iniciando BPMN Approval System ==="
echo "Profile: ${SPRING_PROFILES_ACTIVE:-railway}"
echo "Port: ${PORT:-8080}"

# --- Extraer host y port de DATABASE_URL para wait-for-db ---
# DATABASE_URL format: jdbc:mysql://user:pass@host:port/database?params
DB_HOST=""
DB_PORT=""
if [ -n "$DATABASE_URL" ]; then
    # Extraer host y port del JDBC URL
    DB_HOST=$(echo "$DATABASE_URL" | sed -E 's|jdbc:mysql://[^@]*@([^:]+):[0-9]+/.*|\1|')
    DB_PORT=$(echo "$DATABASE_URL" | sed -E 's|jdbc:mysql://[^@]*@[^:]+:([0-9]+)/.*|\1|')
    echo "Database URL detectada"
    echo "  DB Host: $DB_HOST"
    echo "  DB Port: $DB_PORT"
    echo "  DB User: ${MYSQL_USER:-No configurado}"
else
    echo "DATABASE_URL: No configurada"
fi

# --- Esperar a que MySQL este disponible ---
wait_for_mysql() {
    local host="$1"
    local port="$2"
    local max_attempts=30
    local attempt=1
    local wait_seconds=5

    echo "Esperando conexion MySQL en ${host}:${port}..."

    while [ $attempt -le $max_attempts ]; do
        # Intentar conexion TCP al puerto de MySQL
        if (echo > /dev/tcp/$host/$port) 2>/dev/null; then
            echo "MySQL disponible en ${host}:${port} (intento $attempt)"
            return 0
        fi

        echo "Intento $attempt/$max_attempts: MySQL no disponible. Reintentando en ${wait_seconds}s..."
        sleep $wait_seconds
        attempt=$((attempt + 1))
    done

    echo "WARN: No se pudo verificar MySQL en ${host}:${port} despues de $max_attempts intentos."
    echo "Continuando inicio de la aplicacion de todas formas..."
    return 0
}

# Solo esperar si se pudo extraer host/port de DATABASE_URL
if [ -n "$DB_HOST" ] && [ -n "$DB_PORT" ]; then
    wait_for_mysql "$DB_HOST" "$DB_PORT"
else
    echo "No se pudo determinar host/port de MySQL, saltando wait-for-db"
fi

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
env | grep -E "(SPRING|DATABASE|MYSQL|CAMUNDA|PORT|FRONTEND)" | grep -v PASSWORD | grep -v DATABASE_URL | sort || true

echo "Memory info:"
free -h 2>/dev/null || echo "free command not available"

echo "Starting application with JAR: $JAR_FILE"
echo "Command: java $JAVA_OPTS -jar $JAR_FILE"

# Ejecutar la aplicacion
exec java $JAVA_OPTS -jar "$JAR_FILE" 2>&1
