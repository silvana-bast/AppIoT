<?php
// Elimina un usuario por su id o por su uuid usando MySQLi.
// Si llegan ambos se usa el id. 404 si el usuario no existe (la app lo toma como
// "ya eliminado" al sincronizar los cambios hechos sin conexion).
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
$id = is_array($datos) ? (int)($datos['id'] ?? 0) : 0;
$uuid = is_array($datos) ? strtolower(trim((string)($datos['uuid'] ?? ''))) : '';
$formatoUuid = '/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/';
if ($id <= 0 && !preg_match($formatoUuid, $uuid)) {
    responder(400, ['error' => 'Usuario invalido']);
}

try {
    if ($id > 0) {
        $consulta = $conexion->prepare('DELETE FROM usuarios WHERE id = ?');
        $consulta->bind_param('i', $id);
    } else {
        $consulta = $conexion->prepare('DELETE FROM usuarios WHERE uuid = ?');
        $consulta->bind_param('s', $uuid);
    }
    $consulta->execute();
    if ($consulta->affected_rows === 0) {
        responder(404, ['error' => 'El usuario ya no existe']);
    }
    responder(200, ['exito' => true, 'mensaje' => 'Usuario eliminado correctamente']);
} catch (mysqli_sql_exception $e) {
    error_log('eliminar.php: ' . $e->getMessage());
    responder(500, ['error' => 'Error al eliminar usuario']);
}
