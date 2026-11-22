<?php
// PLANTILLA SIN CONTRASEÑA. El archivo real (conexion.php) existe solo en el servidor
// (/var/www/html/api/conexion.php) y nunca se sube a GitHub.
// Para usarla: copiar como conexion.php y reemplazar los valores entre < >.

$host = 'localhost';
$dbname = 'appiot';
$username = '<usuario_mariadb>';
$password = '<contrasena_mariadb>';

try {
    $conexion = new PDO(
        "mysql:host=$host;dbname=$dbname;charset=utf8mb4",
        $username,
        $password,
        [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION]
    );
} catch (PDOException $e) {
    error_log($e->getMessage());
    http_response_code(500);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode(['error' => 'Error de conexion a la base de datos']);
    exit;
}
