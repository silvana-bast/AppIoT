# AVANCE DEL PROYECTO – AppIoT

> **Fuente obligatoria:** `documentacion/Primera Evaluación Aplicaion Moviles IOT.pdf`
> (Aplicaciones Móviles para IoT – Pauta de requerimiento, primera entrega).
> Última actualización: 26-11-2026 (segunda entrega, ver §9).
> Repositorio: https://github.com/silvana-bast/AppIoT (rama `master`).

## Leyenda de estados

| Estado | Significado |
|---|---|
| ✅ Verificado (teléfono) | Probado en el teléfono físico (Samsung SM-S931B, Android 16). |
| ✅ Verificado (emulador) | Implementado, compila y probado en el emulador (API 37). Falta probarlo en el teléfono físico (la pauta exige entregar desde un teléfono físico, no emulador). |
| 🟡 Parcial | Implementado, pero depende de información que aún no tenemos. |
| ⏳ Pendiente | No iniciado. |

---

## 1. Alcance de la evaluación (según el recuadro "IMPORTANTE" de la pauta)

Se evalúa **solo**: navegación entre pantallas, fluidez y funcionamiento de las interfaces, distribución visual, validación de campos y uso de librerías externas.
**No se evalúa base de datos**: las funcionalidades pueden ser simuladas. La entrega debe hacerse **desde un teléfono móvil físico**.

## 2. Rúbrica (puntaje de la pauta, en su orden original)

| # | Sección | Criterio / pantalla | Correcto | Medio | No lo hace | Descripción de la pauta | Estado |
|---|---|---|---|---|---|---|---|
| R1 | Ícono App | Ícono personalizado | 5 | 3 | 1 | Usa un ícono personalizado para el lanzamiento de la app. | ✅ Verificado (emulador) |
| R2 | Splash Lottie | Splash Lottie y acceso al login | 5 | 3 | 1 | Implementa una animación Lottie. | ✅ Verificado (teléfono) |
| R3 | Autenticación y perfil | Login | 5 | 3 | 1 | Valida campos vacíos y formato del email; bloquea el botón durante el envío; usa SweetAlert para informar éxito o error. | ✅ Verificado (teléfono) |
| R4 | Autenticación y perfil | Registro | 10 | 5 | 1 | Valida email único, contraseña robusta (mín. 8, mayúscula, minúscula, número y carácter especial) y confirmación idéntica; usa SweetAlert. | ✅ Verificado (teléfono) |
| R5 | Autenticación y perfil | Recuperar contraseña | 20 | 10 | 1 | Simula la recuperación de contraseña, valida email y campos en blanco, informa los estados con SweetAlert. | ✅ Verificado (emulador) |
| R6 | Autenticación y perfil | Crear nueva contraseña | 10 | 5 | 1 | Pide doble ingreso de la contraseña, comprueba que coincidan y valida su robustez; usa SweetAlert. | ✅ Verificado (emulador) |
| R7 | Validaciones y mensajería | Consistencia de validaciones y mensajes | 20 | 10 | 1 | Muestra todos los errores y éxitos con SweetAlert, con mensajes claros y foco en los campos correspondientes. | ✅ Verificado (emulador) |
| R8 | CRUD Usuarios | Listado de usuarios, Modificar y Eliminar | 10 | 5 | 1 | Crea las Activities simulando los datos y la interacción de modificación y eliminación. | ✅ Verificado (teléfono) |
| R9 | Sensores, API y hardware | Activity Sensores: temperatura y humedad | 10 | 5 | 1 | Muestra datos consumidos desde la API. | ✅ Verificado (teléfono) |
| R10 | Sensores, API y hardware | Cambio de imágenes de linterna y ampolleta | 10 | 5 | 1 | Muestra y distribuye los elementos gráficos según la maqueta, sin errores. | ✅ Verificado (emulador) |
| R11 | Datos de desarrolladores | Listado de desarrolladores | 5 | 3 | 1 | Tabla con nombre, rol y correo electrónico o enlace. | ✅ Verificado (emulador) |
| R12 | Navegabilidad | Navegación fluida y buena UI/UX | 5 | 3 | 1 | Buena fluidez de navegación y transiciones coherentes entre Activities. | ✅ Verificado (emulador) |
| | | **TOTAL** | **115** | **60** | **12** | Escala: 115 pts = nota 7,0; 69 pts = nota 4,0. | |

---

## 3. Requerimientos por pantalla (orden de la pauta) e implementación

### 1.- SPLASH (rúbrica R1, R2)
**Pauta:** splash animado con Lottie que represente la marca, sin degradar rendimiento ni accesibilidad, que redirija automáticamente al Login **exactamente a los 5 segundos**.

**Implementación**
- `ui/splash/SplashActivity.kt` + `res/layout/activity_splash.xml` + `res/raw/splash_appiot.json` (animación Lottie de 5 s con el robot de la marca, ondas IoT y fondo; generada a partir del logo).
- El temporizador usa `repeatOnLifecycle(STARTED)`: cuenta desde que el splash es visible, se conserva al rotar la pantalla, se pausa en segundo plano y llama a `finish()` para que "Atrás" no vuelva al splash.
- **Corrección (09-11-2026):** en el teléfono físico (Samsung SM-S931B, Android 16) el splash se quedaba detenido. La versión anterior (`root.post{}` y luego `onStart()`) revisaba el estado del ciclo de vida antes de que AndroidX lo marcara como STARTED, así que el temporizador nunca se programaba. Se corrigió con `repeatOnLifecycle`.
- Accesibilidad: `contentDescription` en la animación; los textos aparecen con fundido.
- Rendimiento: logo reducido de 1261×1247 px (1 MB) a 480 px en `drawable-nodpi/`; imagen Lottie de 300 px.
- Ícono (R1): adaptive icon con el robot (`mipmap-*/ic_launcher*.webp`, `mipmap-anydpi-v26/`), ya existente y verificado.

