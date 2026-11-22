<?php
// Conexion MySQLi (exigida por la pauta). Reutiliza las credenciales de conexion.php
// para que la contrasena siga escrita en un solo lugar.
require_once __DIR__ . '/conexion.php';
$conexion = null; // cierra la conexion PDO, aqui no se usa

mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);
try {
    $conexion = new mysqli($host, $username, $password, $dbname);
    $conexion->set_charset('utf8mb4');
} catch (mysqli_sql_exception $e) {
    error_log('MySQLi: ' . $e->getMessage());
    http_response_code(500);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode(['error' => 'Error de conexion a la base de datos']);
    exit;
}
unset($password);
