#!/bin/bash

# Script de inicio para Railway
# BPMN Approval System - Spring Boot 3.2.0 + Camunda 7.20.0 + Java 21

set -e  # Exit on any error

echo "=== Iniciando BPMN Approval System ==="
echo "Profile: ${SPRING_PROFILES_ACTIVE:-railway}"
echo "Port: ${PORT:-8080}"

# --- Si Railway provee MYSQL_URL pero no las variables individuales, parsearlas ---
# Railway MYSQL_URL format: mysql://user:password@host:port/database
if [ -n "$MYSQL_URL" ] && [ -z "$MYSQLHOST" ]; then
    echo "Detectada MYSQL_URL, extrayendo variables individuales..."
    export MYSQLHOST=$(echo "$MYSQL_URL" | sed -E 's|mysql://[^@]+@([^:]+):[0-9]+/.*|\1|')
    export MYSQLPORT=$(echo "$MYSQL_URL" | sed -E 's|mysql://[^@]+@[^:]+:([0-9]+)/.*|\1|')
    export MYSQLDATABASE=$(echo "$MYSQL_URL" | sed -E 's|mysql://[^@]+@[^/]+/([^?]+).*|\1|')
    export MYSQLUSER=$(echo "$MYSQL_URL" | sed -E 's|mysql://([^:]+):.*|\1|')
    export MYSQLPASSWORD=$(echo "$MYSQL_URL" | sed -E 's|mysql://[^:]+:([^@]+)@.*|\1|')
    echo "Parsed - Host: $MYSQLHOST, Port: $MYSQLPORT, DB: $MYSQLDATABASE, User: $MYSQLUSER"
fi

# Mostrar info de conexion MySQL (sin password)
echo "MySQL Host: ${MYSQLHOST:-No configurado}"
echo "MySQL Port: ${MYSQLPORT:-No configurado}"
echo "MySQL DB: ${MYSQLDATABASE:-No configurado}"
echo "MySQL User: ${MYSQLUSER:-No configurado}"

# --- Esperar a que MySQL este disponible ---
wait_for_mysql() {
    local host="${MYSQLHOST:-localhost}"
    local port="${MYSQLPORT:-3306}"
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

# Solo esperar si hay variables de Railway configuradas
if [ -n "$MYSQLHOST" ]; then
    wait_for_mysql
else
    echo "Variables MYSQLHOST no detectadas, saltando wait-for-db"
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
env | grep -E "(SPRING|MYSQL|CAMUNDA|PORT|FRONTEND)" | grep -v PASSWORD | sort || true

echo "Memory info:"
free -h 2>/dev/null || echo "free command not available"

echo "Starting application with JAR: $JAR_FILE"
echo "Command: java $JAVA_OPTS -jar $JAR_FILE"

# Ejecutar la aplicacion
exec java $JAVA_OPTS -jar "$JAR_FILE" 2>&1
