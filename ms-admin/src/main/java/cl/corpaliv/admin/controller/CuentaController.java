package cl.corpaliv.admin.controller;

import java.security.Principal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.corpaliv.admin.dto.LoginResponse;
import cl.corpaliv.admin.dto.MensajeResponse;
import cl.corpaliv.admin.dto.PerfilRequest;
import cl.corpaliv.admin.dto.RecuperarRequest;
import cl.corpaliv.admin.dto.RecuperarResponse;
import cl.corpaliv.admin.dto.RegistroRequest;
import cl.corpaliv.admin.dto.RestablecerRequest;
import cl.corpaliv.admin.dto.UsuarioResponse;
import cl.corpaliv.admin.service.CuentaService;
import jakarta.validation.Valid;

// ENDPOINTS de la cuenta propia: registro, recuperar clave y perfil. Comparte la ruta base /auth con AuthController.
// EXPLICAR: /registro, /recuperar y /restablecer son PÚBLICOS (la persona todavía no tiene sesión).
// /perfil exige token (cualquier rol): el correo sale del token (Principal), no de la petición,
// así nadie puede ver ni modificar la cuenta de otra persona.
@RestController
@RequestMapping("/auth")
public class CuentaController {

    private final CuentaService cuentaService;

    public CuentaController(CuentaService cuentaService) {
        this.cuentaService = cuentaService;
    }

    // POST /auth/registro  ->  PÚBLICO. Crea la cuenta (rol COLABORADOR) y responde 201 con el token
    @PostMapping("/registro")
    public ResponseEntity<LoginResponse> registrar(@Valid @RequestBody RegistroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cuentaService.registrar(request));
    }

    // POST /auth/recuperar  ->  PÚBLICO. Paso 1: genera el código de recuperación
    @PostMapping("/recuperar")
    public ResponseEntity<RecuperarResponse> recuperar(@Valid @RequestBody RecuperarRequest request) {
        return ResponseEntity.ok(cuentaService.solicitarRecuperacion(request));
    }

    // POST /auth/restablecer  ->  PÚBLICO. Paso 2: cambia la clave usando el código
    @PostMapping("/restablecer")
    public ResponseEntity<MensajeResponse> restablecer(@Valid @RequestBody RestablecerRequest request) {
        cuentaService.restablecerClave(request);
        return ResponseEntity.ok(new MensajeResponse("Clave actualizada. Ya puedes iniciar sesión"));
    }

    // GET /auth/perfil  ->  CON TOKEN (cualquier rol). Devuelve los datos de quien tiene la sesión
    @GetMapping("/perfil")
    public ResponseEntity<UsuarioResponse> perfil(Principal principal) {
        return ResponseEntity.ok(cuentaService.obtenerPerfil(principal.getName()));
    }

    // PUT /auth/perfil  ->  CON TOKEN (cualquier rol). Modifica el nombre y, si se pide, la clave
    @PutMapping("/perfil")
    public ResponseEntity<UsuarioResponse> actualizarPerfil(Principal principal,
                                                            @Valid @RequestBody PerfilRequest request) {
        return ResponseEntity.ok(cuentaService.actualizarPerfil(principal.getName(), request));
    }
}
