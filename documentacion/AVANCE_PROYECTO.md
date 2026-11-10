# AVANCE DEL PROYECTO – AppIoT

> **Fuente obligatoria:** `documentacion/Primera Evaluación Aplicaion Moviles IOT.pdf`
> (Aplicaciones Móviles para IoT – Pauta de requerimiento, primera entrega).
> Última actualización: 09-11-2026.

## Leyenda de estados

| Estado | Significado |
|---|---|
| ✅ Verificado (emulador) | Implementado, compila y probado en el emulador (API 37). **Falta grabar la evidencia en el teléfono físico** (la pauta no acepta emuladores). |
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
| R2 | Splash Lottie | Splash Lottie y acceso al login | 5 | 3 | 1 | Implementa una animación Lottie. | ✅ Verificado (emulador) |
| R3 | Autenticación y perfil | Login | 5 | 3 | 1 | Valida campos vacíos y formato del email; bloquea el botón durante el envío; usa SweetAlert para informar éxito o error. | ✅ Verificado (emulador) |
| R4 | Autenticación y perfil | Registro | 10 | 5 | 1 | Valida email único, contraseña robusta (mín. 8, mayúscula, minúscula, número y carácter especial) y confirmación idéntica; usa SweetAlert. | ✅ Verificado (emulador) |
| R5 | Autenticación y perfil | Recuperar contraseña | 20 | 10 | 1 | Simula la recuperación de contraseña, valida email y campos en blanco, informa los estados con SweetAlert. | ✅ Verificado (emulador) |
| R6 | Autenticación y perfil | Crear nueva contraseña | 10 | 5 | 1 | Pide doble ingreso de la contraseña, comprueba que coincidan y valida su robustez; usa SweetAlert. | ✅ Verificado (emulador) |
| R7 | Validaciones y mensajería | Consistencia de validaciones y mensajes | 20 | 10 | 1 | Muestra todos los errores y éxitos con SweetAlert, con mensajes claros y foco en los campos correspondientes. | ✅ Verificado (emulador) |
| R8 | CRUD Usuarios | Listado de usuarios, Modificar y Eliminar | 10 | 5 | 1 | Crea las Activities simulando los datos y la interacción de modificación y eliminación. | ✅ Verificado (emulador) |
| R9 | Sensores, API y hardware | Activity Sensores: temperatura y humedad | 10 | 5 | 1 | Muestra datos consumidos desde la API. | 🟡 URL configurada; falta probarla en el teléfono |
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

**Pruebas (emulador):** vacíos ✅ · email inválido ✅ · contraseña débil (lista solo los requisitos faltantes) ✅ · botón bloqueado + progreso ✅ · usuario inexistente ✅ · ingreso correcto ✅.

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

**Pruebas (emulador):** vacíos ✅ · nombre con números ✅ · contraseña débil ✅ · no coinciden ✅ · email duplicado, sin distinguir mayúsculas ✅ · éxito y redirección al Login ✅.

### 6.- MENÚ PRINCIPAL (R12)
**Pauta:** tres opciones visibles (botones, tarjetas o imágenes con ícono y texto): CRUD de Usuarios, Ver datos de sensores, Datos del desarrollador. La maqueta muestra Fecha/Hora.

**Implementación:** `ui/menu/MainActivity.kt`, `activity_main.xml`, íconos `ic_menu_usuarios`, `ic_menu_sensores`, `ic_menu_desarrollador`. Reloj en vivo (`dd-MM-yyyy, HH:mm:ss`) que se actualiza cada segundo solo mientras la pantalla está visible.

**Pruebas:** las 3 opciones navegan ✅ · el reloj avanza ✅.

### 7.- MENÚ GESTIÓN DE USUARIO (R8)
**Pauta:** dos accesos: "Ingresar usuario" (abre el formulario de registro) y "Listar usuarios" (muestra la tabla).

**Implementación:** `ui/usuarios/GestionUsuariosActivity.kt`, `activity_gestion_usuarios.xml`. **Pruebas:** ambos botones ✅.

### 8.- REGISTRO DE USUARIO (R4, R7)
**Pauta:** igual al punto 5; además, tras registrar, **persistir y redirigir a Login (sin iniciar sesión automáticamente)**.

**Implementación:** se reutiliza `RegistroActivity` (sin duplicar Activities). Tras el éxito se abre el Login con la pila limpia (`NEW_TASK | CLEAR_TASK`). Persistencia simulada en `data/UsuarioRepository.kt`.

