package cl.corpaliv.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Lo que la app envía en POST /auth/registro (una persona se crea su propia cuenta).
// EXPLICAR: este DTO NO tiene campo "rol" a propósito. El rol lo decide el servidor (siempre COLABORADOR);
// si el rol viniera en la petición, cualquiera podría registrarse como ADMIN.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegistroRequest {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    private String nombre;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no tiene un formato válido")
    @Size(max = 120, message = "El correo no puede superar los 120 caracteres")
    private String correo;

    @NotBlank(message = "La clave es obligatoria")
    @Size(min = 8, max = 60, message = "La clave debe tener entre 8 y 60 caracteres")
    private String clave;
}
