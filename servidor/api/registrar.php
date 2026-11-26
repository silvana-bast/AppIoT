<?php
// Registra un usuario en MariaDB usando MySQLi (mismo estilo que actualizar.php).
// Acepta un "uuid" opcional generado en el telefono: si ese uuid ya existe, responde 200 con el
// id existente y NO crea un duplicado. Asi la sincronizacion del modo sin conexion es idempotente
// (si la respuesta se pierde y la app reintenta, el usuario no se registra dos veces).
header('Content-Type: application/json; charset=utf-8');
require_once __DIR__ . '/conexion_mysqli.php';

function responder($codigo, $datos) {
    http_response_code($codigo);
    echo json_encode($datos, JSON_UNESCAPED_UNICODE);
    exit;
}

/** UUID version 4 para los registros que llegan sin uuid (por ejemplo, desde versiones antiguas). */
function generar_uuid() {
    $b = random_bytes(16);
    $b[6] = chr((ord($b[6]) & 0x0f) | 0x40);
    $b[8] = chr((ord($b[8]) & 0x3f) | 0x80);
    return vsprintf('%s%s-%s-%s-%s-%s%s%s', str_split(bin2hex($b), 4));
}

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    responder(405, ['error' => 'Metodo no permitido']);
}

$datos = json_decode(file_get_contents('php://input'), true);
if (!is_array($datos)) {
    responder(400, ['error' => 'Datos invalidos']);
}

$nombres = trim((string)($datos['nombres'] ?? ''));
$apellidos = trim((string)($datos['apellidos'] ?? ''));
$rut = strtoupper(trim((string)($datos['rut'] ?? '')));
$email = strtolower(trim((string)($datos['email'] ?? '')));
$clave = (string)($datos['clave'] ?? '');
$uuid = strtolower(trim((string)($datos['uuid'] ?? '')));

if ($nombres === '' || $apellidos === '' || $rut === '' || $email === '' || $clave === '') {
    responder(400, ['error' => 'Todos los campos son obligatorios']);
}
$soloLetras = '/^\p{L}+( \p{L}+)*$/u';
if (!preg_match($soloLetras, $nombres) || !preg_match($soloLetras, $apellidos)) {
    responder(400, ['error' => 'Nombres y apellidos solo pueden tener letras y espacios']);
}
if (strlen($nombres) > 100 || strlen($apellidos) > 100 || strlen($rut) > 12 || strlen($email) > 254) {
    responder(400, ['error' => 'Algun dato supera el largo permitido']);
}
if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
    responder(400, ['error' => 'Correo electronico invalido']);
}
if (strlen($clave) < 8 || strlen($clave) > 1024) {
    responder(400, ['error' => 'Contrasena invalida']);
}
$formatoUuid = '/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/';
if ($uuid === '') {
    $uuid = generar_uuid();
} elseif (!preg_match($formatoUuid, $uuid)) {
    responder(400, ['error' => 'Identificador (uuid) invalido']);
}

/** Devuelve el id del usuario con ese uuid, o null si no existe. */
function id_por_uuid($conexion, $uuid) {
    $consulta = $conexion->prepare('SELECT id FROM usuarios WHERE uuid = ?');
    $consulta->bind_param('s', $uuid);
    $consulta->execute();
    $fila = $consulta->get_result()->fetch_row();
    return $fila ? (int)$fila[0] : null;
}

try {
    // Idempotencia: la misma operacion enviada otra vez no duplica el usuario.
    $existente = id_por_uuid($conexion, $uuid);
    if ($existente !== null) {
        responder(200, [
            'exito' => true,
            'mensaje' => 'El usuario ya estaba registrado',
            'id' => $existente,
            'uuid' => $uuid,
        ]);
    }

    $consulta = $conexion->prepare('SELECT id FROM usuarios WHERE LOWER(email) = ?');
    $consulta->bind_param('s', $email);
    $consulta->execute();
    if ($consulta->get_result()->fetch_row()) {
        responder(409, ['error' => 'Ya existe un usuario registrado con ese correo.']);
    }

    // El RUT se compara sin puntos para detectar el mismo RUT escrito con otro formato.
    $consulta = $conexion->prepare(
        "SELECT id FROM usuarios WHERE UPPER(REPLACE(rut, '.', '')) = REPLACE(?, '.', '')"
    );
    $consulta->bind_param('s', $rut);
    $consulta->execute();
    if ($consulta->get_result()->fetch_row()) {
        responder(409, ['error' => 'Ya existe un usuario registrado con ese RUT.']);
    }

    // PBKDF2-HMAC-SHA1, 10.000 iteraciones, 32 bytes (64 hex), sal de 16 bytes: igual que HashClave.kt.
    $sal = bin2hex(random_bytes(16));
    $hash = hash_pbkdf2('sha1', $clave, hex2bin($sal), 10000, 64);

    $consulta = $conexion->prepare(
        'INSERT INTO usuarios (uuid, nombres, apellidos, rut, email, password_hash, sal) VALUES (?, ?, ?, ?, ?, ?, ?)'
    );
    $consulta->bind_param('sssssss', $uuid, $nombres, $apellidos, $rut, $email, $hash, $sal);
    $consulta->execute();

    responder(201, [
        'exito' => true,
        'mensaje' => 'Usuario registrado correctamente',
        'id' => (int)$conexion->insert_id,
        'uuid' => $uuid,
    ]);
} catch (mysqli_sql_exception $e) {
    if ($e->getCode() == 1062) {
        // Dos envios simultaneos con el mismo uuid: el segundo devuelve el usuario ya creado.
        $existente = id_por_uuid($conexion, $uuid);
        if ($existente !== null) {
            responder(200, ['exito' => true, 'mensaje' => 'El usuario ya estaba registrado', 'id' => $existente, 'uuid' => $uuid]);
        }
        responder(409, ['error' => 'El RUT o correo ya esta registrado']);
    }
    error_log('registrar.php: ' . $e->getMessage());
    responder(500, ['error' => 'Error al registrar usuario']);
}
