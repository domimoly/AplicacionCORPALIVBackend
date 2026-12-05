package cl.corpaliv.admin.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;

// CORREO: envía el código de recuperación de la clave al correo de la persona.
// EXPLICAR: Spring crea el 'MailSender' (el que realmente manda el correo) SOLO si están escritos los datos del servidor de
// correo (spring.mail.host, usuario y clave) en 'application-local.properties' o en variables de entorno. Si no están, ese objeto
// no existe y el proyecto sigue en modo demostración. Por eso se pide con ObjectProvider: permite preguntar "¿existe?" sin fallar.
// Los datos del correo (sobre todo la clave) NUNCA se escriben en el código ni se suben a GitHub.
@Service
public class CorreoService {

    private static final Logger log = LoggerFactory.getLogger(CorreoService.class);

    private final ObjectProvider<MailSender> proveedor;
    private final String remitente;

    public CorreoService(ObjectProvider<MailSender> proveedor,
                         @Value("${spring.mail.username:}") String remitente) {
        this.proveedor = proveedor;
        this.remitente = remitente;
    }

    // true si hay un correo configurado para enviar
    public boolean estaConfigurado() {
        return proveedor.getIfAvailable() != null;
    }

    // Envía el código. Devuelve true si salió bien y false si no hay correo configurado o el envío falló.
    // EXPLICAR: no lanza el error hacia afuera: el código ya quedó guardado y la respuesta al usuario debe ser siempre la misma
    // (así nadie puede descubrir qué correos están registrados). El motivo del fallo queda escrito en la consola del servidor.
    public boolean enviarCodigoRecuperacion(String destino, String nombre, String codigo, int minutosDeValidez) {
        MailSender enviador = proveedor.getIfAvailable();
        if (enviador == null) {
            return false;
        }
        SimpleMailMessage mensaje = new SimpleMailMessage();
        if (remitente != null && !remitente.isBlank()) {
            mensaje.setFrom(remitente);
        }
        mensaje.setTo(destino);
        mensaje.setSubject("Código para recuperar tu clave - CORPALIV");
        mensaje.setText("Hola " + nombre + ",\n\n"
                + "Tu código de recuperación es: " + codigo + "\n\n"
                + "Sirve por " + minutosDeValidez + " minutos. Si no lo pediste tú, puedes ignorar este mensaje.\n\n"
                + "CORPALIV");
        try {
            enviador.send(mensaje);
            return true;
        } catch (MailException e) {
            log.warn("No se pudo enviar el correo de recuperación: {}", e.getMessage());
            return false;
        }
    }
}
