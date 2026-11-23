<?php
// Paso 3 de la recuperacion: guarda la nueva contrasena (hash PBKDF2 compatible con HashClave.kt)
// y reactiva la cuenta.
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
$email = is_array($datos) ? strtolower(trim((string)($datos['email'] ?? ''))) : '';
$token = is_array($datos) ? (string)($datos['token'] ?? '') : '';
$clave = is_array($datos) ? (string)($datos['clave'] ?? '') : '';

if ($email === '' || !preg_match('/^[0-9a-f]{64}$/', $token)) {
    responder(400, ['error' => 'Solicitud invalida. Repite la recuperacion.']);
}
// Misma regla de contrasena robusta que la app.
$robusta = strlen($clave) >= 8 && strlen($clave) <= 1024
    && preg_match('/\p{Lu}/u', $clave) && preg_match('/\p{Ll}/u', $clave)
    && preg_match('/\d/', $clave) && preg_match('/[^\p{L}\d\s]/u', $clave);
if (!$robusta) {
    responder(400, ['error' => 'La contrasena no cumple los requisitos de seguridad.']);
}

try {
    $consulta = $conexion->prepare(
        'SELECT id, token_hash, token_expira > NOW() AS vigente FROM usuarios WHERE LOWER(email) = ?'
    );
    $consulta->bind_param('s', $email);
    $consulta->execute();
    $usuario = $consulta->get_result()->fetch_assoc();

    if (!$usuario || $usuario['token_hash'] === null || !$usuario['vigente']
        || !hash_equals($usuario['token_hash'], hash('sha256', $token))) {
        responder(403, ['error' => 'El permiso para cambiar la contrasena expiro. Repite la recuperacion.']);
    }

    $sal = bin2hex(random_bytes(16));
    $hash = hash_pbkdf2('sha1', $clave, hex2bin($sal), 10000, 64);
    $id = (int)$usuario['id'];

    $consulta = $conexion->prepare(
        'UPDATE usuarios SET password_hash = ?, sal = ?, bloqueado = 0,
                token_hash = NULL, token_expira = NULL,
                codigo_hash = NULL, codigo_expira = NULL, codigo_intentos = 0
         WHERE id = ?'
    );
    $consulta->bind_param('ssi', $hash, $sal, $id);
    $consulta->execute();

    responder(200, ['exito' => true, 'mensaje' => 'Contrasena actualizada. La cuenta fue reactivada.']);
} catch (mysqli_sql_exception $e) {
    error_log('cambiar_clave.php: ' . $e->getMessage());
    responder(500, ['error' => 'Error al cambiar la contrasena']);
}