**Pruebas:** Logcat, filtro `AppIoT-Splash`:
- Build **release** en emulador: 5002 ms, 5005 ms, 5050 ms ✅
- **Teléfono físico** Samsung SM-S931B (debug): 5000 ms ✅
- Build debug (sin optimizar, emulador sin GPU): 5,1 a 5,8 s. El retraso viene del modo debug y del emulador, no de la lógica.

### 2.- LOGIN (R3, R7)
**Pauta:** campos Usuario/Email y Contraseña; opciones Ingresar, Registrarse y Recuperar contraseña. Validar vacíos, formato de email y contraseña robusta. SweetAlert para campos obligatorios, formato de email y contraseña robusta.

**Implementación:** `ui/auth/LoginActivity.kt`, `activity_login.xml`.
- Orden de validación: obligatorios → formato email → robustez → credenciales (simuladas contra el repositorio local).
- El botón **se bloquea** y aparece un SweetAlert de progreso durante el envío simulado (1,2 s).
- Éxito: SweetAlert y apertura del Menú (el Login se cierra). Error: "Acceso denegado".
- **(10-11-2026)** Al ingresar correctamente, el Login envía el `id` del usuario al Menú (`Constantes.EXTRA_ID_USUARIO`) para mostrar el saludo con su nombre (ver §6). Si la autenticación falla no se abre el Menú, así que no hay saludo.

**Pruebas (emulador):** vacíos ✅ · email inválido ✅ · contraseña débil (lista solo los requisitos faltantes) ✅ · botón bloqueado + progreso ✅ · usuario inexistente ✅ · ingreso correcto ✅.
**Pruebas (teléfono, 10-11-2026):** contraseña incorrecta → "Acceso denegado" sin saludo ✅ · email escrito en mayúsculas → ingreso correcto ✅.

### 3 y 4.- RECUPERAR / CREAR CONTRASEÑA (R5, R6, R7)
**Pauta:** ingresar email, validar vacío (SweetAlert); al presionar Recuperar, ingresar **5 números** que simulan un código enviado por email (**NO enviar email**), validado contra **un número constante**; si es correcto, abrir "Crear contraseña" con doble ingreso, coincidencia y robustez (≥8, 1 mayúscula, 1 minúscula, 1 número y 1 especial); SweetAlert para éxito y errores.

**Implementación:** `ui/auth/RecuperarActivity.kt`, `ui/auth/CrearContrasenaActivity.kt`, `activity_recuperar.xml`, `activity_crear_contrasena.xml`.
- Constante: `Constantes.CODIGO_RECUPERACION = 12345` (`util/Constantes.kt`).
- 5 casillas con avance automático, retroceso con "borrar" y validación automática al completar el 5° dígito.
- Temporizador de 60 s (la maqueta muestra "59 Segundos") que comienza al cerrar el aviso; al expirar, bloquea las casillas y permite "Reenviar código".
- Al crear la contraseña se actualiza el hash del usuario y se vuelve al Login.

**Pruebas (emulador):** vacío ✅ · formato ✅ · correo no registrado ✅ · código incorrecto ✅ · código correcto (12345) ✅ · expiración a los 60 s ✅ · crear: vacíos ✅, débil ✅, no coinciden ✅, éxito ✅ · login con clave antigua rechazado ✅ y con clave nueva aceptado ✅.

### 5.- REGISTRAR USUARIO (R4, R7)
**Pauta:** campos según la imagen (Nombres, Apellidos, E-mail, Clave, Repetir clave). Validar vacíos, formato de email, contraseña robusta y confirmación idéntica. SweetAlert para éxito, obligatorios, formato inválido y contraseña débil o que no coincide.

**Implementación:** `ui/auth/RegistroActivity.kt`, `activity_registro.xml`. Además: **email único** (lo exige la rúbrica R4) y nombres y apellidos solo con letras y espacios (misma regla que la pantalla 10, por consistencia R7).

**Cambios del 10-11-2026 (solicitados por el equipo):**
- **Campo RUT** (obligatorio y único), entre Apellidos y E-mail. Se normaliza a `12.345.678-K` (puntos, guion y K mayúscula, aunque se escriba `12345678k`) y se valida el dígito verificador (módulo 11) con `Validador.esRutValido()`. El teclado solo acepta números, K, puntos, guion y espacios.
- **Normalización antes de validar** (`ValidacionFormulario.normalizarDatosPersonales()`), visible en los campos y repetida en `UsuarioRepository` al guardar:
  - Nombres y apellidos con formato de nombre propio: "  juan  PABLO" → "Juan Pablo"; las partículas quedan en minúscula ("María de los Ángeles").
  - Email en minúsculas y sin espacios.
  - Se eliminan los espacios sobrantes al inicio, al final y entre palabras.
  - Las contraseñas **no** se modifican.
- **Dos flujos de navegación** en la misma Activity (extra `Constantes.EXTRA_DESDE_SESION`): el registro **público** (desde el Login) sigue redirigiendo al Login. Desde Gestión, ver §8.

**Pruebas (emulador):** vacíos ✅ · nombre con números ✅ · contraseña débil ✅ · no coinciden ✅ · email duplicado, sin distinguir mayúsculas ✅ · éxito y redirección al Login ✅.
**Pruebas (teléfono, 10-11-2026):** registro público con "ana MARIA" / " soto " → "Ana Maria Soto" y redirección al Login ✅ · RUT `12345678-9` (dígito incorrecto) rechazado con SweetAlert ✅ · RUT `10000013k` guardado como `10.000.013-K` ✅.

