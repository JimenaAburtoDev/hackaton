# Plantilla de evaluacion (SQL Server + Spring Boot + Angular + Docker)

Una tabla maestra (`categoria`) y una transaccional (`producto`) con **eliminacion logica**
(`estado` 1 = activo, 0 = eliminado). En el examen solo renombras entidades, campos y datos.

| Carpeta | Contenido | Version |
|---|---|---|
| `db/` | Script SQL Server + docker-compose (BD + inicializacion) | SQL Server 2022 (SSMS 22 se conecta sin problema) |
| `backend/` | Spring Boot + JPA + Swagger + importar/exportar | JDK 25, Spring Boot 3.5.9, springdoc 2.8.9 |
| `frontend/` | Angular standalone + nginx | Angular 19, Node 22 |
| `docs/` | Diccionario de datos (plantilla), CSV de prueba | |

## 1. Ejecutar en local

```bash
# 1) Base de datos (o ejecuta db/01_script.sql en SSMS contra tu SQL Server local)
cd db && cp .env.example .env && docker compose up -d
docker compose logs db-init        # debe terminar sin errores

# 2) Backend  -> http://localhost:8080/swagger-ui.html
cd backend && mvn spring-boot:run

# 3) Frontend -> http://localhost:4200  (proxy /api -> localhost:8080)
cd frontend && npm install && npm start
```

Si ya tienes un SQL Server local en el puerto 1433, cambia el mapeo en `db/docker-compose.yml`
(`"14330:1433"`) y arranca el backend con `DB_PORT=14330`. Si tu `sa` tiene otra clave: `DB_PASS=...`.

## 2. Endpoints (Swagger / Postman)

| Accion | Metodo y ruta |
|---|---|
| Listar activos | `GET /api/productos` |
| Listar eliminados | `GET /api/productos/eliminados` |
| Registrar | `POST /api/productos` |
| Editar | `PUT /api/productos/{id}` |
| Eliminar (logico) | `DELETE /api/productos/{id}` |
| Restaurar | `PATCH /api/productos/{id}/restaurar` |
| Importar CSV/Excel | `POST /api/productos/importar` (form-data, campo `file`) |
| Exportar PDF | `GET /api/productos/exportar/pdf` |
| Exportar Excel | `GET /api/productos/exportar/excel` |
| Categorias | `GET/POST/PUT/DELETE /api/categorias`, `PATCH /api/categorias/{id}/restaurar` |

Cuerpo para registrar/editar:
```json
{ "nombre": "Mouse", "precio": 25.50, "categoria": { "id": 1 } }
```
Archivo de importacion: fila 1 = encabezado, columnas `nombre | precio | idCategoria`
(coma o punto y coma; `.csv`, `.xlsx` o `.xls`). Ejemplo en `docs/importar_ejemplo.csv`.
Si una fila es invalida no se importa nada y el error indica el numero de fila.

## 3. Checklist de adaptacion para el examen (en este orden)

1. **SQL** (`db/01_script.sql`): renombra tablas/columnas/constraints y datos. Manten `estado BIT` y la vista con JOIN.
2. **Backend**: en IntelliJ usa *Refactor > Rename* (Shift+F6) sobre `Producto`, `Categoria` y sus campos
   (renombra clase, repositorio, servicio, controlador). Despues ajusta:
   - `@Table(name=...)` y `@Column(name=...)` en `model/` para que coincidan con el SQL.
   - Rutas `@RequestMapping("/api/...")` en los controladores.
   - Campos nuevos: entidad + `registrar/actualizar` + columnas de `importar` (`ProductoService`) + exportar PDF/Excel.
3. **Frontend**: renombra `models/modelos.ts`, los dos servicios (URL `/api/...`), el componente, y los campos del
   formulario y de la tabla. Validaciones en `form = this.fb.group(...)`.
4. **Prueba completa** con la lista del punto 5 antes de desplegar.

## 4. Despliegue en AWS (3 instancias EC2, una por capa)

Usa Ubuntu 22.04/24.04 en las tres, **misma VPC**. La BD necesita minimo 2 GB de RAM (`t3.small` o mayor).
Instala Docker en cada una:
```bash
curl -fsSL https://get.docker.com | sudo sh && sudo usermod -aG docker $USER   # cierra y abre sesion
```

