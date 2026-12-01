# Plantilla Hackathon — SQL Server + Spring Boot + Angular + Docker + AWS

Caso de ejemplo: **matrícula escolar**. Está hecha para que, cuando te den el caso, solo cambies
nombres, campos y datos. Todo lo que debes cambiar está marcado con el comentario **`ADAPTAR`**
(en IntelliJ/VS Code: `Ctrl + Shift + F` → buscar `ADAPTAR`).

> **Importante:** esta plantilla se armó sin poder compilarla ni ejecutarla en el entorno donde fue
> generada. **Pruébala completa antes de la evaluación** (sección 2) y corrige lo que tu versión de
> Java/Angular/Docker te marque. Eso también te sirve para conocerla de memoria.

---

## 1. Estructura

```
plantilla-hackathon/
├── db/script.sql               ← tablas, auditoría, 10 inserts, vista con JOIN, consultas JOIN
├── db/operaciones_gestion.sql  ← listar, modificar, eliminar lógico, restaurar (para SSMS)
├── backend/                    ← Spring Boot 3 (JDK 17, Maven), Swagger, Dockerfile
├── frontend-src/               ← archivos Angular para copiar sobre tu proyecto (ver 2.3)
├── datos/estudiantes_ejemplo.csv ← CSV de 10 registros para probar la importación
└── docker-compose.yml          ← levanta BD + backend + frontend en local
```

**Auditoría (en TODAS las tablas):** `estado` (1 activo / 0 eliminado lógico) +
`fecha_registro`, `fecha_actualizacion`, `fecha_eliminacion`, `fecha_restauracion`.
En el backend viven en `model/Auditable.java` (no se toca) y las entidades solo hacen `extends Auditable`.

---

## 2. Cómo probarla (hazlo antes del examen)

### 2.1 Todo con Docker (lo más rápido)
1. Crea el frontend (2.3) y renombra su carpeta a `frontend` dentro de `plantilla-hackathon/`.
2. `docker compose up --build`
3. Frontend: http://localhost — Swagger: http://localhost:8080/swagger-ui.html

> `db-init` usa `sqlcmd` dentro de la imagen de SQL Server 2022. Si tu imagen no lo trae, ejecuta
> `db/script.sql` desde SSMS conectándote a `localhost,1433` (usuario `sa`, clave `Hackathon2026`).

### 2.2 Backend sin Docker
1. Ejecuta `db/script.sql` en SSMS.
2. `cd backend && mvn spring-boot:run` (o ejecutar `HackathonApplication` desde el IDE).
   Variables opcionales: `DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD` (por defecto localhost / sa / Hackathon2026).

### 2.3 Frontend (Angular 17 o superior)
```bash
ng new frontend --standalone --routing=false --style=css --skip-git
```
1. Copia **el contenido** de `frontend-src/` encima del proyecto (reemplaza `src/main.ts`, agrega `src/app/...`,
   `proxy.conf.json`, `Dockerfile`, `nginx.conf.template`, `.dockerignore`).
2. **Borra** los archivos por defecto de `src/app/` (`app.ts`/`app.component.*`, `app.html`, `app.css`, `app.spec.ts`,
   `app.routes.ts`, `app.config.ts` viejo) y deja solo los de la plantilla.
3. Desarrollo: `ng serve --proxy-config proxy.conf.json` → http://localhost:4200 (el proxy envía `/api` al backend en :8080).

---

## 3. QUÉ CAMBIAR cuando te den el caso

Ejemplo: te piden **Paciente** (dni, nombres, apellidos, fecha_nacimiento, telefono, tipo_sangre).

