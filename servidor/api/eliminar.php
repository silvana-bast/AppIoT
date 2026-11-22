<?php
// Elimina un usuario por su id usando MySQLi.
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
if ($id <= 0) {
    responder(400, ['error' => 'Usuario invalido']);
}

try {
    $consulta = $conexion->prepare('DELETE FROM usuarios WHERE id = ?');
    $consulta->bind_param('i', $id);
    $consulta->execute();
    if ($consulta->affected_rows === 0) {
        responder(404, ['error' => 'El usuario ya no existe']);
    }
    responder(200, ['exito' => true, 'mensaje' => 'Usuario eliminado correctamente']);
} catch (mysqli_sql_exception $e) {
    error_log('eliminar.php: ' . $e->getMessage());
    responder(500, ['error' => 'Error al eliminar usuario']);
}
