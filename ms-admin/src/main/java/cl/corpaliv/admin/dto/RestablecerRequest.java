package cl.corpaliv.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Lo que la app envía en POST /auth/restablecer (paso 2: el código recibido + la clave nueva)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RestablecerRequest {

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no tiene un formato válido")
    private String correo;

    @NotBlank(message = "El código es obligatorio")
    @Pattern(regexp = "\\d{6}", message = "El código tiene 6 dígitos")
    private String codigo;

    @NotBlank(message = "La clave nueva es obligatoria")
    @Size(min = 8, max = 60, message = "La clave debe tener entre 8 y 60 caracteres")
    private String nuevaClave;
}
