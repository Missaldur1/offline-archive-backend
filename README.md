# (Off)line Archive — Backend

## 1. Descripción
API REST universitaria para autenticación, catálogo, usuarios, pedidos, inventario, ubicaciones, contacto y administración. Usa PostgreSQL y sirve al frontend mediante `/api/v1`. Los pagos son simulados.

Frontend: https://github.com/Missaldur1/offline-archive-frontend

## 2. Tecnologías
Java 21; Spring Boot 3.3.5; Maven Wrapper 3.3.4 configurado para Maven 3.9.16; PostgreSQL; Spring Data JPA; Hibernate; Spring Security; JWT mediante JJWT 0.12.6; BCrypt; Flyway; Swagger/OpenAPI mediante springdoc 2.6.0; JUnit. Otras versiones se administran desde el padre Spring Boot del `pom.xml`.

## 3. Requisitos
Windows, Git, PowerShell, JDK 21, PostgreSQL y `psql`; Visual Studio Code es un editor recomendado. No se requiere Docker ni instalar Maven por separado. El wrapper necesita acceso a su distribución Maven y una caché de usuario accesible. Verifica `java -version` y configura `JAVA_HOME` o Java en `PATH`.

## 4. Descarga
Clona el repositorio independiente:
```powershell
git clone "https://github.com/Missaldur1/offline-archive-backend.git"
Set-Location offline-archive-backend
```

## 5. PostgreSQL local
Instala PostgreSQL para Windows desde su distribuidor oficial si todavía no está instalado; conserva los datos de cualquier instancia existente. Comprueba servicio y cliente, adaptando la versión de la ruta:
```powershell
Get-Service postgresql*
& "$env:ProgramFiles\PostgreSQL\17\bin\psql.exe" --version
```
El puerto habitual es 5432; el equipo original usa 5433. Confirma el puerto de tu instalación:
```powershell
& "$env:ProgramFiles\PostgreSQL\17\bin\psql.exe" -h localhost -p 5433 -U postgres -d postgres
```
Dentro de `psql`, comprueba si la base existe:
```sql
SELECT datname FROM pg_database WHERE datname = 'offline_archive';
```
Solo si no existe y tienes autorización:
```sql
CREATE DATABASE offline_archive;
```
Sal con `\q` y comprueba la conexión:
```powershell
& "$env:ProgramFiles\PostgreSQL\17\bin\psql.exe" -h localhost -p 5433 -U postgres -d offline_archive -c "SELECT current_database(), inet_server_port();"
```
Usa una base independiente terminada en `_test` para pruebas. No elimines ni vacíes bases existentes. **Flyway puede modificar el esquema** si inicias el backend contra una base con migraciones pendientes.

## 6. Variables de entorno
| Variable | Uso |
|---|---|
| DB_HOST, DB_PORT, DB_NAME, DB_USER | Conexión PostgreSQL; ajusta los valores al equipo |
| DB_PASSWORD | Contraseña PostgreSQL |
| JWT_SECRET | Clave JWT requerida de al menos 32 bytes UTF-8 |
| JWT_COOKIE_SECURE | `false` para HTTP local; `true` para cookie segura por HTTPS |
| CORS_ALLOWED_ORIGINS | Orígenes exactos del frontend |
| ADMIN_INITIAL_PASSWORD | Contraseña inicial cuando se crea el administrador |
| SERVER_PORT | Puerto HTTP, 8080 por defecto |
| RUN_POSTGRES_TESTS | `true` habilita pruebas PostgreSQL |

