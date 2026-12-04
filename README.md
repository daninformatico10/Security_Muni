# Security Muni (`Security_Muni`)

Aplicación móvil nativa para Android desarrollada en **Kotlin** y **Jetpack Compose** bajo arquitectura **MVVM estricta**, integrada con un microservicio **Spring Boot + MySQL** para el monitoreo, reporte vecinal y gestión de incidentes de seguridad comunal en la **Municipalidad de San Joaquín** (Evaluación Parcial 4 — Asignatura **DSY1105 Desarrollo de Aplicaciones Móviles**, Duoc UC).

---

## 1. Nombre del Proyecto
**Security Muni — `Security_Muni`**
- **Aplicación Android:** `app/` (`package com.example.myapplication`)
- **Microservicio Backend:** `backend/` (`cl.duoc:security-muni-backend`, Spring Boot 3.4 + MySQL 8)

---

## 2. Integrantes del Equipo y Roles

| Integrante | Rol Principal | Responsabilidades en el Proyecto |
| :--- | :--- | :--- |
| **German Felipe Letelier Muñoz** | Arquitectura MVVM, Capa de Datos, Backend MySQL & Testing | Modelos y persistencia Room v4 (`AppDatabase`, `CasoDao`, `UsuarioDao`), cliente Retrofit (`ApiService`, `RetrofitClient`), repositorios con respaldo offline, microservicio Spring Boot + MySQL con `BCryptPasswordEncoder`, pruebas unitarias (`JUnit 4`, `MockK`) y firma `.jks` / `app-release.apk`. |
| **Compañero de Equipo (`SJ-Alumno`)** | Interfaz Jetpack Compose, Recursos Nativos & Flujos UI | Pantallas Material 3 (`LoginScreen`, `RegistroScreen`, `Navegacion`, `CasosScreen`, `MapaCasosScreen`), tema e iconografía institucional (`ui/theme/`, `res/mipmap-*`), integración nativa de **Cámara** (`CamaraFotos.kt` + `FileProvider`) y **GPS / Google Maps** (`GPS.kt`, `GoogleMaps.kt`). |

---

## 🔒 Distribución Privada y Seguridad Institucional

> [!IMPORTANT]
> **APK de Distribución Privada e Institucional (No Publicado en Google Play Store):**
> El ejecutable firmado (`app-release.apk`) está diseñado exclusivamente para **distribución privada e interna** dentro de la **Municipalidad de San Joaquín**, entregándose únicamente a inspectores municipales y vecinos/usuarios autorizados mediante canales institucionales controlados (MDM / enlace interno municipal), **sin exposición pública en Google Play Store**.

Medidas de seguridad implementadas:
1. **Contraseñas propias por usuario con BCrypt:** Cada usuario crea su propia contraseña (mínimo 6 caracteres, con confirmación y validación de correo único). En el backend MySQL se almacena exclusivamente su hash criptográfico mediante `BCryptPasswordEncoder` (`@JsonProperty(access = WRITE_ONLY)` evita exponer el hash en respuestas JSON).
2. **Firma Digital Propia (`APK Signature Scheme v2`):** Firmado con el keystore institucional `security_muni_release.jks` para impedir adulteraciones del paquete instalable.
3. **Protección de Sesión Local:** `SessionManager` excluye el archivo `segurapp_session.xml` de respaldos en la nube y transferencias entre dispositivos (`backup_rules.xml` y `data_extraction_rules.xml`).

---

## 3. Funcionalidades Principales y Recursos Nativos

1. **Registro e Inicio de Sesión Real Multiusuario:**
   - Registro con contraseña propia y campo de confirmación con botones `Mostrar`/`Ocultar`, validación reactiva de longitud mínima (6+ caracteres), coincidencia de claves, edad (18–99) y bloqueo de correos duplicados.
   - Inicio de sesión contra el microservicio **Spring Boot + MySQL** (BCrypt) y respaldo automático en **Room SQLite v4** cuando no hay red.
   - Cuenta inicial de demostración precargada automáticamente si la base está vacía: usuario `admin` / contraseña `123`.
2. **Gestión CRUD Completa de Reportes (`CasosScreen.kt`):**
   - Listado reactivo de incidentes comunales sincronizados en tiempo real con MySQL (`GET /api/casos`).
   - Consulta de detalle modal (`GET /api/casos/{id}`), creación (`POST /api/casos`), cambio cíclico de estado (`Pendiente` → `En evaluación` → `Cerrado`, `PUT /api/casos/{id}`) y eliminación con confirmación (`DELETE /api/casos/{id}`).
3. **Recurso Nativo 1 — Cámara Fotográfica (`CamaraFotos.kt` + `FileProvider`):**
   - Permiso `CAMERA` en tiempo de ejecución, URI persistente con `rememberSaveable` y almacenamiento seguro en `filesDir` mediante `FileProvider`.
4. **Recurso Nativo 2 — GPS y Google Maps (`GPS.kt`, `GoogleMaps.kt`, `MapaCasosScreen.kt`):**
   - Solicitud `ACCESS_FINE_LOCATION` + `ACCESS_COARSE_LOCATION` (`RequestMultiplePermissions`), lectura con `FusedLocationProviderClient` y selección interactiva en mapa (`onMapLongClick`).