| # | Archivo | Qué cambiar |
|---|---------|-------------|
| 1 | `db/script.sql` | Nombre de BD, tablas, columnas, restricciones y los 10+ INSERT. **Conserva** las 5 columnas de auditoría en cada tabla. Cambia la vista `vw_matricula_detalle` y los JOIN de demostración. |
| 2 | `backend/.../application.properties` | `DB_NAME` por defecto (si cambió el nombre de la BD). |
| 3 | `model/Estudiante.java` | Renombrar clase (IDE → *Refactor → Rename*), `@Table`, campos, `@Column(name=...)`, validaciones (`@NotBlank`, `@Pattern`, `@Past`, `@Email`, `@Size`) y getters/setters. |
| 4 | `repository/EstudianteRepository.java` | Renombrar; cambiar `existsByDni...` por el campo único del caso (`existsByCodigo`, etc.). |
| 5 | `service/EstudianteService.java` | `registrar` (validación de único), `actualizar` (copiar cada campo), `construirDesdeFila` (mapeo del CSV/Excel), `NUM_COLUMNAS_IMPORT`. |
| 6 | `service/ExportService.java` | `TITULOS`, `fila(...)`, `TITULO_REPORTE`, nombre de hoja Excel. |
| 7 | `controller/EstudianteController.java` | `@RequestMapping("/api/estudiantes")`, `@Tag`, texto de `@Operation`. |
| 8 | `GradoController / Grado*` y `MatriculaController` | Segunda maestra (combos) y consulta JOIN: renombrar o borrar si el caso no las usa. |
| 9 | `estudiante.model.ts` | Interfaz con **los mismos nombres** que los atributos Java (camelCase). |
| 10 | `estudiante.service.ts` | `private readonly api = '/api/estudiantes'`. |
| 11 | `estudiantes.component.ts` | Título; un `<div class="campo">` por campo; el `form` con validadores; los objetos en `guardar()` y `editar()`; nombres de archivos exportados; columnas de la tabla. |

**Regla para no equivocarte:** un campo nuevo debe aparecer en **7 sitios**:
SQL → Entity → `actualizar()` → `construirDesdeFila()`/`fila()` (export) → modelo TS → formulario/tabla Angular.

### Si la entidad principal tiene llave foránea (ej. Matrícula → Estudiante y Grado)
- Entity: guarda el FK como entero simple (evita problemas de serialización):
  ```java
  @NotNull(message = "El grado es obligatorio")
  @Column(name = "id_grado", nullable = false)
  private Integer idGrado;
  ```
- Copia `GradoController` para exponer la lista del combo (`GET /api/grados`) y en Angular carga ese listado
  y usa un `<select formControlName="idGrado">`.
- Para mostrar nombres en el listado, usa una vista con JOIN (como `vw_matricula_detalle` + `MatriculaController`).

### Si piden CRUD de otra tabla además de la principal
Copia `Estudiante*` (model, repository, service, controller) con otro nombre y repite la tabla 3.
El frontend se clona igual (model + service + component).

---

## 4. Mapa de criterios de evaluación → cómo demostrarlos

### ADS — Prototipo (Figma) · 3 pts
Pantallas mínimas: **Listado** (con filtros Activos/Eliminados) · **Registro/Edición** (con mensajes de validación) ·
**Confirmación de eliminar** · **Eliminados + Restaurar** · **Importar CSV/Excel** · **Exportar PDF/Excel**.
Conecta las pantallas con flujos (Prototype) y usa los mismos nombres de campos del caso.

### PBD — Base de datos (Vertabelo + SQL Server) · 1 + 2 + 1 pts
- **Estructura física (1):** diagrama físico en Vertabelo con PK, FK, tipos, UNIQUE, CHECK y los 5 campos de auditoría;
  **tablas maestras** (grado, estudiante) y **transaccional** (matrícula). Exporta imagen y el diccionario (sección 7).
- **Consultas/vistas con JOIN (2):** `db/script.sql` trae 3 consultas (INNER, LEFT, JOIN+GROUP BY) y la vista.
- **Implementación (1):** ejecutar el script; mostrar los 10 INSERT, y en `db/operaciones_gestion.sql`
  modificación, listado y eliminación lógica.

### TSW — Servicios web (Swagger/Postman) · 1 pt c/u
Abrir `http://<host>:8080/swagger-ui.html` y probar **en este orden**:
1. **Registrar** `POST /api/estudiantes`
   ```json
   {"dni":"71234567","nombres":"Valeria","apellidos":"Campos Rivera","fechaNacimiento":"2013-05-20","correo":"valeria@correo.com","telefono":"987654321"}
   ```
