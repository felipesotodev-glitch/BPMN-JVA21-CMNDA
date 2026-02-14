# Bitacora - 2026-02-14 - Configuracion Inicial del Proyecto

## Resumen

Se configuro toda la documentacion y archivos de configuracion del proyecto BPMN Approval System,
reemplazando archivos heredados de proyectos anteriores (PEP, ParkingCloud, POC-FRemp-ANG20).

## Cambios Realizados

- [x] Documentacion completa de requisitos en DOC/requisitos.txt (de 3 lineas a ~360 lineas)
- [x] Creacion de 13 archivos de skills en .copilot/skills/
- [x] Reescritura de .copilot/agent.config.json para BPMN
- [x] Reescritura completa de .github/copilot-instructions.md
- [x] Actualizacion de .github/workflows/ (sonarqube-analysis.yml + README.md)
- [x] Actualizacion de .vscode/settings.json (Java 21, Angular 17, BPMN)
- [x] Limpieza de archivos obsoletos en DOC/
- [x] Definicion de regla de Bitacora en copilot-instructions.md

## Decisiones Tecnicas

- Se eligio Camunda 7.20.0 (no 8.x) por compatibilidad con Spring Boot embebido.
- JSON estandar definido con estructura de stages[] + metrics para comunicacion entre etapas.
- Framework explicito: Spring Boot (prohibido Quarkus) documentado como regla critica.
- Angular 20 con Standalone Components (no NgModules).
- Base de datos: MySQL 8.x con Stored Procedures (sin ORM/JPA).

## Problemas Encontrados

- Todos los archivos de configuracion pertenecian a proyectos anteriores no relacionados.
  Solucion: Reescritura completa de cada archivo.

## Pendientes / Siguiente Sesion

- Generar codigo backend: pom.xml, application.yml, clases Java, proceso BPMN
- Generar codigo frontend: Angular project, componentes, servicios, rutas
- Crear archivo approval-process.bpmn
- Configurar proxy Angular -> Spring Boot

## Archivos Afectados

| Archivo                                                   | Accion     | Descripcion                                        |
| --------------------------------------------------------- | ---------- | -------------------------------------------------- |
| DOC/requisitos.txt                                        | Modificado | Documentacion completa de requisitos (9 secciones) |
| .copilot/agent.config.json                                | Modificado | Configuracion agente BPMN                          |
| .copilot/skills/\*.json (13 archivos)                     | Creado     | Skills de referencia del proyecto                  |
| .github/copilot-instructions.md                           | Modificado | Instrucciones Copilot para BPMN                    |
| .github/workflows/sonarqube-analysis.yml                  | Modificado | CI/CD Maven + Angular                              |
| .github/workflows/README.md                               | Modificado | Documentacion workflows                            |
| .vscode/settings.json                                     | Modificado | Configuracion IDE Java 21 + Angular 17             |
| DOC/01-06\_\*.md + REBRANDING                             | Eliminado  | Archivos obsoletos de POC-FRemp-ANG20              |
| DOC/Bitacora/2026-02-14_configuracion-inicial-proyecto.md | Creado     | Primera entrada de bitacora                        |
