package cl.corpaliv.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Lo que la app envía en PUT /auth/perfil (el usuario modifica SUS propios datos).
// El nombre es obligatorio. La clave nueva es opcional: si viene, hay que enviar también la clave actual.
// OJO: no hay campos de correo ni de rol, así que nadie puede cambiarse el rol desde su perfil.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PerfilRequest {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    private String nombre;

    private String claveActual;

    @Size(min = 8, max = 60, message = "La clave debe tener entre 8 y 60 caracteres")
    private String nuevaClave;
}
