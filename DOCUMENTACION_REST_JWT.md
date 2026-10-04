# Arquitectura de Conexión API REST y Autenticación JWT en Tekins Rutas Admon

Este documento detalla la arquitectura de comunicación, sincronización y seguridad implementada en la aplicación multiplataforma (**Compose Multiplatform: Desktop y Android**) para la conexión con el backend de base de datos a través de la API REST de **PostgREST** y autenticación basada en **JWT (JSON Web Tokens)** con algoritmo **HS256**.

---

## 1. Visión General de la Arquitectura

La aplicación ya no se conecta directamente mediante drivers JDBC expuestos en la red cliente. En su lugar:
- Todas las operaciones de datos hacia la nube se realizan consumiendo la **API REST** provista por PostgREST desplegada en Render vía **HTTPS**.
- La seguridad a nivel de filas (**RLS - Row Level Security**) en PostgreSQL se delega mediante tokens **JWT** firmados con HMAC-SHA256.
- La base de datos local utiliza **Room KMP (SQLite)** como caché y almacenamiento offline prioritario.

```
       ┌───────────────────────┐         ┌───────────────────────┐
       │   Desktop (JVM App)   │         │    Android Device     │
       └──────────┬────────────┘         └──────────┬────────────┘
                  │                                 │
         OkHttp + JWT (HS256)              OkHttp + JWT (HS256)
                  │                                 │
                  └────────────────┬────────────────┘
                                   │ HTTPS
                                   ▼
                    ┌─────────────────────────────┐
                    │     PostgREST API REST      │
                    │  (Render / HTTPS Endpoint)  │
                    └──────────────┬──────────────┘
                                   │ RLS & Roles
                                   ▼
                    ┌─────────────────────────────┐
                    │      PostgreSQL Cloud       │
                    │    (Tablas & Políticas)     │
                    └─────────────────────────────┘
```

---

## 2. Componentes y Capas Multiplataforma

### 2.1 Capa Común (`commonMain`)

* **`SecureCredentialsManager`**:
  * **Ruta**: `composeApp/src/commonMain/kotlin/com/gaspar/rutas/admon/sync/SecureCredentialsManager.kt`
  * Contiene la URL base de PostgREST (`https://postgrest-latest-09dh.onrender.com`) y la clave secreta `JWT_SECRET` ofuscada mediante operaciones XOR a nivel de bytes para evitar exposición en texto plano.
* **`JwtManager` (Expect)**:
  * **Ruta**: `composeApp/src/commonMain/kotlin/com/gaspar/rutas/admon/sync/JwtManager.kt`
  * Declara la firma para la generación de tokens JWT multiplataforma.
* **`SessionManager` (Expect)**:
  * **Ruta**: `composeApp/src/commonMain/kotlin/com/gaspar/rutas/admon/sync/SessionManager.kt`
  * Declara los métodos de almacenamiento y recuperación de datos de sesión (`loggedInGroupId`, `adminEmail`, `adminRole`, `adminPhone`).
* **`SyncManager` (Expect)**:
  * **Ruta**: `composeApp/src/commonMain/kotlin/com/gaspar/rutas/admon/sync/SyncManager.kt`
  * Declara los métodos de sincronización bidireccional (`syncAll`, `syncSenderistas`, `uploadRuta`, etc.).

---

### 2.2 Implementación en Android (`androidMain`)

* **`JwtManager` (Actual)**:
  * **Ruta**: `composeApp/src/androidMain/kotlin/com/gaspar/rutas/admon/sync/JwtManager.kt`
  * Genera tokens JWT (HS256) utilizando las APIs nativas de Java Cryptography (`javax.crypto.Mac`) y `java.util.Base64` (soportado nativamente en `minSdk = 26`).
  * Construye el Header estándar: `{"alg": "HS256", "typ": "JWT"}`.
  * Inyecta en el Payload los siguientes claims requeridos por PostgreSQL:
    * `role`: `"senderista"` (rol de conexión en la base de datos).
    * `rol`: `"A"` (Administrador de Agrupación) u `"O"` (Dueño / Superadmin).
    * `email`: Correo en minúsculas del administrador.
    * `telefono`: Teléfono de contacto.
    * `id_agrupacion`: Identificador de la agrupación (nulo para Superadmin/Dueño `"O"` para acceso global).
    * `iat` y `exp`: Tiempos de emisión y expiración (por defecto 365 días).