### Security Groups
| SG | Entrada |
|---|---|
| `sg-frontend` | 80 desde 0.0.0.0/0 · 22 desde TU IP |
| `sg-backend` | 8080 desde 0.0.0.0/0 (Swagger/Postman) · 22 desde TU IP |
| `sg-db` | **1433 solo desde `sg-backend`** · sin ninguna regla desde 0.0.0.0/0 · 22 solo desde `sg-backend` |

La BD queda sin acceso directo desde Internet. (Necesita salida a Internet para descargar la imagen de Docker:
deja la regla de salida por defecto.)

### Orden de despliegue
Copia cada carpeta a su instancia (`scp -i clave.pem -r db ubuntu@IP:~/`) y en cada una:

```bash
# EC2 de BD
cd db && cp .env.example .env && nano .env      # DB_PASS
docker compose up -d && docker compose logs db-init

# EC2 de backend  (DB_HOST = IP PRIVADA de la EC2 de BD)
cd backend && cp .env.example .env && nano .env
docker compose up -d --build

# EC2 de frontend (BACKEND_URL = http://IP_PRIVADA_BACKEND:8080)
cd frontend && cp .env.example .env && nano .env
docker compose up -d --build
```
Frontend: `http://IP_PUBLICA_FRONTEND` · Swagger: `http://IP_PUBLICA_BACKEND:8080/swagger-ui.html`

### Administrar SQL Server con SSMS por tunel SSH
Abre el tunel (PowerShell) pasando por el backend, que si tiene acceso a la BD:
```powershell
ssh -i C:\ruta\clave.pem -N -L 14330:IP_PRIVADA_DB:1433 ubuntu@IP_PUBLICA_BACKEND
```
Deja esa ventana abierta. En SSMS 22: Server name `127.0.0.1,14330` · Authentication *SQL Server Authentication*
· login `sa` · en *Options > Connection Properties* marca **Trust server certificate**.

Para demostrar el aislamiento: `Test-NetConnection IP_DB -Port 1433` desde tu PC debe fallar.

## 5. Lista de pruebas (hazla en casa hasta que todo pase)

1. `docker compose logs db-init` sin errores; en SSMS hay 10 categorias y 12 productos.
2. Swagger abre; `GET /api/productos` devuelve 12.
3. Registrar, editar, eliminar y restaurar desde Swagger y desde Angular.
4. Registrar con nombre vacio o precio negativo muestra error en Angular y 400 en Swagger.
5. Importar `docs/importar_ejemplo.csv` y un `.xlsx` con las mismas columnas (+10 registros).
6. Exportar PDF y Excel abren correctamente con los datos.
7. `docker compose up -d --build` funciona en las tres carpetas desde cero (`docker compose down -v` antes).
8. En AWS: frontend carga, CRUD funciona, SSMS conecta por tunel y el puerto 1433 no responde desde tu PC.

## 6. Solucion rapida de problemas

| Sintoma | Causa habitual |
|---|---|
| `Login failed for user 'sa'` | `DB_PASS` distinto entre `db/.env` y `backend/.env`, o contrasena sin complejidad (>=8, mayus, minus, numero, simbolo) |
| `PKIX path building failed` | Falta `trustServerCertificate=true` en la URL JDBC (ya esta en `application.properties`) |
| Backend arranca antes que la BD | Levanta primero `db`; el backend en Docker se reinicia solo (`restart: unless-stopped`) |
| `/api` devuelve 502 en el frontend | `BACKEND_URL` mal escrito o `sg-backend` no permite 8080 desde el frontend |
| `Invalid object name 'producto'` | `@Table`/`@Column` no coinciden con el SQL, o no se ejecuto el script |
| Importacion rechazada | Archivo con columnas en otro orden o `idCategoria` inexistente (el mensaje da la fila) |

## 7. Modelado y prototipo (ADS / PBD)

- **Vertabelo**: modela las mismas tablas (PK, FK, `estado`), genera el script para SQL Server y comparalo con `01_script.sql`.
  Marca cual es maestra y cual transaccional.
- **Diccionario de datos**: completa `docs/diccionario_datos.md`.
- **Figma**: 4 pantallas = listado (con pestanas Activos/Eliminados), formulario registrar/editar,
  confirmacion de eliminar, importar/exportar. Es lo que implementa el frontend.
