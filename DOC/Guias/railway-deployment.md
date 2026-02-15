# Guia de Despliegue en Railway - BPMN Approval System

## Prerequisitos

- Cuenta en [Railway](https://railway.app)
- Repositorio Git conectado a Railway
- Java 21 (se configura automaticamente via Nixpacks)

## Arquitectura en Railway

```
Railway Project
├── Backend Service (BPMN-JVA21-CMNDA)    → Spring Boot 3.2.0 + Camunda 7.20.0
├── MySQL Service                          → Base de datos bpmn_approval
└── (Opcional) Frontend Service            → Angular 20
```

## Paso 1: Crear Proyecto en Railway

1. Ir a [railway.app](https://railway.app) y crear nuevo proyecto
2. Seleccionar "Deploy from GitHub repo"
3. Conectar el repositorio `BPMN-JVA21-CMNDA`

## Paso 2: Agregar MySQL

1. En el proyecto Railway, click "New" → "Database" → "MySQL"
2. Railway creara automaticamente la instancia MySQL
3. Anotar las credenciales de conexion (Host, Port, User, Password)

## Paso 3: Ejecutar Schema SQL

Conectarse a la base de datos MySQL de Railway y ejecutar el schema:

```bash
# Usando MySQL CLI con las credenciales de Railway
mysql -h [RAILWAY_HOST] -P [RAILWAY_PORT] -u root -p[PASSWORD] < DOC/BD/schema.sql
```

O copiar el contenido de `DOC/BD/schema.sql` en el terminal MySQL de Railway.

## Paso 4: Configurar Variables de Entorno

En Railway > Backend Service > Variables, configurar:

| Variable                 | Valor                                                                                                   | Descripcion                             |
| ------------------------ | ------------------------------------------------------------------------------------------------------- | --------------------------------------- |
| `SPRING_PROFILES_ACTIVE` | `railway`                                                                                               | **CRITICO** - Activa el perfil Railway  |
| `DATABASE_URL`           | `jdbc:mysql://[HOST]:[PORT]/bpmn_approval?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` | URL de conexion MySQL                   |
| `MYSQL_USER`             | `root`                                                                                                  | Usuario MySQL (generado por Railway)    |
| `MYSQL_PASSWORD`         | `[password]`                                                                                            | Password MySQL (generado por Railway)   |
| `PORT`                   | `8080`                                                                                                  | Puerto del servidor (Railway lo asigna) |
| `CAMUNDA_ADMIN_USER`     | `admin`                                                                                                 | Usuario admin de Camunda                |
| `CAMUNDA_ADMIN_PASSWORD` | `[password seguro]`                                                                                     | Password admin de Camunda               |
| `DB_POOL_SIZE`           | `10`                                                                                                    | Tamano del pool de conexiones           |
| `FRONTEND_URL`           | `https://tu-frontend.up.railway.app`                                                                    | URL del frontend (CORS)                 |

## Paso 5: Desplegar

Railway detecta automaticamente:

- **Builder:** Nixpacks (configurado en `railway.json`)
- **Java SDK:** Temurin 21 (configurado en `nixpacks.toml`)
- **Build:** `mvn -DskipTests clean package`
- **Start:** `start.sh`

El despliegue se inicia automaticamente al hacer push al branch conectado.

## Archivos de Configuracion Railway

| Archivo                                      | Proposito                                                  |
| -------------------------------------------- | ---------------------------------------------------------- |
| `railway.json`                               | Configuracion de build/deploy para Railway                 |
| `nixpacks.toml`                              | Configuracion de Nixpacks (Java 21, Maven, build commands) |
| `start.sh`                                   | Script de inicio con JAVA_OPTS optimizados                 |
| `Dockerfile.backup`                          | Dockerfile alternativo (si Nixpacks falla)                 |
| `src/main/resources/application-railway.yml` | Perfil Spring Boot para Railway                            |
| `.env.railway.example`                       | Plantilla de variables de entorno                          |

## Health Check

Railway verifica la salud del servicio con:

- **Endpoint:** `GET /api/process/health`
- **Timeout:** 600 segundos (para Camunda bootstrap)
- **Respuesta esperada:**

```json
{
  "status": "UP",
  "service": "BPMN-JVA21-CMNDA",
  "timestamp": "2026-02-14T10:00:00Z"
}
```

## Endpoints Disponibles en Railway

| Endpoint                                   | Descripcion                |
| ------------------------------------------ | -------------------------- |
| `GET /api/process/health`                  | Health check               |
| `POST /api/process/start`                  | Iniciar proceso            |
| `GET /api/process/{id}`                    | Estado de proceso          |
| `GET /api/process/active`                  | Procesos activos           |
| `POST /api/process/task/{taskId}/complete` | Completar tarea            |
| `GET /api/process/tasks`                   | Tareas pendientes          |
| `GET /api/process/dashboard`               | Dashboard KPIs             |
| `WS /ws`                                   | WebSocket (STOMP + SockJS) |
| `GET /swagger-ui.html`                     | Swagger UI                 |
| `GET /camunda/app/`                        | Camunda Webapp             |

## Solucion de Problemas

### El build falla con "JAR not found"

- Verificar que `pom.xml` esta en la raiz del repositorio
- Verificar que el artifactId es `BPMN-JVA21-CMNDA` en `pom.xml`

### Error de conexion a MySQL

- Verificar que la variable `DATABASE_URL` apunta al servicio MySQL de Railway
- Asegurar que el schema `bpmn_approval` fue creado
- Verificar `MYSQL_USER` y `MYSQL_PASSWORD`

### Health check timeout

- Camunda necesita tiempo para crear tablas en el primer arranque
- El timeout esta configurado en 600 segundos
- Verificar logs: Railway > Service > Logs

### CORS errors desde el frontend

- Verificar que `FRONTEND_URL` esta configurado correctamente
- Formato: `https://tu-frontend.up.railway.app` (sin slash final)

### Usar Dockerfile en vez de Nixpacks

Si Nixpacks falla, cambiar `railway.json`:

```json
{
  "build": {
    "builder": "DOCKERFILE",
    "dockerfilePath": "Dockerfile.backup"
  }
}
```

## Monitoreo

- **Logs:** Railway Dashboard > Service > Logs
- **Metricas:** Railway Dashboard > Service > Metrics
- **Actuator:** `GET /actuator/health` (si habilitado)
