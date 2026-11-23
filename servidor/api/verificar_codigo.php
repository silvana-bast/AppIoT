<?php
// Paso 2 de la recuperacion: valida el codigo (vigencia e intentos) y entrega un permiso temporal
// para crear la nueva contrasena.
header('Content-Type: application/json; charset=utf-8');
require_once __DIR__ . '/conexion_mysqli.php';

const MAX_INTENTOS = 5;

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
$codigo = is_array($datos) ? trim((string)($datos['codigo'] ?? '')) : '';
if ($email === '' || !preg_match('/^\d{5}$/', $codigo)) {
    responder(400, ['error' => 'Ingresa el codigo de 5 digitos.']);
}

try {
    $consulta = $conexion->prepare(
        'SELECT id, codigo_hash, codigo_intentos, codigo_expira > NOW() AS vigente
         FROM usuarios WHERE LOWER(email) = ?'
    );
    $consulta->bind_param('s', $email);
    $consulta->execute();
    $usuario = $consulta->get_result()->fetch_assoc();

    if (!$usuario || $usuario['codigo_hash'] === null) {
        responder(410, ['error' => 'No hay un codigo activo. Solicita uno nuevo.']);
    }
    $id = (int)$usuario['id'];
    if ((int)$usuario['codigo_intentos'] >= MAX_INTENTOS) {
        responder(429, ['error' => 'Demasiados intentos. Solicita un codigo nuevo.']);
    }
    if (!$usuario['vigente']) {
        responder(410, ['error' => 'El codigo expiro. Solicita uno nuevo.']);
    }

    if (!hash_equals($usuario['codigo_hash'], hash('sha256', $id . ':' . $codigo))) {
        $consulta = $conexion->prepare('UPDATE usuarios SET codigo_intentos = codigo_intentos + 1 WHERE id = ?');
        $consulta->bind_param('i', $id);
        $consulta->execute();
        responder(400, ['error' => 'El codigo ingresado no es valido. Intentalo nuevamente.']);
    }

    // Codigo correcto: se invalida (un solo uso) y se entrega un permiso de 10 minutos.
    $token = bin2hex(random_bytes(32));
    $hashToken = hash('sha256', $token);
    $consulta = $conexion->prepare(
        'UPDATE usuarios SET codigo_hash = NULL, codigo_expira = NULL, codigo_intentos = 0,
                token_hash = ?, token_expira = NOW() + INTERVAL 10 MINUTE
         WHERE id = ?'
    );
    $consulta->bind_param('si', $hashToken, $id);
    $consulta->execute();

    responder(200, ['exito' => true, 'token' => $token]);
} catch (mysqli_sql_exception $e) {
    error_log('verificar_codigo.php: ' . $e->getMessage());
    responder(500, ['error' => 'Error al verificar el codigo']);
}