### 6.- MENÚ PRINCIPAL (R12)
**Pauta:** tres opciones visibles (botones, tarjetas o imágenes con ícono y texto): CRUD de Usuarios, Ver datos de sensores, Datos del desarrollador. La maqueta muestra Fecha/Hora.

**Implementación:** `ui/menu/MainActivity.kt`, `activity_main.xml`, íconos `ic_menu_usuarios`, `ic_menu_sensores`, `ic_menu_desarrollador`. Reloj en vivo (`dd-MM-yyyy, HH:mm:ss`) que se actualiza cada segundo solo mientras la pantalla está visible.
- **(10-11-2026) Saludo personalizado** arriba, bajo el logo: "¡Bienvenido/a, Nombre Apellido!". Usa el nombre registrado en la cuenta (no el correo). Como no se registra el género, se usa la forma "Bienvenido/a", aprobada por el equipo.
- **(10-11-2026)** El reloj es ahora una función compartida con Sensores (`util/Ui.kt → iniciarReloj()` y `formatearFechaHora()`), así no se duplica el código.

**Pruebas:** las 3 opciones navegan ✅ · el reloj avanza ✅ · **teléfono:** "¡Bienvenido/a, Silvana Bastida!" y "¡Bienvenido/a, Ana Maria Soto!" ✅.

### 7.- MENÚ GESTIÓN DE USUARIO (R8)
**Pauta:** dos accesos: "Ingresar usuario" (abre el formulario de registro) y "Listar usuarios" (muestra la tabla).

**Implementación:** `ui/usuarios/GestionUsuariosActivity.kt`, `activity_gestion_usuarios.xml`. **Pruebas:** ambos botones ✅.

### 8.- REGISTRO DE USUARIO (R4, R7)
**Pauta:** igual al punto 5; además, tras registrar, **persistir y redirigir a Login (sin iniciar sesión automáticamente)**.

**Implementación:** se reutiliza `RegistroActivity` (sin duplicar Activities). Persistencia simulada en `data/UsuarioRepository.kt`.
- **Cambio del 10-11-2026 (decisión del equipo):** crear un usuario desde una sesión iniciada **ya no lleva al Login**. Antes se abría el Login con la pila limpia (`NEW_TASK | CLEAR_TASK`), lo que cerraba la sesión del administrador. Ahora se muestra "Usuario registrado correctamente." y se vuelve a Gestión de usuarios, con la sesión activa. El registro público (punto 5) sigue llevando al Login.
- ⚠️ La pauta indica "redirigir a Login" para este punto. Ver pendiente **P6** (§7).

**Pruebas:**
- Antes del cambio: registro desde Gestión → Login con pila limpia (verificado con `dumpsys activity`) ✅.
- **Teléfono, 10-11-2026:** registro desde Gestión con "  juan  PABLO" / "de LA fuente" / "  Prueba.ADMIN@Correo.CL " → guardado como "Juan Pablo De la Fuente" / `prueba.admin@correo.cl`; vuelve a Gestión y la pila Menú → Gestión sigue intacta (`dumpsys activity`) ✅.

### 9 y 10.- LISTAR, MODIFICAR Y ELIMINAR (R8, R7)
**Pauta:** tabla con Nombre y Apellidos (Email opcional) y buscador por nombre o apellidos, insensible a mayúsculas y acentos. Al seleccionar un usuario se abre una ventana para modificar Nombres, Apellidos y Email, con Guardar y Eliminar. Validaciones: obligatorios; nombres y apellidos solo letras y espacios; email. Notificaciones (éxito, error, confirmación de eliminación) con SweetAlert.

**Implementación:** `ui/usuarios/ListarUsuariosActivity.kt`, `UsuarioAdapter.kt` (RecyclerView), `ModificarUsuarioActivity.kt`, `item_usuario.xml`, `activity_listar_usuarios.xml`, `activity_modificar_usuario.xml`. Búsqueda con `Validador.normalizar()` (NFD, sin diacríticos, en minúsculas). Eliminar pide confirmación (rojo / gris) antes de borrar.

**Pruebas (emulador):** listado ✅ · búsqueda "CORTES" ✅ · "maria" encuentra "Ana Maria" y "Maria" ✅ · sin coincidencias ✅ · nombre inválido ✅ · email duplicado ✅ · apellido vacío ✅ · guardar y refrescar la lista ✅ · eliminar → cancelar ✅ / confirmar ✅.
Acentos: cubierto por la prueba unitaria `normalizar_ignora_mayusculas_y_acentos` (adb no permite escribir "é" en el emulador). **Probar a mano en el teléfono** buscando "jose" con un usuario "José".

**Cambios del 10-11-2026 en Modificar:**
- Se agregó el campo **RUT** (misma normalización y validación que en el Registro, y también debe ser único).
- **Edición sin cambios:** antes se podía presionar MODIFICAR sin cambiar nada y se guardaba igual. Ahora el formulario, ya normalizado, se compara con los datos guardados. Si no hay diferencias aparece "No se realizaron cambios. No se guardaron datos" y **no se ejecuta ninguna actualización**. Cambiar solo mayúsculas o espacios también cuenta como "sin cambios".
- Los usuarios creados antes de agregar el RUT tienen el campo vacío; al editarlos, la app pide el RUT antes de guardar (es obligatorio). El Login no se ve afectado.