2. **Editar** `PUT /api/estudiantes/{id}` (mismo JSON con algún dato distinto) → se llena `fechaActualizacion`.
3. **Eliminar** `DELETE /api/estudiantes/{id}` → pasa a `estado=false`, se llena `fechaEliminacion`.
   Ver eliminados: `GET /api/estudiantes?estado=false`.
4. **Restaurar** `PATCH /api/estudiantes/{id}/restaurar` → `estado=true`, se llena `fechaRestauracion`.
5. **Importar** `POST /api/estudiantes/importar` con `datos/estudiantes_ejemplo.csv` (o un .xlsx con la misma cabecera y 10 filas).
6. **Exportar PDF** `GET /api/estudiantes/exportar/pdf` y **Excel** `GET /api/estudiantes/exportar/excel`
   (en Swagger: botón *Download file*). Con ≥10 registros activos.

### PFE — Frontend Angular · 0.5 / 1 pts
Todo está en `estudiantes.component.ts`: conexión con **Services** (`estudiante.service.ts`), listar, registrar,
actualizar, eliminar lógico, restaurar (pestaña *Eliminados*), **validación** de obligatorios y tipos (`Validators` +
mensajes), y reportes PDF/Excel (botones que llaman al backend).

### RCO — Redes y contenedores · 1.5 + 1.5 pts → ver sección 5

---

## 5. Despliegue en AWS: 3 EC2 independientes + 3 capas

Memoria: SQL Server necesita **mínimo 2 GB de RAM** (usa `t3.small` o mayor para la BD; `t2.micro` falla).
Crea 3 instancias en la **misma VPC** y anota las **IP privadas**. Crea 3 Security Groups:

| SG | Entrada (Inbound) |
|----|-------------------|
| `sg-front` | 80 desde `0.0.0.0/0` · 22 desde **tu IP** |
| `sg-back`  | 8080 desde `sg-front` (y desde tu IP si quieres Swagger directo) · 22 desde **tu IP** |
| `sg-db`    | **1433 solo desde `sg-back`** (origen = el SG, no una IP). **Sin ninguna regla 0.0.0.0/0.** |

Instalar Docker en cada EC2 (Amazon Linux 2023):
```bash
sudo dnf install -y docker git
sudo systemctl enable --now docker
sudo usermod -aG docker ec2-user      # cerrar sesión y volver a entrar
```
(Ubuntu: `sudo apt-get update && sudo apt-get install -y docker.io git` y `usermod -aG docker ubuntu`.)

### 5.1 EC2-DB (capa de datos)
```bash
docker run -d --name sqlserver --restart unless-stopped \
  -e ACCEPT_EULA=Y -e MSSQL_SA_PASSWORD='Hackathon2026' \
  -p 1433:1433 -v sqldata:/var/opt/mssql \
  mcr.microsoft.com/mssql/server:2022-latest
```
El script se carga después por el túnel con SSMS (5.4), o directo:
```bash
docker cp script.sql sqlserver:/tmp/script.sql
docker exec sqlserver /opt/mssql-tools18/bin/sqlcmd -C -S localhost -U sa -P 'Hackathon2026' -i /tmp/script.sql
```

### 5.2 EC2-Backend (capa de lógica)
```bash
cd backend
docker build -t hackathon-backend .
docker run -d --name backend --restart unless-stopped -p 8080:8080 \
  -e DB_HOST=<IP_PRIVADA_DB> -e DB_PORT=1433 -e DB_NAME=hackathon_db \
  -e DB_USER=sa -e DB_PASSWORD='Hackathon2026' \
  hackathon-backend
```
Verificar: `docker logs -f backend` y `curl http://localhost:8080/api/estudiantes`.

### 5.3 EC2-Frontend (capa de presentación)
```bash
cd frontend
docker build -t hackathon-frontend .
docker run -d --name frontend --restart unless-stopped -p 80:80 \
  -e BACKEND_HOST=<IP_PRIVADA_BACKEND> -e BACKEND_PORT=8080 \
  hackathon-frontend
```
Abrir `http://<IP_PUBLICA_FRONT>` — Swagger también disponible en `http://<IP_PUBLICA_FRONT>/swagger-ui.html`.
Si `ng build` se queda sin memoria en la instancia, usa una más grande o crea swap.

