<?php
// Inicio de sesion contra MariaDB usando MySQLi. La contrasena llega por POST (nunca en la URL)
// y se compara con el hash PBKDF2 guardado, igual que HashClave.kt en Android.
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
$clave = is_array($datos) ? (string)($datos['clave'] ?? '') : '';

if ($email === '' || $clave === '' || strlen($clave) > 1024) {
    responder(400, ['error' => 'Correo y contrasena son obligatorios']);
}

try {
    $consulta = $conexion->prepare(
        'SELECT id, nombres, apellidos, rut, email, password_hash, sal, bloqueado FROM usuarios WHERE LOWER(email) = ?'
    );
    $consulta->bind_param('s', $email);
    $consulta->execute();
    $usuario = $consulta->get_result()->fetch_assoc();

    // Cuenta bloqueada mientras hay una recuperacion de contrasena en curso: se avisa sin importar
    // la contrasena (durante la recuperacion lo normal es no recordarla).
    if ($usuario && (int)$usuario['bloqueado'] === 1) {
        responder(403, ['error' => 'Cuenta bloqueada temporalmente por recuperacion de contrasena. Completa la recuperacion para reactivarla.']);
    }

    // Se calcula el hash aunque el correo no exista, para no revelar cuales correos estan registrados.
    $sal = $usuario ? $usuario['sal'] : str_repeat('0', 32);
    $hash = hash_pbkdf2('sha1', $clave, hex2bin($sal), 10000, 64);

    if (!$usuario || !hash_equals($usuario['password_hash'], $hash)) {
        responder(401, ['error' => 'Usuario o contrasena incorrectos.']);
    }

    responder(200, [
        'exito' => true,
        'usuario' => [
            'id' => (int)$usuario['id'],
            'nombres' => $usuario['nombres'],
            'apellidos' => $usuario['apellidos'],
            'rut' => $usuario['rut'],
            'email' => $usuario['email'],
        ],
    ]);
} catch (mysqli_sql_exception $e) {
    error_log('login.php: ' . $e->getMessage());
    responder(500, ['error' => 'Error al iniciar sesion']);
}