**Pruebas (teléfono, 10-11-2026):** guardar sin cambios → advertencia y sin guardar ✅ · "PEDRO  " y email en mayúsculas → "Sin cambios" ✅ · "pedro" → guardado como "Pedro" con confirmación ✅ · cambio de RUT a `11111111-1` → guardado como `11.111.111-1` ✅ · usuario antiguo (sin RUT) se abre con el campo vacío ✅ · eliminar usuarios de prueba ✅.

### 11.- DATOS DE SENSORES (R9, R10)
**Pauta:** 1) consumir la **API de sensores vista en clases**; 2) imágenes de temperatura que cambian automáticamente (alta / baja); 3) ampolleta encendida/apagada al presionar; 4) linterna encendida/apagada al presionar. Íconos similares a la maqueta.

**Implementación:** `ui/sensores/SensoresActivity.kt`, `data/SensoresApi.kt` (Volley), `activity_sensores.xml`; imágenes vectoriales `ic_humedad`, `ic_temp_alta`, `ic_temp_baja`, `ic_ampolleta_on/off`, `ic_linterna_on/off`.
- Consulta cada 5 s solo con la pantalla visible; muestra un SweetAlert si falla (una sola vez).
- La URL se configura en `local.properties` → `sensores.api.url=...` (no queda en el código).
- Umbral de temperatura alta: `Constantes.UMBRAL_TEMPERATURA_ALTA = 20.0` °C (la pauta no define el valor; **confirmado por el equipo el 08-11-2026 y reconfirmado el 09-11-2026**).

**Pruebas (emulador):** ampolleta y linterna alternan ✅ · prueba de punta a punta con un servicio de eco (`httpbin.org`): 26,4° → termómetro rojo con sol ✅; 12° → termómetro azul con copo ✅; humedad 45% y 80% ✅ · sin URL → aviso SweetAlert, sin cierres ✅.
**API real (09-11-2026):** `https://pnk.cl/muestra_datos.php` → `{"temperatura":"29.55","humedad":"32.02"}` (HTTPS, números como texto). Configurada en `local.properties`; cubierta por la prueba unitaria `api_sensores_formato_real_pnk`.

**Cambios del 10-11-2026: fecha y hora**
- Antes no había reloj en esta pantalla: solo un texto pequeño al pie ("Actualizado: HH:mm:ss", 12 sp) que cambiaba con cada respuesta de la API y se congelaba si la consulta fallaba.
- Ahora hay un **panel destacado arriba**, bajo el título (fondo azul principal `bg_destacado`, texto blanco), con dos líneas:
  - **Fecha/Hora** en vivo (16 sp, negrita): avanza cada segundo en su propia corrutina (`iniciarReloj()`), independiente de la API, así que no se detiene aunque la consulta tarde o falle.
  - **Última consulta: dd-MM-yyyy, HH:mm:ss** (15 sp): se actualiza solo cuando llega una lectura correcta.

**Pruebas (teléfono, 10-11-2026):** datos reales de la API cada 5 s (p. ej. 52,7 %, 23°) ✅ · capturas seguidas del reloj: 19:45:13 → :15 → :16 → :17 → :18, mientras la API actualizaba "Última consulta" por separado ✅ · texto de fecha/hora en una línea y centrado ✅.

### 12.- DATOS DEL DESARROLLADOR(ES) (R11)
**Pauta:** vista de solo lectura con tarjetas o lista: foto/avatar, Nombre y Apellidos, Rol (Frontend/Backend/QA/PM), correo institucional, Institución/Carrera/Sección y enlaces a GitHub/LinkedIn/portafolio.

**Implementación:** `ui/desarrollador/DesarrolladorActivity.kt`, `activity_desarrollador.xml`, `item_desarrollador.xml`, avatar `ic_avatar_desarrollador`. Datos en `res/values/desarrolladores.xml` (una tarjeta por integrante; un enlace vacío no se muestra).
**Rediseño (09-11-2026): "Nuestro equipo de desarrollo".**
- Integrante: **Silvana Bastida** (Frontend, Backend y QA, INACAP, silvana.bastida@inacapmail.cl, github.com/silvana-bast). **(26-11-2026)** El proyecto lo desarrolló una sola persona: se quitó la tarjeta del segundo integrante y el título pasó a "Desarrolladora de AppIoT" / "La persona detrás de AppIoT".
- Cada integrante tiene una tarjeta (`bg_tarjeta_equipo`) con avatar de iniciales (azul oscuro con anillo azul secundario desde el 10-11-2026), nombre, rol en una etiqueta, institución, correo y dos botones circulares:
  - **GitHub** abre el perfil en el navegador (`ACTION_VIEW`).
  - **Correo** abre la aplicación de email con el destinatario ya cargado (`ACTION_SENDTO mailto:`).
  - Si no hay una app para abrir el enlace, se muestra un SweetAlert.
- Botón **VOLVER AL MENÚ**. En pantallas anchas (`values-sw600dp/bools.xml`) las tarjetas se ubican lado a lado.
- Se eliminaron LinkedIn y Portafolio (no hay datos) y el avatar ilustrado `ic_avatar_desarrollador`, que quedó sin uso.
- **Pruebas (emulador):** GitHub abre Chrome con la URL del perfil ✅ · Correo abre Gmail ✅ · Volver lleva al Menú ✅.

