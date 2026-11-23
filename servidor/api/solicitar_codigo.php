<?php
// Paso 1 de la recuperacion: genera un codigo aleatorio, bloquea la cuenta y envia el codigo por correo.
header('Content-Type: application/json; charset=utf-8');
require_once __DIR__ . '/conexion_mysqli.php';
require_once '/var/www/appiot_privado/correo_util.php';

const VIGENCIA_SEGUNDOS = 60;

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
if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
    responder(400, ['error' => 'Correo electronico invalido']);
}

try {
    $consulta = $conexion->prepare('SELECT id, nombres, email FROM usuarios WHERE LOWER(email) = ?');
    $consulta->bind_param('s', $email);
    $consulta->execute();
    $usuario = $consulta->get_result()->fetch_assoc();
    if (!$usuario) {
        responder(404, ['error' => 'No existe una cuenta asociada a ese correo.']);
    }

    // Codigo aleatorio de 5 digitos (la app tiene 5 casillas). Se guarda solo su hash.
    $codigo = str_pad((string)random_int(0, 99999), 5, '0', STR_PAD_LEFT);
    $id = (int)$usuario['id'];
    $hashCodigo = hash('sha256', $id . ':' . $codigo);

    // Se bloquea la cuenta. La vigencia se cuenta con la hora de la base de datos
    // (+5 s de margen por el tiempo de red; la app muestra 60 s).
    $consulta = $conexion->prepare(
        'UPDATE usuarios SET bloqueado = 1, codigo_hash = ?, codigo_intentos = 0,
                codigo_expira = NOW() + INTERVAL ' . (VIGENCIA_SEGUNDOS + 5) . ' SECOND,
                token_hash = NULL, token_expira = NULL
         WHERE id = ?'
    );
    $consulta->bind_param('si', $hashCodigo, $id);
    $consulta->execute();

    try {
        enviarCodigoRecuperacion($usuario['email'], $usuario['nombres'], $codigo, VIGENCIA_SEGUNDOS);
    } catch (Exception $e) {
        // Sin correo no hay forma de recuperar: se anula el codigo y se reactiva la cuenta.
        error_log('solicitar_codigo.php (correo): ' . $e->getMessage());
        $consulta = $conexion->prepare(
            'UPDATE usuarios SET bloqueado = 0, codigo_hash = NULL, codigo_expira = NULL WHERE id = ?'
        );
        $consulta->bind_param('i', $id);
        $consulta->execute();
        responder(502, ['error' => 'No se pudo enviar el correo. Intentalo nuevamente.']);
    }

    responder(200, ['exito' => true, 'vigencia' => VIGENCIA_SEGUNDOS]);
} catch (mysqli_sql_exception $e) {
    error_log('solicitar_codigo.php: ' . $e->getMessage());
    responder(500, ['error' => 'Error al solicitar el codigo']);
}