**Pruebas:** registro desde Gestión → Login con pila limpia (verificado con `dumpsys activity`) ✅.

### 9 y 10.- LISTAR, MODIFICAR Y ELIMINAR (R8, R7)
**Pauta:** tabla con Nombre y Apellidos (Email opcional) y buscador por nombre o apellidos, insensible a mayúsculas y acentos. Al seleccionar un usuario se abre una ventana para modificar Nombres, Apellidos y Email, con Guardar y Eliminar. Validaciones: obligatorios; nombres y apellidos solo letras y espacios; email. Notificaciones (éxito, error, confirmación de eliminación) con SweetAlert.

**Implementación:** `ui/usuarios/ListarUsuariosActivity.kt`, `UsuarioAdapter.kt` (RecyclerView), `ModificarUsuarioActivity.kt`, `item_usuario.xml`, `activity_listar_usuarios.xml`, `activity_modificar_usuario.xml`. Búsqueda con `Validador.normalizar()` (NFD, sin diacríticos, en minúsculas). Eliminar pide confirmación (rojo / gris) antes de borrar.

**Pruebas (emulador):** listado ✅ · búsqueda "CORTES" ✅ · "maria" encuentra "Ana Maria" y "Maria" ✅ · sin coincidencias ✅ · nombre inválido ✅ · email duplicado ✅ · apellido vacío ✅ · guardar y refrescar la lista ✅ · eliminar → cancelar ✅ / confirmar ✅.
Acentos: cubierto por la prueba unitaria `normalizar_ignora_mayusculas_y_acentos` (adb no permite escribir "é" en el emulador). **Probar a mano en el teléfono** buscando "jose" con un usuario "José".

### 11.- DATOS DE SENSORES (R9, R10)
**Pauta:** 1) consumir la **API de sensores vista en clases**; 2) imágenes de temperatura que cambian automáticamente (alta / baja); 3) ampolleta encendida/apagada al presionar; 4) linterna encendida/apagada al presionar. Íconos similares a la maqueta.

**Implementación:** `ui/sensores/SensoresActivity.kt`, `data/SensoresApi.kt` (Volley), `activity_sensores.xml`; imágenes vectoriales `ic_humedad`, `ic_temp_alta`, `ic_temp_baja`, `ic_ampolleta_on/off`, `ic_linterna_on/off`.
- Consulta cada 5 s solo con la pantalla visible; muestra un SweetAlert si falla (una sola vez).
- La URL se configura en `local.properties` → `sensores.api.url=...` (no queda en el código).
- Umbral de temperatura alta: `Constantes.UMBRAL_TEMPERATURA_ALTA = 20.0` °C (la pauta no define el valor; **confirmado por el equipo el 08-11-2026 y reconfirmado el 09-11-2026**).

**Pruebas (emulador):** ampolleta y linterna alternan ✅ · prueba de punta a punta con un servicio de eco (`httpbin.org`): 26,4° → termómetro rojo con sol ✅; 12° → termómetro azul con copo ✅; humedad 45% y 80% ✅ · sin URL → aviso SweetAlert, sin cierres ✅.
**API real (09-11-2026):** `https://pnk.cl/muestra_datos.php` → `{"temperatura":"29.55","humedad":"32.02"}` (HTTPS, números como texto). Configurada en `local.properties`; cubierta por la prueba unitaria `api_sensores_formato_real_pnk`. **Pendiente:** verla en el dispositivo.

### 12.- DATOS DEL DESARROLLADOR(ES) (R11)
**Pauta:** vista de solo lectura con tarjetas o lista: foto/avatar, Nombre y Apellidos, Rol (Frontend/Backend/QA/PM), correo institucional, Institución/Carrera/Sección y enlaces a GitHub/LinkedIn/portafolio.