* **`SessionManager` (Actual)**:
  * **Ruta**: `composeApp/src/androidMain/kotlin/com/gaspar/rutas/admon/sync/SessionManager.kt`
  * Gestiona la persistencia de la sesión mediante **Android `SharedPreferences`** (`"rutas_admon_prefs"`).
  * Almacena de forma segura los valores de sesión para que el token JWT pueda generarse en cualquier momento durante la sincronización en segundo plano sin pedir reingreso de credenciales.

* **`SyncManager` (Actual)**:
  * **Ruta**: `composeApp/src/androidMain/kotlin/com/gaspar/rutas/admon/sync/SyncManager.kt`
  * Utiliza **OkHttpClient** con timeouts de 25-35s.
  * En cada petición REST (`GET`, `POST`, `PATCH`, `DELETE`), obtiene el token activo con `getActiveJwtToken()` y añade los encabezados:
    * `Authorization: Bearer <token>`
    * `apikey: <token>`
    * `Prefer: return=representation` (para consultas con retorno inmediato) o `resolution=merge-duplicates` (para upserts).
  * Contempla reintentos automáticos y fallback transparente si el servidor temporalmente reporta error de falta de clave secreta (`isJwtSecretMissingError`).

* **`AndroidManifest.xml`**:
  * **Ruta**: `composeApp/src/androidMain/AndroidManifest.xml`
  * Contiene los permisos obligatorios de conectividad:
    * `android.permission.INTERNET`
    * `android.permission.ACCESS_NETWORK_STATE`
  * Al comunicarse exclusivamente a través del protocolo seguro `https://`, Android no requiere excepciones de texto plano (`cleartextTraffic`).

---

### 2.3 Implementación en Desktop (`desktopMain`)

* **`JwtManager` (Actual)**:
  * **Ruta**: `composeApp/src/desktopMain/kotlin/com/gaspar/rutas/admon/sync/JwtManager.kt`
  * Utiliza la misma especificación criptográfica HS256 y Base64 que Android.
* **`SessionManager` (Actual)**:
  * **Ruta**: `composeApp/src/desktopMain/kotlin/com/gaspar/rutas/admon/sync/SessionManager.kt`
  * Persiste la sesión en el archivo local de propiedades `session.properties` dentro del directorio de trabajo de la aplicación.
* **`SyncManager` (Actual)**:
  * **Ruta**: `composeApp/src/desktopMain/kotlin/com/gaspar/rutas/admon/sync/SyncManager.kt`
  * Mantiene una implementación idéntica a Android con **OkHttpClient** y cabeceras JWT para garantizar compatibilidad total entre sistemas.

---

## 3. Matriz de Endpoints y Operaciones REST

| Entidad / Tabla | Operación | Método HTTP | Parámetros / Headers PostgREST |
|---|---|---|---|
| `agrupaciones` | Obtener todas | `GET /agrupaciones` | `order=fupdate.desc` |
| `agrupaciones` | Obtener por ID | `GET /agrupaciones` | `id_agrupacion=eq.<ID>` |
| `agrupaciones` | Crear / Actualizar | `POST /agrupaciones` | `Prefer: resolution=merge-duplicates` |
| `rutas` | Listar rutas activas | `GET /rutas` | `select=*,agrupacion:agrupaciones(*)` |
| `rutas` | Subir ruta | `POST /rutas` | `Prefer: resolution=merge-duplicates` |
| `senderistas` | Sincronizar senderistas | `GET /senderistas` | Filtrado según rol RLS del JWT |
| `senderistas` | Registrar / Editar | `POST /senderistas` | `Prefer: resolution=merge-duplicates` |
| `invitaciones_rutas` | Convocatorias | `GET /invitaciones_rutas` | `order=fecha_hora_salida.desc` |
| `participantes_invitaciones` | Asistencias / Pagos | `GET /participantes_invitaciones` | Relacionado con invitación |
| `participantes_invitaciones` | Eliminar participante | `DELETE /participantes_invitaciones` | `id_invitacion=eq.<ID>&email_senderista=eq.<email>` |

---

## 4. Validación y Compatibilidad en Android

1. **API Mínima (`minSdk = 26` / Android 8.0+)**:
   * Garantiza la presencia completa de `java.util.Base64` y el paquete `java.time` (`Instant`, `OffsetDateTime`, `LocalDate`).
2. **Bibliotecas de Red**:
   * OkHttp 4.12.0 es totalmente compatible con el runtime de Android y soporta HTTP/2, pooling de conexiones y compresión gzip.
3. **Room Database**:
   * Los datos descargados por la API REST se transforman a entidades locales e insertan en SQLite local para permitir funcionamiento 100% offline.