### Navegabilidad y UI/UX (R12)
- Transición deslizante coherente en todas las Activities (`Animacion.AppIoT` en `themes.xml` + `res/anim/`).
- Edge-to-edge con márgenes del sistema y del teclado (`util/Ui.kt → aplicarInsets()`), `adjustResize` en formularios.
- Estilos reutilizables (`values/styles.xml`): campos, botones, títulos y enlaces de 48 dp mínimo (accesibilidad).
- Tema claro fijo, igual a las maquetas.
- **Paleta "Azul tecnológico" (10-11-2026, vigente)**, que reemplaza la paleta del 09-11-2026:
  - Colores: azul principal `#2563EB`, azul oscuro `#1D4ED8`, azul secundario `#38BDF8`, celeste claro `#93C5FD`, fondo `#EFF6FF`, blanco `#FFFFFF`, texto principal `#1E293B`, texto secundario `#64748B` y bordes `#DBEAFE`.
  - **`values/colors.xml` es el único archivo con códigos HEX.** Layouts, drawables, íconos y el tema solo referencian esos colores. Los nombres antiguos (`marca_azul`, `texto_hint`, etc.) se conservan como alias, así que el código Kotlin no cambió.
  - Tema Material 3 completo en `values/themes.xml`; `values-night/themes.xml` hereda el mismo estilo sin repetir colores.
  - Botones principales azul `#2563EB` (azul oscuro al presionar); secundarios blancos con borde y texto azul; títulos en azul principal; campos blancos con borde celeste claro (más visible que `#DBEAFE`); tarjetas con borde `#DBEAFE`; fondo de pantalla `#EFF6FF`.
  - Temperatura alta en gris oscuro y baja en azul principal, para distinguirlas. Los amarillos de la ampolleta, la linterna y el sol se mantienen como colores de ilustración.
  - No se modificaron el logo, la animación Lottie ni las imágenes.
- *Historial:* **Paleta tecnológica (09-11-2026)**, a juego con el robot: azul marino `#172B4D`, turquesa `#16C5D5`, celeste `#8EDCE8`, azul hielo `#EAF4FA` y blanco. Se agregó el turquesa oscuro `#0E7C88` para botones y textos de color, porque el turquesa claro no alcanza el contraste mínimo con texto blanco. Se reemplazaron todos los naranjos y rojos (bordes del menú, íconos, termómetro, linterna, botón Eliminar y alertas SweetAlert). Solo cambiaron recursos: `values/colors.xml`, los drawables y `raw/splash_appiot.json`. No hubo cambios de código ni de distribución. El ícono de error de los campos ahora es `drawable/ic_error_campo` (círculo turquesa con "!" azul marino), aplicado en `util/Ui.kt → enfocarError()`. La línea roja del globo del mensaje es una imagen fija del sistema: sus atributos de tema son privados y no se pueden cambiar.

---

## 4. Arquitectura y librerías

```
com.aplicacion.appiot
├── data/   Usuario (RUT, uuid), UsuarioRepository (API + SQLite), ApiUsuarios (Volley), HashClave, SensoresApi
│   └── local/  AppIotDbHelper (SQLiteOpenHelper), UsuarioLocalDao, Pendiente + PoliticaSincronizacion
├── sync/   Conectividad (NetworkCallback), Sincronizador (cola de pendientes)   [segunda entrega]
├── util/   Constantes, Validador (puro/testeable: email, nombres, RUT), ValidacionFormulario, Alertas (SweetAlert), Ui (insets, reloj)
└── ui/     splash/ · auth/ (Login, Registro, Recuperar, CrearContrasena) · menu/MainActivity
            usuarios/ (Gestion, Listar, Modificar, UsuarioAdapter) · sensores/ · desarrollador/
```

| Librería (externa) | Versión | Uso |
|---|---|---|
| `com.airbnb.android:lottie` | 6.7.1 | Animación del splash |
| `com.github.f0ris.sweetalert:library` | 1.6.2 | Todas las alertas |
| `com.android.volley:volley` | 1.2.1 | Consumo de la API de sensores |
| `androidx.recyclerview` | 1.4.0 | Tabla de usuarios |
| `org.json:json` (solo pruebas) | 20250517 | Pruebas unitarias del parser |

**Seguridad:** las contraseñas se guardan como hash PBKDF2 con sal aleatoria, calculado fuera del hilo principal; `allowBackup=false`; la URL de la API está en `local.properties` (no versionado); no hay claves en el código. El código de recuperación es una constante **por exigencia de la pauta** (simulación).

---

## 5. Archivos modificados / creados / eliminados

**Modificados:** `gradle/libs.versions.toml`, `app/build.gradle.kts` (dependencias, `viewBinding`, `buildConfig`, URL de la API), `AndroidManifest.xml` (Splash como LAUNCHER, 11 Activities, INTERNET, `allowBackup=false`), `activity_main.xml`, `activity_login.xml`, `values/colors.xml`, `values/strings.xml`, `values/themes.xml`, `values-night/themes.xml`.

**Creados:** todo `data/`, `util/` y `ui/` (12 archivos de Activities y apoyo), 9 layouts nuevos, `values/styles.xml`, `values/desarrolladores.xml`, `res/color/boton_*.xml`, `res/anim/*.xml`, 14 drawables vectoriales y de fondo, `drawable-nodpi/logo_app.png`, `raw/splash_appiot.json`, `test/.../ValidadorTest.kt`.

**Movidos / renombrados:** `MainActivity.kt` → `ui/menu/`, `LoginActivity.kt` → `ui/auth/` (reescritos); `bg_login_field` → `bg_campo`, `bg_login_card` → `bg_tarjeta` (antes era un selector vacío), `bg_login_panel` → `bg_panel`.

**Eliminados (con justificación):**
- `drawable/log.png`: pesaba 1 MB y podía provocar "Canvas: trying to draw too large bitmap"; lo reemplaza `drawable-nodpi/logo_app.png`.
- `bg_login_button.xml`: lo reemplazan los estilos de MaterialButton (con estado deshabilitado).
- `drawable/ic_launcher_background.xml` y `drawable/ic_launcher_foreground.xml`: restos de la plantilla, sin uso (el ícono usa los `mipmap`).

