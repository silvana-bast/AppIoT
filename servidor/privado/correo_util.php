<?php
// Envio de correos con PHPMailer (Gmail SMTP). Vive fuera de la carpeta publica:
// /var/www/appiot_privado/correo_util.php. Las credenciales estan en correo.php (no se versiona).
use PHPMailer\PHPMailer\PHPMailer;

require_once __DIR__ . '/PHPMailer/src/Exception.php';
require_once __DIR__ . '/PHPMailer/src/PHPMailer.php';
require_once __DIR__ . '/PHPMailer/src/SMTP.php';

/** Envia el codigo de recuperacion. Lanza PHPMailer\PHPMailer\Exception si falla. */
function enviarCodigoRecuperacion(string $destino, string $nombre, string $codigo, int $segundos): void
{
    $credenciales = require __DIR__ . '/correo.php';

    $correo = new PHPMailer(true);
    $correo->isSMTP();
    $correo->Host = 'smtp.gmail.com';
    $correo->SMTPAuth = true;
    $correo->Username = $credenciales['usuario'];
    $correo->Password = $credenciales['clave'];
    $correo->SMTPSecure = PHPMailer::ENCRYPTION_STARTTLS;
    $correo->Port = 587;
    $correo->Timeout = 15;
    $correo->CharSet = 'UTF-8';

    $correo->setFrom($credenciales['usuario'], 'AppIoT');
    $correo->addAddress($destino, $nombre);
    $correo->isHTML(true);
    $correo->Subject = 'Código de recuperación AppIoT';

    $nombreSeguro = htmlspecialchars($nombre, ENT_QUOTES, 'UTF-8');
    $correo->Body = '
        <div style="font-family: Arial, Helvetica, sans-serif; max-width: 480px; margin: 32px auto;
                    padding: 28px; border: 1px solid #dddddd; border-radius: 10px; text-align: center;">
            <h2 style="color: #1b3a5c; margin-top: 0;">Recuperación de contraseña</h2>
            <p style="color: #555555; font-size: 16px;">Hola ' . $nombreSeguro . ', tu código de verificación es:</p>
            <div style="margin: 22px 0; padding: 18px; background: #f1f5f9; border-radius: 8px;
                        font-size: 34px; font-weight: bold; letter-spacing: 10px; color: #111111;">' . $codigo . '</div>
            <p style="color: #777777; font-size: 14px;">Vence en ' . $segundos . ' segundos y solo se puede usar una vez.</p>
            <p style="color: #777777; font-size: 14px;">Tu cuenta quedó bloqueada temporalmente hasta que crees una nueva contraseña.</p>
            <p style="color: #999999; font-size: 12px;">Si no solicitaste este código, ignora este correo.</p>
        </div>';
    $correo->AltBody = "Tu código de recuperación AppIoT es $codigo. Vence en $segundos segundos.";

    $correo->send();
}