En PowerShell, ajusta los valores y no publiques secretos:
```powershell
$env:DB_HOST = "localhost"
$env:DB_PORT = "5433" # O 5432 según el equipo.
$env:DB_NAME = "offline_archive"
$env:DB_USER = "postgres"
$env:SERVER_PORT = "8080"
$env:JWT_COOKIE_SECURE = "false"
$env:CORS_ALLOWED_ORIGINS = "http://localhost:5173"
$env:RUN_POSTGRES_TESTS = "false"
$dbSeguro = Read-Host "Contraseña PostgreSQL" -AsSecureString
$adminSeguro = Read-Host "Contraseña inicial del administrador, si corresponde" -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $dbSeguro).Password
$env:ADMIN_INITIAL_PASSWORD = [System.Net.NetworkCredential]::new("", $adminSeguro).Password
```
Genera una clave aleatoria robusta para la sesión:
```powershell
$bytesJwt = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($bytesJwt) } finally { $rng.Dispose() }
$env:JWT_SECRET = [Convert]::ToBase64String($bytesJwt)
```
Guarda la clave de forma segura fuera del repositorio si debes conservarla. Para restaurarla sin mostrarla:
```powershell
$jwtSeguro = Read-Host "Clave JWT existente" -AsSecureString
$env:JWT_SECRET = [System.Net.NetworkCredential]::new("", $jwtSeguro).Password
if ([Text.Encoding]::UTF8.GetByteCount($env:JWT_SECRET) -lt 32) {
    throw "JWT_SECRET debe tener al menos 32 bytes UTF-8."
}
```
El backend usa los bytes UTF-8 del texto, sin decodificar Base64. Mantén la misma clave entre reinicios para conservar la validez de los tokens. Las variables quedan en texto para el proceso y sus hijos; Spring Boot no carga automáticamente un archivo `.env` arbitrario.

## 7. Ejecución
Tras configurar PostgreSQL, la base y las variables:
```powershell
.\mvnw.cmd -version
.\mvnw.cmd spring-boot:run
```
La dirección habitual es http://localhost:8080. Flyway valida y aplica migraciones pendientes al iniciar.

Para pruebas auxiliares:
```powershell
$env:SERVER_PORT = "18081"
$env:DB_NAME = "offline_archive_separacion_test"
$env:CORS_ALLOWED_ORIGINS = "http://localhost:5175"
```
La base se creó y utilizó en el equipo de referencia; en otro equipo debe crearse, previa autorización, antes de utilizarla.

## 8. Migraciones Flyway
- V1 crea el esquema, tablas y reglas de inventario y pedidos.
- V2 inserta datos maestros, catálogo, stock y administrador inicial.
- V3 actualiza el hash de la cuenta administrativa inicial.
- V4 crea el registro de sesiones renovables.

En una base nueva correctamente configurada no es necesario crear las tablas manualmente. No edites migraciones ya aplicadas. Durante la validación anterior Flyway advirtió que PostgreSQL 17 era más reciente que su última versión probada; las migraciones se validaron correctamente.

## 9. Swagger y API
- Swagger: http://localhost:8080/api/swagger-ui.html
- OpenAPI: http://localhost:8080/api/v3/api-docs
- Productos: http://localhost:8080/api/v1/productos

Si cambia `SERVER_PORT`, cambia el puerto en las direcciones.

## 10. Autenticación y administración
La API usa JWT y roles CLIENTE y ADMIN. El correo administrativo inicial es `admin@gmail.com`; en una base nueva configura `ADMIN_INITIAL_PASSWORD` antes del primer inicio. No uses credenciales de demostración históricas como credenciales seguras. Una cuenta existente no se restablece automáticamente al reiniciar.

Los refresh tokens se renuevan y revocan al cerrar sesión o cambiar contraseña. Un access token ya emitido puede continuar válido hasta expirar. Los endpoints administrativos exigen el rol correspondiente.

Limitación aceptada: login y registro del frontend admiten como máximo 10 caracteres, aunque el backend acepta claves más largas.

## 11. Pruebas y compilación
```powershell
.\mvnw.cmd test
.\mvnw.cmd clean package
```
Para integración crea una base independiente cuyo nombre termine en `_test`. Nunca uses la base habitual. Configura las variables para la base autorizada y verifica la conexión:
```powershell
$env:DB_NAME = "offline_archive_test"
& "$env:ProgramFiles\PostgreSQL\17\bin\psql.exe" -h $env:DB_HOST -p $env:DB_PORT -U $env:DB_USER -d $env:DB_NAME -c "SELECT current_database(), inet_server_port();"
# Continúa únicamente si el resultado identifica la base de pruebas autorizada.
$env:RUN_POSTGRES_TESTS = "true"
.\mvnw.cmd test
$env:RUN_POSTGRES_TESTS = "false"
```
Las pruebas pueden crear datos; usa una base aislada. Validación de la copia independiente: 14 pruebas aprobadas, sin fallos ni omisiones, incluidas las de PostgreSQL en `offline_archive_separacion_test`; `clean package` fue exitoso. Flyway aplicó V1–V4 y el administrador inicial pudo autenticarse. No se ha validado en otro computador.

