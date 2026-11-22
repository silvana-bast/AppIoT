<?php
header('Content-Type: application/json; charset=utf-8');

require_once __DIR__ . '/conexion.php';

// Solo permitir solicitudes POST
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    echo json_encode(['error' => 'Metodo no permitido']);
    exit;
}


// Recibir datos JSON
$datos = json_decode(file_get_contents('php://input'), true);

$nombres = trim($datos['nombres'] ?? '');
$apellidos = trim($datos['apellidos'] ?? '');
$rut = trim($datos['rut'] ?? '');
$email = strtolower(trim($datos['email'] ?? ''));
$clave = $datos['clave'] ?? '';

// Validar campos
if (!$nombres || !$apellidos || !$rut || !$email || !$clave) {
    http_response_code(400);
    echo json_encode(['error' => 'Todos los campos son obligatorios']);
    exit;
}

if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
    http_response_code(400);
    echo json_encode(['error' => 'Correo electronico invalido']);
    exit;
}

if (strlen($clave) < 8 || strlen($clave) > 1024) {
    http_response_code(400);
    echo json_encode(['error' => 'Contrasena invalida']);
    exit;
}

try {
    // Generar sal aleatoria de 16 bytes (32 caracteres hex)
    $sal = bin2hex(random_bytes(16));

    // PBKDF2 compatible con Android HashClave.kt
    $hash = hash_pbkdf2(
        'sha1',
        $clave,
        hex2bin($sal),
        10000,
        64
    );

    // Insertar usuario
    $sql = "INSERT INTO usuarios
            (nombres, apellidos, rut, email, password_hash, sal)
            VALUES (:nombres, :apellidos, :rut, :email, :hash, :sal)";

    $stmt = $conexion->prepare($sql);

    $stmt->execute([
        ':nombres' => $nombres,
        ':apellidos' => $apellidos,
        ':rut' => $rut,
        ':email' => $email,
        ':hash' => $hash,
        ':sal' => $sal
    ]);

    http_response_code(201);

    echo json_encode([
        'exito' => true,
        'mensaje' => 'Usuario registrado correctamente',
        'id' => (int)$conexion->lastInsertId()
    ]);

} catch (PDOException $e) {
    if ($e->getCode() == '23000') {
        http_response_code(409);
        echo json_encode(['error' => 'El RUT o correo ya esta registrado']);
    } else {
        error_log($e->getMessage());
        http_response_code(500);
        echo json_encode(['error' => 'Error al registrar usuario']);
    }
}
