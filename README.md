# AppIoT

Aplicación Android para la asignatura **Aplicaciones Móviles para IoT** (INACAP). Permite gestionar
usuarios contra una API PHP + MariaDB en AWS EC2, ver datos de sensores de temperatura y humedad,
controlar la linterna del teléfono y **seguir trabajando sin conexión**: los cambios se guardan en
SQLite y se sincronizan solos al volver internet.

## Funcionalidades

| Pantalla | Qué hace |
|---|---|
| **Splash** | Animación Lottie de 5 segundos que lleva al Login. |
| **Login** | Valida campos vacíos, formato del email y contraseña robusta, y autentica contra el servidor. Sin internet avisa que el inicio de sesión necesita conexión. |
| **Registro** | Nombres, apellidos, RUT (con dígito verificador), email y contraseña robusta con confirmación. El servidor rechaza correos y RUT duplicados con un mensaje distinto para cada caso. |
| **Recuperar contraseña** | El servidor envía un código de 5 dígitos por correo (PHPMailer), válido por 60 segundos. Luego se crea una contraseña nueva. |
| **Menú** | Saludo con el nombre del usuario, fecha y hora en vivo y acceso a las tres secciones. |
| **Gestión de usuarios** | Ingresar, listar con buscador (sin distinguir mayúsculas ni acentos), modificar y eliminar. |
| **Sensores** | Temperatura y humedad desde una API cada 5 segundos, imagen según la temperatura, ampolleta y linterna real (flash). |
| **Desarrolladores** | Tarjetas del equipo con enlaces a GitHub y correo. |

Todas las validaciones y mensajes usan **SweetAlert**.

## Modo sin conexión

- La app detecta si hay internet (Wi-Fi o datos móviles) con `ConnectivityManager.NetworkCallback`.
- **Con internet**, la lista de usuarios viene de la API y se guarda una copia en SQLite.
- **Sin internet**, la lista se lee desde SQLite. Registrar, modificar y eliminar se guardan en SQLite
  y en una tabla de **pendientes**.
- Al volver la conexión, los pendientes se envían **en orden de llegada**. Cada uno se borra solo
  cuando el servidor lo confirma; si falla, se reintenta en la próxima conexión.
- Cada usuario tiene un **uuid generado en el teléfono**, así un registro reenviado no se duplica en
  el servidor.
- Un banner en Menú, Gestión y Listar muestra "Sin conexión – trabajando en modo local" y los cambios
  pendientes. Al terminar, aparece "Sincronización completada" y la lista se recarga sola.

## Tecnologías

- **App:** Kotlin, View Binding, Coroutines, SQLite (`SQLiteOpenHelper`), minSdk 24, targetSdk 37.
- **Librerías:** Lottie, SweetAlert (`f0ris.sweetalert`), Volley, RecyclerView, Material Components.
- **Servidor:** Amazon Linux 2023, Apache, PHP 8 (MySQLi), MariaDB y PHPMailer.

## Estructura

```
app/src/main/java/com/aplicacion/appiot/
├── AppIoT.kt      Clase Application: conectividad y sincronización automática
├── data/          Usuario, UsuarioRepository, ApiUsuarios (Volley), SensoresApi, HashClave
│   └── local/     AppIotDbHelper (SQLite), UsuarioLocalDao, pendientes y reglas de sincronización
├── sync/          Conectividad (NetworkCallback), Sincronizador
├── util/          Validaciones, SweetAlert, banner de conexión, linterna, utilidades de UI
└── ui/            splash, auth, menu, usuarios, sensores, desarrollador
servidor/
├── api/           Endpoints PHP (login, registrar, listar, actualizar, eliminar, recuperación)
├── privado/       Envío de correos con PHPMailer (va fuera de la carpeta pública)
└── sql/           Migraciones de la base de datos
documentacion/     Avance del proyecto y rúbricas
```

## Cómo ejecutar la app

1. Clonar el repositorio y abrirlo en Android Studio.
2. Copiar `local.properties.example` como `local.properties`. Contiene la URL de la API de sensores.
3. Conectar un teléfono con la depuración USB activada y presionar **Run**. También se puede compilar
   desde la terminal:
   ```
   ./gradlew assembleDebug
   ```
4. Pruebas unitarias:
   ```
   ./gradlew testDebugUnitTest
   ```

## Servidor

La API está en `servidor/`. Los pasos de instalación, los endpoints y la base de datos están
descritos en [`servidor/README.md`](servidor/README.md). Los archivos con contraseñas
(`conexion.php` y `correo.php`) no se suben al repositorio: `conexion.ejemplo.php` muestra su estructura.

> La app se conecta por HTTP, como en el material del curso. Usar solo datos ficticios en las pruebas.

## Documentación

[`documentacion/AVANCE_PROYECTO.md`](documentacion/AVANCE_PROYECTO.md) tiene el detalle de cada
pantalla, las rúbricas de la primera y la segunda entrega, las pruebas realizadas y los pendientes.

## Equipo

| Integrante | Rol | GitHub |
|---|---|---|
| Silvana Bastida | Frontend | [silvana-bast](https://github.com/silvana-bast) |
| Benjamín Caba | Backend | [bcabam](https://github.com/bcabam) |

INACAP – Aplicaciones Móviles para IoT.