**Errores iniciales corregidos:** `>` sobrante en `bg_login_button.xml` (impedía compilar) · `R.id.main` inexistente en el layout del Login (cierre de la app) · el Login nunca se mostraba (MainActivity era la LAUNCHER) · fondo de tarjeta vacío.

### Cambios del 10-11-2026 (commit `070fbd0`)

**Repositorio:** proyecto subido a GitHub (commit inicial `a2ade67`). Se agregó un `.gitignore` para Android Studio que excluye `build/`, `.gradle/`, `.kotlin/`, `.idea/`, `local.properties`, APK, claves y el PDF de la pauta. Se agregó `local.properties.example` con la línea `sensores.api.url`, porque quien clone el repositorio debe copiarla a su `local.properties`.

**Modificados:**
- Paleta: `values/colors.xml`, `values/themes.xml`, `values-night/themes.xml`, `values/styles.xml`, `values/ic_launcher_background.xml`, `res/color/boton_*.xml` (4), 7 fondos `bg_*.xml` y 10 íconos `ic_*.xml`.
- Funcionalidad: `data/Usuario.kt`, `data/UsuarioRepository.kt`, `util/Validador.kt`, `util/ValidacionFormulario.kt`, `util/Ui.kt`, `util/Constantes.kt`, `ui/auth/LoginActivity.kt`, `ui/auth/RegistroActivity.kt`, `ui/menu/MainActivity.kt`, `ui/sensores/SensoresActivity.kt`, `ui/usuarios/GestionUsuariosActivity.kt` y `ui/usuarios/ModificarUsuarioActivity.kt`.
- Diseño y textos: `activity_main.xml`, `activity_sensores.xml`, `activity_registro.xml`, `activity_modificar_usuario.xml`, `activity_desarrollador.xml`, `item_usuario.xml` y `strings.xml`.
- Solo comentarios: `util/Alertas.kt`.
- Pruebas: `test/.../ValidadorTest.kt`.

**Creados:** `drawable/bg_destacado.xml` (panel de fecha/hora de Sensores).

**Problemas corregidos:** registro desde una sesión cerraba la sesión del administrador · nombres sin formato y doble espacio rechazado por la validación · edición sin cambios guardaba igual · Sensores sin reloj (la hora se congelaba con la API) · el Menú no sabía qué usuario había ingresado · colores HEX repetidos en 11 drawables (9 íconos y 2 efectos al tocar).

---

## 6. Pruebas realizadas

| Tipo | Resultado |
|---|---|
| `gradlew assembleDebug` / `assembleRelease` (R8) | ✅ BUILD SUCCESSFUL |
| `gradlew testDebugUnitTest` (13 pruebas: email, robustez, solo letras, acentos, hash, parser API, formato real pnk.cl y, desde el 10-11-2026, nombre propio, email normalizado, espacios, formato y validación del RUT) | ✅ 13/13 |
| `gradlew lintDebug` | ✅ 0 errores (quedan advertencias menores, ver §7). *Última ejecución: 09-11-2026* |
| Prueba manual en emulador Pixel API 37 (build debug y release firmado con la clave debug) | ✅ todos los flujos de §3 |
| Teléfono físico (Samsung SM-S931B, Android 16), 10-11-2026 | ✅ paleta nueva, registro público y desde sesión, RUT, edición con y sin cambios, saludo, Login fallido, Sensores con API real y reloj continuo |

---

## 7. Pendientes y errores conocidos

| # | Pendiente | Responsable |
|---|---|---|
| P1 | ✅ Resuelto 09-11-2026: `sensores.api.url=https://pnk.cl/muestra_datos.php` (HTTPS, no requiere tráfico en claro). Verificado en emulador el 09-11-2026 (23.1°, 34.8%, sin errores en Logcat). | — |
| P2 | ✅ Resuelto el 09-11-2026. La carrera y la sección no se muestran: el equipo eligió mostrar solo "INACAP". | — |
| P4 | Presentar la app desde el **teléfono físico** (la pauta no acepta emuladores; no exige grabar). Lista de lo que conviene mostrar en §8. | Equipo |
| P5 | Los usuarios creados antes del 10-11-2026 no tienen RUT. Ingresarlo desde Modificar antes de la presentación. | Equipo |
| P6 | ⚠️ **Revisar con la pauta:** el punto 8 dice "tras registrar, persistir y redirigir a Login". Por decisión del equipo (10-11-2026), el registro desde Gestión vuelve a Gestión manteniendo la sesión. Confirmar con el docente o volver al comportamiento anterior antes de la entrega. | Equipo |
| P7 | Probar en el teléfono la búsqueda con acentos ("jose" → "José"). | Equipo |
| — | Advertencias de Lint sin impacto: `contentDescription` del logo (está definido en el estilo, Lint no lo detecta), versión nueva de AGP disponible (9.5.1). | — |

## 8. Qué mostrar en la presentación (desde el teléfono físico)

> La pauta pide que la entrega se haga desde un teléfono físico; **no pide grabar videos**. Esta es solo una lista de apoyo.