**Implementación:** `ui/desarrollador/DesarrolladorActivity.kt`, `activity_desarrollador.xml`, `item_desarrollador.xml`, avatar `ic_avatar_desarrollador`. Datos en `res/values/desarrolladores.xml` (una tarjeta por integrante; un enlace vacío no se muestra).
**Rediseño (09-11-2026): "Nuestro equipo de desarrollo".**
- Integrantes: **Silvana Bastida** (Frontend, INACAP, silvana.bastida@inacapmail.cl, github.com/silvana-bast) y **Benjamín Caba** (Backend, INACAP, benjamin.caba@inacapmail.cl, github.com/bcabam).
- Cada integrante tiene una tarjeta (`bg_tarjeta_equipo`) con avatar de iniciales (azul marino con anillo turquesa), nombre, rol en una etiqueta, institución, correo y dos botones circulares:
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
- **Paleta tecnológica (09-11-2026)**, a juego con el robot: azul marino `#172B4D`, turquesa `#16C5D5`, celeste `#8EDCE8`, azul hielo `#EAF4FA` y blanco. Se agregó el turquesa oscuro `#0E7C88` para botones y textos de color, porque el turquesa claro no alcanza el contraste mínimo con texto blanco. Se reemplazaron todos los naranjos y rojos (bordes del menú, íconos, termómetro, linterna, botón Eliminar y alertas SweetAlert). Solo cambiaron recursos: `values/colors.xml`, los drawables y `raw/splash_appiot.json`. No hubo cambios de código ni de distribución. El ícono de error de los campos ahora es `drawable/ic_error_campo` (círculo turquesa con "!" azul marino), aplicado en `util/Ui.kt → enfocarError()`. La línea roja del globo del mensaje es una imagen fija del sistema: sus atributos de tema son privados y no se pueden cambiar.

---

## 4. Arquitectura y librerías

```
com.aplicacion.appiot
├── data/   Usuario, UsuarioRepository (SharedPreferences+JSON), HashClave (PBKDF2), SensoresApi (Volley)
├── util/   Constantes, Validador (puro/testeable), ValidacionFormulario, Alertas (SweetAlert), Ui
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

---

## 6. Pruebas realizadas

| Tipo | Resultado |
|---|---|
| `gradlew assembleDebug` / `assembleRelease` (R8) | ✅ BUILD SUCCESSFUL |
| `gradlew testDebugUnitTest` (7 pruebas: email, robustez, solo letras, acentos, hash, parser API, formato real pnk.cl) | ✅ 7/7 |
| `gradlew lintDebug` | ✅ 0 errores (quedan advertencias menores, ver §7) |
| Prueba manual en emulador Pixel API 37 (build debug y release firmado con la clave debug) | ✅ todos los flujos de §3 |
| Teléfono físico (Samsung SM-S931B, Android 16) | 🟡 App instalada; splash verificado (5000 ms). Falta grabar las evidencias |

---

## 7. Pendientes y errores conocidos

| # | Pendiente | Responsable |
|---|---|---|
| P1 | ✅ Resuelto 09-11-2026: `sensores.api.url=https://pnk.cl/muestra_datos.php` (HTTPS, no requiere tráfico en claro). Verificado en emulador el 09-11-2026 (23.1°, 34.8%, sin errores en Logcat). | — |
| P2 | ✅ Resuelto el 09-11-2026. La carrera y la sección no se muestran: el equipo eligió mostrar solo "INACAP". | — |
| P4 | Grabar las evidencias en el **teléfono físico** (§8). | Equipo |
| — | Advertencias de Lint sin impacto: `contentDescription` del logo (está definido en el estilo, Lint no lo detecta), versión nueva de AGP disponible (9.5.1). | — |

## 8. Evidencias a presentar (en el teléfono físico)

1. Ícono de AppIoT en el launcher del teléfono.
2. Splash Lottie → Login a los 5 s (cronómetro en pantalla o Logcat `AppIoT-Splash`).
3. Login: vacíos, email inválido, contraseña débil, botón bloqueado con progreso, credenciales incorrectas, ingreso correcto.
4. Registro desde Login: cada SweetAlert (obligatorios, formato, débil, no coincide, email duplicado, éxito) → Login.
5. Recuperar: vacío, formato, código incorrecto, código 12345, expiración del temporizador → Crear contraseña (débil, no coinciden, éxito) → ingreso con la nueva clave.
6. Menú con fecha/hora en vivo y las 3 opciones.
7. Gestión → Ingresar usuario → registro → redirección al Login (sin sesión automática).
8. Listar → búsqueda por nombre/apellido con mayúsculas y acentos → Modificar (validaciones + éxito) → Eliminar (confirmación + éxito).
9. Sensores con datos reales de la API, cambio de imagen de temperatura, ampolleta y linterna alternando.
10. Datos del desarrollador.
