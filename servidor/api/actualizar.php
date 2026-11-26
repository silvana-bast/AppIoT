<?php
// Modifica nombres, apellidos, RUT y correo de un usuario (por id o uuid) usando MySQLi.
header('Content-Type: application/json; charset=utf-8');
require_once __DIR__ . '/conexion_mysqli.php';

function responder($codigo, $datos) {
    http_response_code($codigo);
    echo json_encode($datos, JSON_UNESCAPED_UNICODE);
    exit;
}

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    responder(405, ['error' => 'Metodo no permitido']);
}

$datos = json_decode(file_get_contents('php://input'), true);
if (!is_array($datos)) {
    responder(400, ['error' => 'Datos invalidos']);
}

// El usuario se identifica por su id o por su uuid (cambios hechos sin conexion). Si llegan ambos se usa el id.
$id = (int)($datos['id'] ?? 0);
$uuid = strtolower(trim((string)($datos['uuid'] ?? '')));
$nombres = trim((string)($datos['nombres'] ?? ''));
$apellidos = trim((string)($datos['apellidos'] ?? ''));
$rut = strtoupper(trim((string)($datos['rut'] ?? '')));
$email = strtolower(trim((string)($datos['email'] ?? '')));

$formatoUuid = '/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/';
if ($id <= 0 && !preg_match($formatoUuid, $uuid)) {
    responder(400, ['error' => 'Usuario invalido']);
}
if ($nombres === '' || $apellidos === '' || $rut === '' || $email === '') {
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

try {
    if ($id > 0) {
        $consulta = $conexion->prepare('SELECT id FROM usuarios WHERE id = ?');
        $consulta->bind_param('i', $id);
    } else {
        $consulta = $conexion->prepare('SELECT id FROM usuarios WHERE uuid = ?');
        $consulta->bind_param('s', $uuid);
    }
    $consulta->execute();
    $fila = $consulta->get_result()->fetch_row();
    if (!$fila) {
        responder(404, ['error' => 'El usuario ya no existe']);
    }
    $id = (int)$fila[0];

    $consulta = $conexion->prepare('SELECT id FROM usuarios WHERE LOWER(email) = ? AND id <> ?');
    $consulta->bind_param('si', $email, $id);
    $consulta->execute();
    if ($consulta->get_result()->fetch_row()) {
        responder(409, ['error' => 'Ya existe un usuario registrado con ese correo.']);
    }

    // El RUT se compara sin puntos para detectar el mismo RUT escrito con otro formato.
    $consulta = $conexion->prepare(
        "SELECT id FROM usuarios WHERE UPPER(REPLACE(rut, '.', '')) = REPLACE(?, '.', '') AND id <> ?"
    );
    $consulta->bind_param('si', $rut, $id);
    $consulta->execute();
    if ($consulta->get_result()->fetch_row()) {
        responder(409, ['error' => 'Ya existe un usuario registrado con ese RUT.']);
    }

    $consulta = $conexion->prepare(
        'UPDATE usuarios SET nombres = ?, apellidos = ?, rut = ?, email = ? WHERE id = ?'
    );
    $consulta->bind_param('ssssi', $nombres, $apellidos, $rut, $email, $id);
    $consulta->execute();

    responder(200, ['exito' => true, 'mensaje' => 'Usuario actualizado correctamente']);
} catch (mysqli_sql_exception $e) {
    if ($e->getCode() == 1062) {
        responder(409, ['error' => 'El RUT o correo ya esta registrado']);
    }
    error_log('actualizar.php: ' . $e->getMessage());
    responder(500, ['error' => 'Error al actualizar usuario']);
}