1. Ícono de AppIoT en el launcher del teléfono.
2. Splash Lottie → Login a los 5 s (cronómetro en pantalla o Logcat `AppIoT-Splash`).
3. Login: vacíos, email inválido, contraseña débil, botón bloqueado con progreso, credenciales incorrectas, ingreso correcto.
4. Registro desde Login: cada SweetAlert (obligatorios, formato, RUT inválido, débil, no coincide, email duplicado, éxito) → Login. Mostrar la normalización (nombre en minúsculas → nombre propio, RUT sin puntos → `12.345.678-K`).
5. Recuperar: vacío, formato, código incorrecto, código 12345, expiración del temporizador → Crear contraseña (débil, no coinciden, éxito) → ingreso con la nueva clave.
6. Menú con saludo "¡Bienvenido/a, Nombre!", fecha/hora en vivo y las 3 opciones.
7. Gestión → Ingresar usuario → registro → confirmación y regreso a Gestión con la sesión activa (según P6).
8. Listar → búsqueda por nombre/apellido con mayúsculas y acentos → Modificar: guardar sin cambios (advertencia), validaciones y éxito → Eliminar (confirmación + éxito).
9. Sensores con datos reales de la API, panel de fecha/hora con el segundero avanzando y "Última consulta", cambio de imagen de temperatura, ampolleta y linterna alternando.
10. Datos del desarrollador.

---

## 9. Segunda entrega: base de datos local (SQLite), modo sin conexión y sincronización

> La pauta oficial de la segunda evaluación **no está en el repositorio**. Los 13 criterios de abajo
> se armaron a partir de los requerimientos del encargo (servidor, app y verificación). Contrastarlos
> con la pauta antes de presentar.

### 9.1 Rúbrica (13 criterios) y estado

| # | Criterio | Implementación | Estado |
|---|---|---|---|
| S1 | `registrar.php` con MySQLi | Reescrito con `conexion_mysqli.php` y sentencias preparadas, mismo estilo que `actualizar.php` (valida obligatorios, solo letras, largos, email y clave). | ✅ Desplegado y probado en EC2 (26-11-2026) |
| S2 | 409 con mensaje distinto por duplicado | "Ya existe un usuario registrado con ese correo." / "Ya existe un usuario registrado con ese RUT." (el RUT se compara sin puntos). | ✅ Desplegado y probado en EC2 (26-11-2026) |
| S3 | Columna `uuid` | `servidor/sql/migracion_uuid.sql`: `VARCHAR(36) NULL` + índice `UNIQUE`; asigna `UUID()` a los usuarios existentes. | ✅ Ejecutado en MariaDB (26-11-2026) |
| S4 | Idempotencia en el servidor | `registrar.php` acepta `uuid` opcional: si ya existe responde **200 con el id existente** (no duplica). `actualizar.php` y `eliminar.php` aceptan `id` o `uuid`. `listar.php` devuelve `uuid`. | ✅ Desplegado y probado en EC2 (26-11-2026) |
| S5 | Registro usa el 409 del servidor | Se quitaron `existeRut`/`existeEmail` (lista local). El mensaje del servidor se muestra con SweetAlert y el foco va al campo duplicado. | ✅ Compila · ⏳ probar en teléfono |
| S6 | SQLite con `SQLiteOpenHelper` | `data/local/AppIotDbHelper.kt`: tabla `usuarios` (uuid, id_remoto, nombres, apellidos, rut, email, pendiente) y `pendientes` (id autoincrement, uuid_operacion, tipo INSERT/UPDATE/DELETE, uuid_usuario, datos JSON, fecha, ultimo_error). Se eliminó todo el código de SharedPreferences de `UsuarioRepository`. | ✅ Compila · ⏳ probar en teléfono |
| S7 | Con internet: API + copia local | `UsuarioRepository.listar()` consulta `listar.php`, reemplaza la copia SQLite y vuelve a aplicar encima los pendientes. | ✅ Compila · ⏳ probar en teléfono |
| S8 | Sin internet: SQLite + pendientes | Listar lee SQLite. Registrar (desde Gestión), modificar y eliminar se guardan en SQLite + `pendientes` en una transacción, con uuid generado en el teléfono. La clave de un registro offline vive solo en el pendiente y se borra al sincronizar. | ✅ Compila · ⏳ probar en teléfono |
| S9 | Detección de conectividad | `sync/Conectividad.kt` con `ConnectivityManager.registerDefaultNetworkCallback` (Wi-Fi, datos móviles y cable), iniciado en la clase `AppIoT` (Application). Permiso `ACCESS_NETWORK_STATE`. | ✅ Compila · ⏳ probar en teléfono |
| S10 | Sincronización automática | `sync/Sincronizador.kt`: al recuperar internet envía los pendientes en orden de llegada. Borra un pendiente **solo** con `exito: true` o 404 en un DELETE (`PoliticaSincronizacion`). Sin respuesta o 5xx: se detiene y reintenta en la próxima conexión. Rechazo 4xx (p. ej. 409): se conserva, se informa y el usuario puede descartarlo. Una sola sincronización a la vez (se reutiliza la que está en curso). | ✅ Compila + 6 pruebas unitarias · ⏳ probar en teléfono |
| S11 | Indicador visible | Banner en Menú, Gestión y Listar: "Sin conexión – trabajando en modo local", "N cambios pendientes de sincronizar", "Sincronizando N cambios…". SweetAlert "Sincronización completada" (Toast si se está en otra pantalla). La lista se recarga sola y marca las filas "Pendiente de sincronizar". | ✅ Compila · ⏳ probar en teléfono |
| S12 | Login sin internet | SweetAlert "Sin conexión" que explica que el inicio de sesión necesita internet y que el modo local funciona después de iniciar sesión. | ✅ Compila · ⏳ probar en teléfono |
| S13 | Validaciones, SweetAlert y verificación | Mismas validaciones y alertas que la primera entrega. `gradlew assembleDebug` y `gradlew testDebugUnitTest` OK. | ✅ |

