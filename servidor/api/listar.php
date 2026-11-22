<?php
// Lista los usuarios desde MariaDB usando MySQLi. Nunca devuelve el hash ni la sal.
header('Content-Type: application/json; charset=utf-8');
require_once __DIR__ . '/conexion_mysqli.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    http_response_code(405);
    echo json_encode(['error' => 'Metodo no permitido']);
    exit;
}

try {
    $resultado = $conexion->query(
        'SELECT id, nombres, apellidos, rut, email FROM usuarios ORDER BY apellidos, nombres'
    );
    $usuarios = [];
    while ($fila = $resultado->fetch_assoc()) {
        $fila['id'] = (int)$fila['id'];
        $usuarios[] = $fila;
    }
    echo json_encode(['exito' => true, 'usuarios' => $usuarios], JSON_UNESCAPED_UNICODE);
} catch (mysqli_sql_exception $e) {
    error_log('listar.php: ' . $e->getMessage());
    http_response_code(500);
    echo json_encode(['error' => 'Error al listar usuarios']);
}
