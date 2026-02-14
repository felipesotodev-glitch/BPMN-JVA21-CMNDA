# Bitacora - 2026-02-14 - Configuracion Railway Deployment

## Resumen

Configuracion completa del proyecto BPMN-JVA21-CMNDA para despliegue en Railway, tomando como referencia el proyecto backend existente (`backend/`) que ya se despliega exitosamente en Railway.

## Cambios Realizados

- [x] Creacion de archivos de configuracion Railway (railway.json, nixpacks.toml)
- [x] Creacion de script de inicio start.sh para Railway
- [x] Creacion de perfil Spring Boot application-railway.yml
- [x] Actualizacion de CorsConfig para soportar origenes dinamicos via variable de entorno
- [x] Actualizacion de WebSocketConfig para soportar origenes dinamicos via variable de entorno
- [x] Remocion de @CrossOrigin hardcodeado en ProcessController (CORS ahora se maneja globalmente)
- [x] Creacion de HealthController para health checks de Railway
- [x] Creacion de archivos de variables de entorno (.env.railway, .env.railway.example)
- [x] Actualizacion de .gitignore para excluir archivos sensibles de Railway
- [x] Creacion de Dockerfile.backup como alternativa a Nixpacks
- [x] Creacion de documentacion de despliegue en DOC/Guias/railway-deployment.md
- [x] Adicion de propiedad app.cors.allowed-origins en application.yml

## Decisiones Tecnicas

- **Nixpacks como builder principal:** Siguiendo el patron del proyecto de referencia, se usa Nixpacks con Java 21 (temurin-bin-21) en lugar de Dockerfile. Dockerfile se deja como backup.
- **CORS dinamico via properties:** Se reemplazo el CORS hardcodeado por configuracion basada en `app.cors.allowed-origins` que se lee de variables de entorno en Railway.
- **Health endpoint propio:** Se creo `/api/process/health` en lugar de usar Actuator directamente, para mantener consistencia con los paths existentes.
- **Java 21 (no 17):** El proyecto BPMN usa Java 21 segun el pom.xml, a diferencia del proyecto de referencia que usa Java 17.
- **Forward headers strategy:** Se configuro `server.forward-headers-strategy=native` en el perfil Railway para correcto manejo del proxy reverso.

## Problemas Encontrados

- Maven no esta instalado globalmente en el sistema local (se usa solo via Nixpacks en Railway).
- No se pudo hacer build local para validacion completa, pero el IDE no reporta errores en los archivos modificados.

## Pendientes / Siguiente Sesion

- Configurar proyecto en Railway Dashboard
- Crear servicio MySQL en Railway y ejecutar DOC/BD/schema.sql
- Configurar variables de entorno en Railway Dashboard
- Verificar despliegue exitoso y health check
- Configurar FRONTEND_URL una vez se despliegue el frontend Angular

## Archivos Afectados

| Archivo                                                  | Accion     | Descripcion                                |
| -------------------------------------------------------- | ---------- | ------------------------------------------ |
| railway.json                                             | Creado     | Configuracion builder Nixpacks + deploy    |
| nixpacks.toml                                            | Creado     | Build commands + Java 21 SDK               |
| start.sh                                                 | Creado     | Script de inicio optimizado para Railway   |
| Dockerfile.backup                                        | Creado     | Dockerfile alternativo con Java 21         |
| .env.railway                                             | Creado     | Variables de entorno actuales (gitignored) |
| .env.railway.example                                     | Creado     | Plantilla de variables de entorno          |
| .gitignore                                               | Modificado | Agregado exclusion de .env.railway         |
| src/main/resources/application-railway.yml               | Creado     | Perfil Spring Boot para Railway            |
| src/main/resources/application.yml                       | Modificado | Agregado app.cors.allowed-origins          |
| src/main/java/com/bpmn/config/CorsConfig.java            | Modificado | CORS dinamico via @Value                   |
| src/main/java/com/bpmn/config/WebSocketConfig.java       | Modificado | WebSocket origins dinamicos via @Value     |
| src/main/java/com/bpmn/controller/ProcessController.java | Modificado | Removido @CrossOrigin hardcodeado          |
| src/main/java/com/bpmn/controller/HealthController.java  | Creado     | Endpoint /api/process/health               |
| DOC/Guias/railway-deployment.md                          | Creado     | Documentacion completa de despliegue       |