5. **Integración de APIs Externas:**
   - **Open-Meteo:** Muestra en `Clima en San Joaquín` temperatura, viento y recomendación operativa de patrullaje.
   - **Nominatim OpenStreetMap:** Geocodificación inversa de coordenadas GPS hacia direcciones legibles.

---

## 4. Endpoints Utilizados (Microservicio MySQL + APIs Externas)

### A. Microservicio Propio Spring Boot + MySQL (`http://10.0.2.2:8080/` en emulador / `http://localhost:8080/` en PC)

| # | Método HTTP | Ruta / Endpoint | Controlador Backend | Interfaz Android (`ApiService`) | Descripción |
| :---: | :---: | :--- | :--- | :--- | :--- |
| 1 | `GET` | `/api/casos` | `CasoController` | `obtenerCasos()` | Lista todos los reportes desde MySQL y sincroniza Room. |
| 2 | `GET` | `/api/casos/{id}` | `CasoController` | `obtenerCasoPorId(id)` | Consulta el detalle actualizado de un reporte en MySQL. |
| 3 | `POST` | `/api/casos` | `CasoController` | `crearCaso(caso)` | Inserta un nuevo incidente comunal en la tabla `casos_seguridad`. |
| 4 | `PUT` | `/api/casos/{id}` | `CasoController` | `actualizarCaso(id, caso)` | Actualiza el estado o datos del incidente en MySQL. |
| 5 | `DELETE` | `/api/casos/{id}` | `CasoController` | `eliminarCaso(id)` | Elimina el reporte de MySQL (`204 No Content`). |
| 6 | `POST` | `/api/usuarios/login` | `UsuarioController` | `iniciarSesion(request)` | Valida usuario/correo y contraseña contra hash BCrypt en MySQL. |
| 7 | `POST` | `/api/usuarios` | `UsuarioController` | `registrarUsuario(usuario)` | Registra usuario nuevo en `usuarios` con contraseña hasheada BCrypt. |

### B. APIs Públicas Externas

| # | Método HTTP | URL Base | Ruta / Endpoint | Interfaz Retrofit | Descripción |
| :---: | :---: | :--- | :--- | :--- | :--- |
| 8 | `GET` | `https://api.open-meteo.com/` | `/v1/forecast?latitude=...&longitude=...&current_weather=true` | `ClimaApiService` | Clima actual y estado de patrullaje en San Joaquín. |
| 9 | `GET` | `https://nominatim.openstreetmap.org/` | `/reverse?format=json&lat=...&lon=...&zoom=18&addressdetails=1` | `GeocodingApiService` | Convierte coordenadas GPS en dirección legible. |

---

## 5. Pasos para Ejecutar (MySQL + Backend Spring Boot + App Android)

### Paso 1: Levantar la Base de Datos MySQL (`security_muni_db`)
Puedes elegir cualquiera de las dos modalidades incluidas en `backend/`:

- **Opción A — Con Docker Compose:**
  ```powershell
  cd backend
  docker compose up -d
  ```
- **Opción B — Con XAMPP / Laragon / MySQL Workbench:**
  1. Inicia el servicio **MySQL 8** (puerto `3306` por defecto, usuario `root`, sin clave o configurando `MYSQL_USER` / `MYSQL_PASSWORD`).
  2. *(Opcional)* Ejecuta el script `backend/database/security_muni.sql` en phpMyAdmin / MySQL Workbench (la URL JDBC también incluye `createDatabaseIfNotExist=true` y `ddl-auto=update`).
  3. *(Nota si el puerto `3306` está ocupado por otro motor en tu PC, ej. PostgreSQL)*: levanta MySQL en el puerto `3307` y define `$env:MYSQL_PORT="3307"` antes de iniciar Spring Boot.

### Paso 2: Levantar el Microservicio Spring Boot (`puerto 8080`)
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
*(Al iniciar por primera vez, `DataInitializer` crea automáticamente la cuenta demo `admin` / `123` con BCrypt y 3 casos iniciales en MySQL).*

### Paso 3: Ejecutar Pruebas Unitarias y App Android (desde la raíz del repositorio)
1. **Correr toda la suite de pruebas unitarias (`JUnit 4 + MockK`):**
   ```powershell
   .\gradlew.bat test
   ```
2. **Compilar e instalar en el emulador o dispositivo conectado:**
   ```powershell
   .\gradlew.bat installDebug
   ```
3. **Generar el APK privado firmado en modo `release`:**
   ```powershell
   .\gradlew.bat assembleRelease
   ```

---

## 6. APK Firmado y Configuración de Keystore (`.jks`)

- **Modo de distribución:** Uso privado/institucional interno (no publicado en Google Play Store).
- **Ofuscación desactivada** (según pauta Duoc UC): `isMinifyEnabled = false` y `isShrinkResources = false`.
- **Archivo Keystore:** `security_muni_release.jks` (alias: `security_muni_key`, clave: `SecurityMuni2025`).
- **Certificado:** `CN=Security Muni, OU=DSY1105 Desarrollo Movil, O=Duoc UC, L=San Joaquin, ST=Santiago, C=CL`.
- **APK Release generado:** `app/build/outputs/apk/release/app-release.apk` y copia directa en raíz `app-release.apk`.

### Evidencia de Verificación del APK Firmado y Archivo `.jks`

![Evidencia APK Firmado y Keystore](docs/captura_apk_firmado.png)
