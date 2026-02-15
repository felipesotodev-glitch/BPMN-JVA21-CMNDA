# Guia de Despliegue en Railway - BPMN Backend

## Resumen

Guia paso a paso para desplegar el backend BPMN (Spring Boot 3.2.0 + Camunda 7.20.0 + Java 21) en Railway usando Dockerfile.

## Prerequisitos

- Cuenta en [Railway](https://railway.app)
- Repositorio Git conectado (GitHub)
- Base de datos MySQL aprovisionada en Railway

## Arquitectura de Despliegue

```
Railway Project
├── Backend Service (Dockerfile → Spring Boot + Camunda)
│   ├── Dockerfile (multi-stage: Maven build → JRE 21 runtime)
│   ├── railway.json (configuracion del builder)
│   └── start.sh (script de inicio)
├── MySQL Service (Railway addon)
│   └── Base de datos: bpmn_approval
└── Frontend Service (ya desplegado)
    └── Angular 20 + nginx
```

## Paso 1: Crear Servicio en Railway

1. Ir a [Railway Dashboard](https://railway.app/dashboard)
2. Click en **New Project** o abrir el proyecto existente
3. Click **New Service** → **GitHub Repo**
4. Seleccionar el repositorio `BPMN-JVA21-CMNDA`
5. Railway detectara automaticamente el `railway.json` y usara el `Dockerfile`

## Paso 2: Agregar Base de Datos MySQL

1. En el proyecto, click **New Service** → **Database** → **MySQL**
2. Railway creara automaticamente las variables:
   - `MYSQLHOST`
   - `MYSQLPORT`
   - `MYSQLDATABASE`
   - `MYSQLUSER`
   - `MYSQLPASSWORD`
   - `MYSQL_URL`

## Paso 3: Configurar Variables de Entorno

En Railway > Backend Service > **Variables**, agregar:

### Variables Obligatorias

```env
# Profile
SPRING_PROFILES_ACTIVE=railway

# Base de datos (usar valores del servicio MySQL de Railway)
DATABASE_URL=jdbc:mysql://${MYSQLHOST}:${MYSQLPORT}/bpmn_approval?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&connectTimeout=30000&socketTimeout=30000&useUnicode=true&characterEncoding=UTF-8
MYSQL_USER=${MYSQLUSER}
MYSQL_PASSWORD=${MYSQLPASSWORD}

# Pool de conexiones
DB_POOL_SIZE=10

# Camunda Admin
CAMUNDA_ADMIN_USER=admin
CAMUNDA_ADMIN_PASSWORD=<password-seguro>

# CORS - URL del frontend
FRONTEND_URL=https://<tu-frontend>.up.railway.app
```

### Variables Opcionales

```env
# Puerto (Railway lo asigna automaticamente via $PORT)
# NO configurar manualmente

# Java Options (ya configurados en start.sh, sobrescribir si necesario)
JAVA_OPTS=-Xmx512m -Xms256m -XX:+UseG1GC

# Logging
LOGGING_LEVEL_ROOT=INFO
LOGGING_LEVEL_COM_BPMN=INFO
```

### Referencia Rapida de Variables Railway MySQL

Railway provee estas variables automaticamente al agregar MySQL:

| Variable Railway   | Uso en Backend            |
| ------------------ | ------------------------- |
| `MYSQLHOST`        | Host del servidor MySQL   |
| `MYSQLPORT`        | Puerto MySQL              |
| `MYSQLDATABASE`    | Nombre de la base de datos|
| `MYSQLUSER`        | Usuario MySQL             |
| `MYSQLPASSWORD`    | Password MySQL            |

Usar estas variables para construir `DATABASE_URL`:
```
DATABASE_URL=jdbc:mysql://${MYSQLHOST}:${MYSQLPORT}/bpmn_approval?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
```

## Paso 4: Inicializar Base de Datos

### Opcion A: Usando Railway MySQL CLI
1. En Railway, click en el servicio MySQL
2. Ir a la pestana **Data** → **Query**
3. Copiar y ejecutar el contenido de `DOC/BD/schema.sql`

### Opcion B: Usando MySQL CLI externo
```bash
mysql -h <MYSQLHOST> -P <MYSQLPORT> -u <MYSQLUSER> -p<MYSQLPASSWORD> < DOC/BD/schema.sql
```

> **Nota:** Camunda creara automaticamente sus tablas internas al detectar `schema-update: true`.

## Paso 5: Desplegar

1. Hacer push al repositorio:
   ```bash
   git add .
   git commit -m "feat: Railway Dockerfile deployment"
   git push origin main
   ```
2. Railway detectara el push y ejecutara el build automaticamente
3. Monitorear el build en Railway Dashboard > Deployments

## Paso 6: Verificar Despliegue

### Health Check
```bash
curl https://<tu-backend>.up.railway.app/api/process/health
```

### Swagger UI
```
https://<tu-backend>.up.railway.app/swagger-ui.html
```

### Camunda Cockpit
```
https://<tu-backend>.up.railway.app/camunda/app/cockpit/
```

### Endpoints principales
```bash
# Listar procesos activos
curl https://<tu-backend>.up.railway.app/api/process/active

# Iniciar nuevo proceso
curl -X POST https://<tu-backend>.up.railway.app/api/process/start \
  -H "Content-Type: application/json" \
  -d '{"businessKey": "test-001"}'
```

## Archivos de Configuracion Railway

| Archivo                       | Funcion                                     |
| ----------------------------- | ------------------------------------------- |
| `Dockerfile`                  | Build multi-stage (Maven → JRE 21)          |
| `railway.json`                | Config Railway: builder DOCKERFILE           |
| `start.sh`                    | Script inicio: busca JAR y ejecuta           |
| `.dockerignore`               | Excluye archivos innecesarios del build      |
| `.env.railway.example`        | Referencia de variables de entorno           |
| `application-railway.yml`     | Perfil Spring Boot para Railway              |

## Troubleshooting

### Build falla por memoria
Agregar variable en Railway:
```
MAVEN_OPTS=-Xmx1024m
```

### Conexion a MySQL rechazada
1. Verificar que `DATABASE_URL` use los valores correctos del servicio MySQL
2. Verificar que la base de datos `bpmn_approval` exista
3. En Railway MySQL > Settings, verificar que el servicio esta activo

### Camunda no inicia
1. Verificar logs: Railway > Service > Deployments > View Logs
2. El primer inicio puede tomar 2-3 minutos mientras Camunda crea sus tablas
3. Verificar que `healthcheckTimeout` sea suficiente (600s configurado)

### Puerto incorrecto
Railway asigna `PORT` automaticamente. **NO hardcodear** el puerto.
El `application-railway.yml` usa `server.port: ${PORT:8080}`.

### CORS bloqueado
Verificar que `FRONTEND_URL` tenga la URL correcta del frontend desplegado.
El backend acepta: `${FRONTEND_URL}`, `https://*.railway.app`, `https://*.up.railway.app`

## Actualizacion del Frontend

Despues del despliegue del backend, actualizar el `nginx.conf` del frontend para apuntar al backend correcto:

```nginx
location /api/ {
    proxy_pass https://<tu-backend>.up.railway.app/api/;
}
```