### 5.4 SSMS por túnel SSH (BD aislada de Internet)
Desde tu PC (el túnel sale desde el Backend o Frontend, que sí tienen acceso al SG de la BD;
con el Frontend, agrega 1433 desde `sg-front` en `sg-db`):
```bash
ssh -i clave.pem -L 14330:<IP_PRIVADA_DB>:1433 ec2-user@<IP_PUBLICA_BACKEND>
```
Deja esa terminal abierta. En SSMS: **Server name** `127.0.0.1,14330` · Authentication *SQL Server Authentication* ·
`sa` / clave · pestaña *Options → Connection Properties* → marcar **Trust server certificate**.
(Se usa 14330 para no chocar con un SQL Server local en el 1433.)

**Prueba de aislamiento:** desde tu PC, `Test-NetConnection <IP_PUBLICA_DB> -Port 1433` (PowerShell) debe fallar,
y el SG de la BD no debe mostrar `0.0.0.0/0` en 1433.

---

## 6. Errores comunes (revisar antes de entregar)
- **400 "Datos inválidos"**: revisa el mensaje; la fecha va `yyyy-MM-dd`, el DNI son 8 dígitos.
- **El Angular no llega al backend**: en desarrollo falta `--proxy-config proxy.conf.json`; en AWS falta `BACKEND_HOST`.
- **Backend no conecta a la BD**: `DB_HOST` debe ser la **IP privada** del EC2-DB; el SG de la BD debe permitir 1433 desde `sg-back`.
- **"Invalid column name"**: el `@Column(name=...)` no coincide con la columna del SQL.
- **Import falla por DNI**: duplicado, o el Excel guardó el DNI como número (se completan ceros hasta 8 dígitos).
- **CSV desde Excel en español** usa `;` como separador: el backend detecta `,` o `;` solo.
- Un campo nuevo que no aparece en pantalla: falta en el modelo TS, en `patchValue` o en la tabla.

---

## 7. Plantilla de diccionario de datos (PBD)

| Tabla | Tipo | Columna | Tipo de dato | Nulo | Clave / Restricción | Descripción |
|-------|------|---------|--------------|------|---------------------|-------------|
| grado | Maestra | id_grado | INT IDENTITY | No | PK | Identificador |
| grado | Maestra | nombre | NVARCHAR(50) | No | UNIQUE | Nombre del grado |
| grado | Maestra | nivel | NVARCHAR(20) | No | | Primaria / Secundaria |
| estudiante | Maestra | id_estudiante | INT IDENTITY | No | PK | Identificador |
| estudiante | Maestra | dni | VARCHAR(8) | No | UNIQUE, CHECK LEN=8 | Documento de identidad |
| estudiante | Maestra | nombres | NVARCHAR(100) | No | | Nombres |
| estudiante | Maestra | apellidos | NVARCHAR(100) | No | | Apellidos |
| estudiante | Maestra | fecha_nacimiento | DATE | No | | Fecha de nacimiento |
| estudiante | Maestra | correo | NVARCHAR(120) | Sí | | Correo electrónico |
| estudiante | Maestra | telefono | VARCHAR(9) | Sí | | Teléfono |
| matricula | Transaccional | id_matricula | INT IDENTITY | No | PK | Identificador |
| matricula | Transaccional | id_estudiante | INT | No | FK → estudiante | Estudiante matriculado |
| matricula | Transaccional | id_grado | INT | No | FK → grado | Grado asignado |
| matricula | Transaccional | anio_academico | INT | No | | Año académico |
| matricula | Transaccional | fecha_matricula | DATE | No | | Fecha de la matrícula |
| matricula | Transaccional | monto | DECIMAL(10,2) | No | CHECK ≥ 0 | Monto pagado |
| *(todas)* | | estado | BIT | No | DEFAULT 1 | 1 activo / 0 eliminado lógico |
| *(todas)* | | fecha_registro | DATETIME2 | No | DEFAULT SYSDATETIME() | Auditoría: registro |
| *(todas)* | | fecha_actualizacion | DATETIME2 | Sí | | Auditoría: actualización |
| *(todas)* | | fecha_eliminacion | DATETIME2 | Sí | | Auditoría: eliminación |
| *(todas)* | | fecha_restauracion | DATETIME2 | Sí | | Auditoría: restauración |
