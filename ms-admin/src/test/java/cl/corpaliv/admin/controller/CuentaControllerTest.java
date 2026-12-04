package cl.corpaliv.admin.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import cl.corpaliv.admin.dto.LoginResponse;
import cl.corpaliv.admin.dto.PerfilRequest;
import cl.corpaliv.admin.dto.RecuperarRequest;
import cl.corpaliv.admin.dto.RecuperarResponse;
import cl.corpaliv.admin.dto.RegistroRequest;
import cl.corpaliv.admin.dto.RestablecerRequest;
import cl.corpaliv.admin.dto.UsuarioResponse;
import cl.corpaliv.admin.exception.BadRequestException;
import cl.corpaliv.admin.exception.GlobalExceptionHandler;
import cl.corpaliv.admin.service.CuentaService;

// PRUEBAS DEL CONTROLADOR de la cuenta propia con MockMvc (peticiones HTTP simuladas, sin levantar el servidor).
// El servicio es un mock. Para /perfil se simula la sesión con .principal(...): en la app real el nombre
// del Principal es el correo que viene dentro del token JWT.
@ExtendWith(MockitoExtension.class)
class CuentaControllerTest {

    private MockMvc mockMvc;

    @Mock
    private CuentaService cuentaService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new CuentaController(cuentaService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // ---------- registro ----------

    @Test
    void registro_conDatosCorrectos_responde201ConToken() throws Exception {
        LoginResponse respuesta = new LoginResponse("token-de-prueba", "Bearer", 28800L,
                "Persona Nueva", "nueva@ejemplo.cl", "COLABORADOR");
        when(cuentaService.registrar(any(RegistroRequest.class))).thenReturn(respuesta);

        mockMvc.perform(post("/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Persona Nueva\",\"correo\":\"nueva@ejemplo.cl\",\"clave\":\"Clave12345\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("token-de-prueba"))
                .andExpect(jsonPath("$.rol").value("COLABORADOR"));
    }

    @Test
    void registro_conClaveCorta_responde400YNoLlamaAlServicio() throws Exception {
        mockMvc.perform(post("/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Persona Nueva\",\"correo\":\"nueva@ejemplo.cl\",\"clave\":\"corta\"}"))
                .andExpect(status().isBadRequest());

        verify(cuentaService, never()).registrar(any());
    }

    @Test
    void registro_conCorreoRepetido_responde400ConMensaje() throws Exception {
        when(cuentaService.registrar(any(RegistroRequest.class)))
                .thenThrow(new BadRequestException("Ya existe un usuario con ese correo"));

        mockMvc.perform(post("/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Persona\",\"correo\":\"gestor@ejemplo.cl\",\"clave\":\"Clave12345\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ya existe un usuario con ese correo"));
    }

    // ---------- recuperar clave ----------

    @Test
    void recuperar_conCorreo_responde200ConElMensajeYElCodigoDemo() throws Exception {
        when(cuentaService.solicitarRecuperacion(any(RecuperarRequest.class)))
                .thenReturn(new RecuperarResponse("Se generó un código", "482910"));

        mockMvc.perform(post("/auth/recuperar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"gestor@ejemplo.cl\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Se generó un código"))
                .andExpect(jsonPath("$.codigoDemo").value("482910"));
    }

    @Test
    void recuperar_conCorreoInvalido_responde400() throws Exception {
        mockMvc.perform(post("/auth/recuperar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"no-es-un-correo\"}"))
                .andExpect(status().isBadRequest());

        verify(cuentaService, never()).solicitarRecuperacion(any());
    }

    @Test
    void restablecer_conCodigoCorrecto_responde200() throws Exception {
        mockMvc.perform(post("/auth/restablecer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"gestor@ejemplo.cl\",\"codigo\":\"482910\",\"nuevaClave\":\"ClaveNueva2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").exists());

        verify(cuentaService).restablecerClave(any(RestablecerRequest.class));
    }

    @Test
    void restablecer_conCodigoInvalido_responde400ConMensaje() throws Exception {
        org.mockito.Mockito.doThrow(new BadRequestException("El código no es válido o ya venció"))
                .when(cuentaService).restablecerClave(any(RestablecerRequest.class));

        mockMvc.perform(post("/auth/restablecer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"gestor@ejemplo.cl\",\"codigo\":\"000000\",\"nuevaClave\":\"ClaveNueva2026\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El código no es válido o ya venció"));
    }

    @Test
    void restablecer_conCodigoConLetras_responde400YNoLlamaAlServicio() throws Exception {
        mockMvc.perform(post("/auth/restablecer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"gestor@ejemplo.cl\",\"codigo\":\"abc123\",\"nuevaClave\":\"ClaveNueva2026\"}"))
                .andExpect(status().isBadRequest());

        verify(cuentaService, never()).restablecerClave(any());
    }

    // ---------- perfil ----------

    @Test
    void perfil_get_usaElCorreoDelTokenYResponde200() throws Exception {
        when(cuentaService.obtenerPerfil("gestor@ejemplo.cl"))
                .thenReturn(new UsuarioResponse(1L, "Gestor demo", "gestor@ejemplo.cl", "GESTOR", true));

        mockMvc.perform(get("/auth/perfil").principal(() -> "gestor@ejemplo.cl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Gestor demo"))
                .andExpect(jsonPath("$.rol").value("GESTOR"));
    }

    @Test
    void perfil_put_conNombre_responde200() throws Exception {
        when(cuentaService.actualizarPerfil(eq("gestor@ejemplo.cl"), any(PerfilRequest.class)))
                .thenReturn(new UsuarioResponse(1L, "Nombre Nuevo", "gestor@ejemplo.cl", "GESTOR", true));

        mockMvc.perform(put("/auth/perfil")
                        .principal(() -> "gestor@ejemplo.cl")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Nombre Nuevo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Nombre Nuevo"));
    }

    @Test
    void perfil_put_sinNombre_responde400YNoLlamaAlServicio() throws Exception {
        mockMvc.perform(put("/auth/perfil")
                        .principal(() -> "gestor@ejemplo.cl")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\"}"))
                .andExpect(status().isBadRequest());

        verify(cuentaService, never()).actualizarPerfil(any(), any());
    }
}
