package cl.corpaliv.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Lo que la app envía en POST /auth/recuperar (paso 1 de recuperar la clave: pedir el código)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecuperarRequest {

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no tiene un formato válido")
    private String correo;
}
