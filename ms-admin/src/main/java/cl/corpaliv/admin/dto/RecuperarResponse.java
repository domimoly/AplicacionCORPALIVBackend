package cl.corpaliv.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Respuesta de POST /auth/recuperar.
// EXPLICAR: el mensaje es el mismo exista o no el correo, así no se le dice a un atacante qué correos están registrados.
// 'codigoDemo' solo viene con valor en modo demostración (recuperacion.mostrar-codigo=true), porque este proyecto no
// tiene servicio de correo. En un sistema real el código se enviaría por correo y este campo NO existiría.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecuperarResponse {
    private String mensaje;
    private String codigoDemo;
}