### 9.2 Decisiones de diseño

- **Identidad de los usuarios:** el `uuid` es la clave de la copia local y viaja al servidor. Los usuarios antiguos sin uuid (si no se ejecuta el `UPDATE` de la migración) usan `srv-<id>` solo dentro del teléfono, y la API los identifica por `id`.
- **Orden:** si hay pendientes y vuelve internet, antes de una operación directa se sincroniza la cola. Si la cola queda interrumpida, la nueva operación también se encola, para no adelantarse a cambios anteriores.
- **Fallo de red durante una operación "en línea":** si la petición no obtiene respuesta, el cambio se guarda como pendiente. Gracias al uuid, reenviarlo no duplica nada.
- **Registro público (desde el Login) sin internet:** se informa con SweetAlert que se necesita conexión. El registro offline está disponible desde Gestión de usuarios (después de iniciar sesión), igual que el resto del modo local.
- **Cambios rechazados:** no se borran automáticamente (regla "borrar solo si el servidor confirma"). El SweetAlert muestra el motivo y ofrece "Descartar" o "Cancelar" (se conserva y se reintenta).
- **Seguridad:** la clave de un registro offline queda en SQLite (almacenamiento privado de la app, `allowBackup=false`) solo hasta que el servidor confirma el registro.

### 9.3 Archivos

**Servidor:** `api/registrar.php` (reescrito), `api/actualizar.php`, `api/eliminar.php`, `api/listar.php`, `sql/migracion_uuid.sql` (nuevo), `README.md`.

**App – nuevos:** `AppIoT.kt` (Application), `data/ApiUsuarios.kt` (Volley, cola única), `data/local/AppIotDbHelper.kt`, `data/local/UsuarioLocalDao.kt`, `data/local/Pendiente.kt` (tipos y `PoliticaSincronizacion`), `sync/Conectividad.kt`, `sync/Sincronizador.kt`, `util/EstadoConexion.kt` (banner y avisos), `layout/view_banner_conexion.xml`, `drawable/bg_banner_conexion.xml`, `test/.../SincronizacionTest.kt`.

**App – modificados:** `AndroidManifest.xml`, `data/Usuario.kt` (uuid y pendiente; sin hash/sal), `data/UsuarioRepository.kt` (reescrito, sin SharedPreferences), `ui/auth/LoginActivity.kt`, `ui/auth/RegistroActivity.kt`, `ui/menu/MainActivity.kt`, `ui/usuarios/GestionUsuariosActivity.kt`, `ui/usuarios/ListarUsuariosActivity.kt`, `ui/usuarios/ModificarUsuarioActivity.kt`, `ui/usuarios/UsuarioAdapter.kt`, `util/Constantes.kt`, `activity_main.xml`, `activity_gestion_usuarios.xml`, `activity_listar_usuarios.xml`, `values/strings.xml`.

**Sin cambios:** Splash, Recuperar/Crear contraseña (PHPMailer), Sensores, Linterna y Desarrollador.

### 9.4 Pruebas

| Tipo | Resultado |
|---|---|
| `gradlew assembleDebug` | ✅ BUILD SUCCESSFUL (26-11-2026) |
| `gradlew testDebugUnitTest` | ✅ 13 pruebas anteriores + 6 nuevas (`SincronizacionTest`: confirmar, 404 en DELETE, 404 en UPDATE, reintento sin respuesta/5xx, 409 rechazado, uuid local) |
| PHP | ✅ Probado en EC2 (26-11-2026) con un usuario ficticio, eliminado al final: registro 201 · mismo uuid reenviado → 200 con el mismo id (no duplica) · 409 correo · 409 RUT (escrito sin puntos) · actualizar por uuid 200 · eliminar por uuid 200 y luego 404 |
| Teléfono físico | ✅ 26-11-2026: Login sin internet → SweetAlert "Sin conexión"; banner de modo local; 2 eliminaciones + 1 registro sin conexión sincronizados en orden al reconectar (cola vacía, sin duplicados). Segunda prueba (12:27–12:32): 2 registros y 1 modificación sin conexión llegaron al servidor una vez cada uno, con el uuid generado en el teléfono |

### 9.5 Guion de demostración del modo sin conexión (teléfono físico)

1. **Login sin internet:** con el **modo avión** activo, abrir la app. En el Login escribir credenciales válidas → SweetAlert "Sin conexión" (el inicio de sesión necesita internet; el modo local funciona después).
2. Desactivar el modo avión e iniciar sesión. Menú → CRUD → Listar: la lista viene del servidor y no hay banner.
3. Activar el modo avión (apagar también el Wi-Fi si queda encendido). Aparece el banner "Sin conexión – trabajando en modo local" y la lista sigue visible (desde SQLite).
4. Volver a Gestión → Ingresar usuario → registrar uno nuevo → SweetAlert "Guardado en modo local". El banner muestra "1 cambio pendiente de sincronizar".
5. Listar: el usuario nuevo aparece con "Pendiente de sincronizar". Modificar otro usuario y eliminar un tercero → "3 cambios pendientes de sincronizar".
6. Desactivar el modo avión estando en Listar. El banner pasa a "Sincronizando…", aparece "Sincronización completada" y la lista se recarga sola sin las marcas de pendiente.
7. Comprobar en el servidor (`SELECT id, uuid, nombres, email FROM usuarios;`) que el usuario offline existe **una sola vez**, con el mismo uuid, y que la modificación y la eliminación se aplicaron.
8. (Opcional) Conflicto: sin conexión, registrar un usuario con un correo que ya existe en el servidor; al reconectar aparece "Cambios rechazados por el servidor" con el motivo y la opción Descartar.
