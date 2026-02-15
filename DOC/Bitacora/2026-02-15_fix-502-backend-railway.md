# Bitacora - 2026-02-15 - Fix 502 Backend Railway

## Resumen

Correccion del error 502 Bad Gateway al consultar `/api/process/dashboard` desde el frontend Angular desplegado en Railway. El backend no arrancaba por fallo de conexion MySQL y la configuracion CORS tenia wildcards incompatibles con Spring.

## Cambios Realizados

- [x] Reescritura completa de `start.sh` (estaba corrupto): agrega wait-for-MySQL y parsing de `MYSQL_URL`
- [x] Actualizado `application-railway.yml`: variables `MYSQLHOST/PORT/DATABASE/USER/PASSWORD` (formato Railway), timeouts 60s, HikariCP resiliente
- [x] Corregido `CorsConfig.java`: los wildcard patterns (`https://*.railway.app`) ahora usan `allowedOriginPatterns()` en vez de `allowedOrigins()`
- [x] Corregido `WebSocketConfig.java`: misma correccion de wildcard patterns
- [x] Agregado URL exacta del frontend Railway al CORS: `https://bpmn-ang20-cmnda-production.up.railway.app`

## Decisiones Tecnicas

- El 502 NO era CORS (el request era `same-origin` via proxy del frontend). Era el backend caido por MySQL.
- Spring `allowedOrigins()` no soporta wildcards (`*`), se debe usar `allowedOriginPatterns()`. Se separan origenes exactos de patrones automaticamente.
- Se mantiene compatibilidad con `MYSQL_URL` (Railway) via parsing en `start.sh`.
- `initialization-fail-timeout: -1` permite a HikariCP iniciar sin conexion inmediata a la BD.

## Problemas Encontrados

- `start.sh` estaba corrupto con lineas mezcladas (`# Mostrarecho`, `ego en target/`)
- `application-railway.yml` usaba `DATABASE_URL`/`MYSQL_USER`/`MYSQL_PASSWORD` pero Railway provee `MYSQLHOST`/`MYSQLUSER`/`MYSQLPASSWORD`
- CORS config con wildcards en `allowedOrigins()` causaria excepcion de Spring en runtime

## Pendientes / Siguiente Sesion

- Hacer push a develop y verificar que Railway redeploy sea exitoso
- Verificar en Railway Dashboard que las variables de entorno MySQL estan correctas
- Confirmar que `/api/process/dashboard` responde 200 desde el frontend

## Archivos Afectados

| Archivo                                            | Accion     | Descripcion                                            |
| -------------------------------------------------- | ---------- | ------------------------------------------------------ |
| start.sh                                           | Reescrito  | Wait-for-DB, parsing MYSQL_URL, logs seguros           |
| src/main/resources/application-railway.yml         | Modificado | Variables MySQL Railway, timeouts, HikariCP resiliente |
| src/main/java/com/bpmn/config/CorsConfig.java      | Modificado | Wildcard patterns via allowedOriginPatterns()          |
| src/main/java/com/bpmn/config/WebSocketConfig.java | Modificado | Wildcard patterns via setAllowedOriginPatterns()       |
