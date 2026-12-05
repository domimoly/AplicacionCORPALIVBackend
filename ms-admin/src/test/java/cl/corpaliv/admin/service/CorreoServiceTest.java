package cl.corpaliv.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;

// Pruebas del envío del código por correo. El 'MailSender' es un mock: no se manda ningún correo de verdad.
@ExtendWith(MockitoExtension.class)
class CorreoServiceTest {

    @Mock
    private ObjectProvider<MailSender> proveedor;

    @Mock
    private MailSender enviador;

    @Test
    void sinCorreoConfigurado_noEnviaNadaYDevuelveFalse() {
        when(proveedor.getIfAvailable()).thenReturn(null);
        CorreoService servicio = new CorreoService(proveedor, "");

        assertFalse(servicio.estaConfigurado());
        assertFalse(servicio.enviarCodigoRecuperacion("ana@ejemplo.cl", "Ana", "123456", 15));
    }

    @Test
    void conCorreoConfigurado_enviaElMensajeConElCodigoAlDestinatario() {
        when(proveedor.getIfAvailable()).thenReturn(enviador);
        CorreoService servicio = new CorreoService(proveedor, "corpaliv@ejemplo.cl");

        assertTrue(servicio.estaConfigurado());
        assertTrue(servicio.enviarCodigoRecuperacion("ana@ejemplo.cl", "Ana Prueba", "004821", 15));

        ArgumentCaptor<SimpleMailMessage> capturado = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(enviador).send(capturado.capture());
        SimpleMailMessage mensaje = capturado.getValue();
        assertEquals("corpaliv@ejemplo.cl", mensaje.getFrom());
        assertEquals("ana@ejemplo.cl", mensaje.getTo()[0]);
        assertTrue(mensaje.getText().contains("004821"));
        assertTrue(mensaje.getText().contains("Ana Prueba"));
        assertTrue(mensaje.getText().contains("15 minutos"));
    }

    @Test
    void sinRemitenteConfigurado_noPoneElCampoFrom() {
        when(proveedor.getIfAvailable()).thenReturn(enviador);
        CorreoService servicio = new CorreoService(proveedor, "");

        servicio.enviarCodigoRecuperacion("ana@ejemplo.cl", "Ana", "123456", 15);

        ArgumentCaptor<SimpleMailMessage> capturado = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(enviador).send(capturado.capture());
        assertNull(capturado.getValue().getFrom());
    }

    @Test
    void siElEnvioFalla_devuelveFalseSinLanzarElError() {
        when(proveedor.getIfAvailable()).thenReturn(enviador);
        doThrow(new MailSendException("servidor de correo caído")).when(enviador).send(any(SimpleMailMessage.class));
        CorreoService servicio = new CorreoService(proveedor, "corpaliv@ejemplo.cl");

        assertFalse(servicio.enviarCodigoRecuperacion("ana@ejemplo.cl", "Ana", "123456", 15));
    }
}