## 12. Errores frecuentes
- Java o JAVA_HOME: verifica JDK 21 y `PATH`.
- Wrapper: verifica red y permisos de la caché.
- PostgreSQL detenido, puerto o contraseña incorrectos: comprueba servicio y conexión con `psql`.
- Base inexistente: créala solo con autorización y configura `DB_NAME`.
- JWT_SECRET ausente o corto: usa una clave robusta de 32 bytes UTF-8 como mínimo.
- ADMIN_INITIAL_PASSWORD ausente: configúrala cuando corresponda crear el administrador inicial.
- Puerto 8080 ocupado: cambia `SERVER_PORT` y la URL del frontend.
- CORS: añade el origen exacto del navegador, incluido el puerto.

## 13. Datos académicos
**Integrantes actuales:** Misael Rojas Pérez y Jeannette Figueroa.

DSY1104 — Desarrollo Fullstack II; sección Fullstack-003; profesor Freddy Campos; Duoc UC; Evaluación Parcial N.º 3. El historial Git conserva la autoría original de las contribuciones anteriores.

## 14. Ejecución con Docker (opcional, sin instalar dependencias locales)
El repositorio incluye `Dockerfile` y `.dockerignore`. Para levantar **PostgreSQL + Backend + Frontend** juntos en cualquier equipo con Docker Desktop:

1. Clona ambos repositorios dentro de una misma carpeta padre:
   ```powershell
   git clone https://github.com/Missaldur1/offline-archive-backend.git
   git clone https://github.com/Missaldur1/offline-archive-frontend.git
   ```
2. Coloca el archivo `docker-compose.yml` en esa carpeta padre (al mismo nivel que ambas carpetas) y ejecuta:
   ```powershell
   docker compose up --build -d
   ```
3. URLs disponibles:
   - **Frontend:** http://localhost:5173
   - **Swagger UI:** http://localhost:8080/api/swagger-ui.html
   - **Admin inicial:** `admin@gmail.com` / `Admin123`
4. Para detener los contenedores:
   ```powershell
   docker compose down
   ```
# Docker Compose (repositorios hermanos)

Clona `offline-archive-backend` y `offline-archive-frontend` como carpetas hermanas. El archivo versionado está en `offline-archive-backend/docker-compose.yml`. Desde esa carpeta, copia `.env.example` a `.env` y sustituye las credenciales por valores propios; usa una clave JWT aleatoria de al menos 32 bytes. Ejecuta `docker compose config --quiet` y `docker compose up --build -d`. El frontend queda en `http://localhost:5173` y Swagger en `http://localhost:8080/api/swagger-ui.html`.

Los puertos pueden cambiarse con `FRONTEND_PORT` y `BACKEND_PORT`; ajusta también `CORS_ALLOWED_ORIGINS` y `VITE_API_URL` a las direcciones del navegador y reconstruye el frontend. PostgreSQL no se publica en el host y el backend lo alcanza por el nombre `postgres`. `JWT_COOKIE_SECURE=false` es para HTTP local; usa HTTPS y cookies seguras en despliegues reales. Conserva las credenciales de PostgreSQL cuando reutilices el volumen: cambiar `.env` no cambia la contraseña almacenada en una base existente.

Las contraseñas nuevas requieren al menos cuatro caracteres y como máximo 72 bytes UTF-8; el login también admite contraseñas existentes más cortas. BCrypt no debe recibir más de 72 bytes. Las pruebas PostgreSQL requieren `RUN_POSTGRES_TESTS=true` y una base aislada cuyo nombre termine en `_test`.

Si Flyway informa `42P07` para `sesion_renovable`, compara primero la tabla y `flyway_schema_history`: una tabla existente sin el registro de la migración correspondiente indica un esquema y un historial inconsistentes. Respalda y analiza la instalación antes de cualquier reparación manual; no ejecutes `clean`, `repair` ni elimines tablas automáticamente. El error histórico concreto no pudo inspeccionarse en este equipo.
