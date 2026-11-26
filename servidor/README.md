# API de AppIoT (servidor AWS EC2)

Copia de respaldo de la API PHP que usa la app Android. Los archivos se ejecutan en
`/var/www/html/api/` de la instancia **AppIoT-Servidor** (Amazon Linux 2023, Apache, PHP 8.5, MariaDB),
con IP elástica `34.232.172.175`.

> `conexion.php` **no está en esta carpeta** porque contiene la contraseña de la base de datos.
> `conexion.ejemplo.php` muestra su estructura con valores de ejemplo.

## Endpoints

Todos responden JSON. En caso de error devuelven `{"error": "..."}` con el código HTTP correspondiente.

| Archivo | Método | Recibe (JSON) | Devuelve | Acceso a datos |
|---|---|---|---|---|
| `registrar.php` | POST | `nombres, apellidos, rut, email, clave`, `uuid` (opcional) | `exito, mensaje, id, uuid` (201) · **200 con el id existente si el uuid ya existe** (no duplica) · 409 "Ya existe un usuario registrado con ese correo." / "...con ese RUT." | MySQLi |
| `login.php` | POST | `email, clave` | `exito, usuario` · 401 si las credenciales son incorrectas · 403 si la cuenta está bloqueada por recuperación | MySQLi |
| `solicitar_codigo.php` | POST | `email` | `exito, vigencia` · genera un código aleatorio de 5 dígitos, lo envía con PHPMailer y bloquea la cuenta · 404 si el correo no existe | MySQLi |
| `verificar_codigo.php` | POST | `email, codigo` | `exito, token` (permiso de 10 min) · 400 incorrecto · 410 vencido · 429 tras 5 intentos | MySQLi |
| `cambiar_clave.php` | POST | `email, token, clave` | `exito, mensaje` · guarda el nuevo hash y desbloquea la cuenta · 403 si el permiso venció | MySQLi |
| `listar.php` | GET | — | `exito, usuarios[]` con `id, uuid, nombres, apellidos, rut, email` (sin hash ni sal) | MySQLi |
| `actualizar.php` | POST | `id` **o** `uuid`, `nombres, apellidos, rut, email` | `exito, mensaje` · 404 si no existe · 409 si el correo o RUT es de otro usuario | MySQLi |
| `eliminar.php` | POST | `id` **o** `uuid` | `exito, mensaje` · 404 si no existe | MySQLi |

Si llegan `id` y `uuid`, se usa el `id`. El `uuid` debe tener el formato `xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx` (hex en minúsculas).

`conexion_mysqli.php` reutiliza las credenciales de `conexion.php` para que la contraseña esté escrita en un solo lugar.
Todos los endpoints de usuarios usan ahora MySQLi.

## Segunda entrega: modo sin conexión (uuid e idempotencia)

La app guarda los cambios hechos sin internet en SQLite y los envía al volver la conexión. Para que un
reenvío no duplique datos, cada usuario tiene un `uuid` generado en el teléfono:

- `registrar.php` con un `uuid` que ya existe responde 200 con el `id` existente.
- `actualizar.php` es naturalmente repetible (deja los mismos datos).
- `eliminar.php` responde 404 si el usuario ya no existe, y la app lo toma como confirmado.

### Instalación (en este orden)

1. Ejecutar `sql/migracion_uuid.sql` en MariaDB (`sudo mysql appiot < migracion_uuid.sql`). Agrega la
   columna `uuid VARCHAR(36) NULL` con índice `UNIQUE` y asigna un uuid a los usuarios existentes.
   Se puede ejecutar más de una vez sin error.
2. Copiar `api/registrar.php`, `api/actualizar.php`, `api/eliminar.php` y `api/listar.php` a
   `/var/www/html/api/`. **Hacerlo después del paso 1:** `listar.php` y `registrar.php` usan la columna `uuid`.

## Recuperación de contraseña (PHPMailer)

`privado/correo_util.php` se instala en `/var/www/appiot_privado/` (fuera de la carpeta pública), junto con
PHPMailer (`git clone https://github.com/PHPMailer/PHPMailer.git`) y `correo.php`, que guarda el Gmail
emisor y su contraseña de aplicación y **no se versiona**. El código vence a los 60 segundos, se guarda solo
su hash y sirve una vez. Mientras la recuperación está en curso la cuenta queda bloqueada.

## Base de datos

Base `appiot`, tabla `usuarios`: `id`, `uuid` (único, puede ser NULL), `nombres`, `apellidos`, `rut` (único), `email` (único),
`password_hash`, `sal`, `fecha_registro`, y para la recuperación: `bloqueado`, `codigo_hash`,
`codigo_expira`, `codigo_intentos`, `token_hash`, `token_expira`.

Las contraseñas se guardan como hash PBKDF2-HMAC-SHA1 (10.000 iteraciones, 32 bytes) con una sal
aleatoria de 16 bytes, igual que `HashClave.kt` en Android. Ningún endpoint devuelve el hash ni la sal.

## Seguridad

La conexión usa HTTP, como en el material del curso: las contraseñas viajan sin cifrar.
Usar solo datos y contraseñas ficticias en las pruebas. Para un entorno real se debe usar HTTPS.
