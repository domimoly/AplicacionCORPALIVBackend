package cl.corpaliv.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import cl.corpaliv.admin.dto.LoginResponse;
import cl.corpaliv.admin.dto.PerfilRequest;
import cl.corpaliv.admin.dto.RecuperarRequest;
import cl.corpaliv.admin.dto.RecuperarResponse;
import cl.corpaliv.admin.dto.RegistroRequest;
import cl.corpaliv.admin.dto.RestablecerRequest;
import cl.corpaliv.admin.dto.UsuarioResponse;
import cl.corpaliv.admin.exception.BadRequestException;
import cl.corpaliv.admin.exception.ResourceNotFoundException;
import cl.corpaliv.admin.model.Rol;
import cl.corpaliv.admin.model.Usuario;
import cl.corpaliv.admin.repository.RolRepository;
import cl.corpaliv.admin.repository.UsuarioRepository;

// Pruebas del registro, la recuperación de clave y el perfil. Los repositorios y el JwtService son mocks;
// el PasswordEncoder es el BCrypt real, así se comprueba de verdad que la clave y el código se guardan con hash.
@ExtendWith(MockitoExtension.class)
class CuentaServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RolRepository rolRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private CorreoService correoService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private CuentaService cuentaService;

    @BeforeEach
    void setUp() {
        cuentaService = new CuentaService(usuarioRepository, rolRepository, passwordEncoder, jwtService, correoService, true);
    }

    // Usuario activo con rol GESTOR y la clave "Gestor2026" (sin código de recuperación)
    private Usuario crearUsuario() {
        Rol rol = new Rol(1L, "GESTOR", "Gestor");
        return new Usuario(1L, "Gestor demo", "gestor@ejemplo.cl", passwordEncoder.encode("Gestor2026"), true, rol);
    }

    // Usuario que ya pidió recuperar la clave: el código es "123456", con la fecha de vencimiento y los intentos indicados
    private Usuario crearUsuarioConCodigo(LocalDateTime expira, int intentos) {
        Usuario usuario = crearUsuario();
        usuario.setCodigoRecuperacionHash(passwordEncoder.encode("123456"));
        usuario.setCodigoExpira(expira);
        usuario.setIntentosCodigo(intentos);
        return usuario;
    }

    // ---------- registro ----------

    @Test
    void registrar_conDatosValidos_creaColaboradorConClaveConHashYDevuelveSesion() {
        Rol colaborador = new Rol(4L, "COLABORADOR", "Colaborador");
        when(usuarioRepository.existsByCorreo("nueva@ejemplo.cl")).thenReturn(false);
        when(rolRepository.findByNombre("COLABORADOR")).thenReturn(Optional.of(colaborador));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(llamada -> llamada.getArgument(0));
        when(jwtService.generarToken(any(Usuario.class))).thenReturn("token-de-prueba");
        when(jwtService.segundosDeVida()).thenReturn(28800L);

        // Con mayúsculas y espacios a propósito: el registro normaliza el correo y el nombre
        LoginResponse respuesta = cuentaService.registrar(
                new RegistroRequest("  Persona Nueva ", " Nueva@Ejemplo.cl ", "Clave12345"));

        ArgumentCaptor<Usuario> capturado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(capturado.capture());
        Usuario guardado = capturado.getValue();
        assertEquals("Persona Nueva", guardado.getNombre());
        assertEquals("nueva@ejemplo.cl", guardado.getCorreo());
        assertEquals("COLABORADOR", guardado.getRol().getNombre());
        assertTrue(guardado.isActivo());
        assertNotEquals("Clave12345", guardado.getClaveHash());
        assertTrue(passwordEncoder.matches("Clave12345", guardado.getClaveHash()));

        assertEquals("token-de-prueba", respuesta.getToken());
        assertEquals("Bearer", respuesta.getTipo());
        assertEquals("COLABORADOR", respuesta.getRol());
        assertEquals("nueva@ejemplo.cl", respuesta.getCorreo());
    }

    @Test
    void registrar_conCorreoRepetido_lanzaBadRequestYNoGuarda() {
        when(usuarioRepository.existsByCorreo("gestor@ejemplo.cl")).thenReturn(true);

        BadRequestException error = assertThrows(BadRequestException.class,
                () -> cuentaService.registrar(new RegistroRequest("Otra persona", "gestor@ejemplo.cl", "Clave12345")));

        assertEquals("Ya existe un usuario con ese correo", error.getMessage());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void registrar_sinRolColaboradorEnLaBaseDeDatos_lanzaIllegalState() {
        when(usuarioRepository.existsByCorreo("nueva@ejemplo.cl")).thenReturn(false);
        when(rolRepository.findByNombre("COLABORADOR")).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> cuentaService.registrar(new RegistroRequest("Persona", "nueva@ejemplo.cl", "Clave12345")));

        verify(usuarioRepository, never()).save(any());
    }

    // ---------- recuperar clave: paso 1 (pedir el código) ----------

    @Test
    void solicitarRecuperacion_conCorreoExistente_guardaElCodigoConHashYLoDevuelveEnModoDemo() {
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(crearUsuario()));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(llamada -> llamada.getArgument(0));

        RecuperarResponse respuesta = cuentaService.solicitarRecuperacion(new RecuperarRequest(" Gestor@Ejemplo.cl "));

        assertNotNull(respuesta.getCodigoDemo());
        assertTrue(respuesta.getCodigoDemo().matches("\\d{6}"));

        ArgumentCaptor<Usuario> capturado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(capturado.capture());
        Usuario guardado = capturado.getValue();
        // el código NO se guarda en texto: se guarda su hash
        assertNotEquals(respuesta.getCodigoDemo(), guardado.getCodigoRecuperacionHash());
        assertTrue(passwordEncoder.matches(respuesta.getCodigoDemo(), guardado.getCodigoRecuperacionHash()));
        assertEquals(0, guardado.getIntentosCodigo());
        // vence en unos 15 minutos
        assertTrue(guardado.getCodigoExpira().isAfter(LocalDateTime.now().plusMinutes(14)));
        assertTrue(guardado.getCodigoExpira().isBefore(LocalDateTime.now().plusMinutes(16)));
    }

    @Test
    void solicitarRecuperacion_conModoDemoApagado_noDevuelveElCodigo() {
        CuentaService sinDemo = new CuentaService(usuarioRepository, rolRepository, passwordEncoder, jwtService, correoService, false);
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(crearUsuario()));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(llamada -> llamada.getArgument(0));

        RecuperarResponse respuesta = sinDemo.solicitarRecuperacion(new RecuperarRequest("gestor@ejemplo.cl"));

        assertNull(respuesta.getCodigoDemo());
        assertEquals(CuentaService.MENSAJE_RECUPERACION, respuesta.getMensaje());
        // igual se generó y guardó el código
        verify(usuarioRepository).save(any(Usuario.class));
    }

    @Test
    void solicitarRecuperacion_conCorreoConfigurado_enviaElCodigoPorCorreoYCambiaElMensaje() {
        CuentaService conCorreo = new CuentaService(usuarioRepository, rolRepository, passwordEncoder, jwtService, correoService, false);
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(crearUsuario()));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(llamada -> llamada.getArgument(0));
        when(correoService.estaConfigurado()).thenReturn(true);

        RecuperarResponse respuesta = conCorreo.solicitarRecuperacion(new RecuperarRequest("gestor@ejemplo.cl"));

        // el código que se envía por correo es el mismo que quedó guardado (con hash) en el usuario
        ArgumentCaptor<String> codigoEnviado = ArgumentCaptor.forClass(String.class);
        verify(correoService).enviarCodigoRecuperacion(eq("gestor@ejemplo.cl"), eq("Gestor demo"),
                codigoEnviado.capture(), eq(CuentaService.MINUTOS_VALIDEZ_CODIGO));
        assertTrue(codigoEnviado.getValue().matches("\\d{6}"));
        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(guardado.capture());
        assertTrue(passwordEncoder.matches(codigoEnviado.getValue(), guardado.getValue().getCodigoRecuperacionHash()));
        // con el modo demostración apagado, la respuesta NO trae el código
        assertNull(respuesta.getCodigoDemo());
        assertEquals(CuentaService.MENSAJE_ENVIADO, respuesta.getMensaje());
    }

    @Test
    void solicitarRecuperacion_conCorreoInexistente_noEnviaNingunCorreo() {
        when(usuarioRepository.findByCorreo("nadie@ejemplo.cl")).thenReturn(Optional.empty());

        cuentaService.solicitarRecuperacion(new RecuperarRequest("nadie@ejemplo.cl"));

        verify(correoService, never()).enviarCodigoRecuperacion(any(), any(), any(), anyInt());
    }

    @Test
    void solicitarRecuperacion_conCorreoInexistente_respondeElMismoMensajeSinCodigoYNoGuarda() {
        when(usuarioRepository.findByCorreo("nadie@ejemplo.cl")).thenReturn(Optional.empty());

        RecuperarResponse respuesta = cuentaService.solicitarRecuperacion(new RecuperarRequest("nadie@ejemplo.cl"));

        assertEquals(CuentaService.MENSAJE_RECUPERACION, respuesta.getMensaje());
        assertNull(respuesta.getCodigoDemo());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void solicitarRecuperacion_conUsuarioDesactivado_noGeneraCodigo() {
        Usuario desactivado = crearUsuario();
        desactivado.setActivo(false);
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(desactivado));

        RecuperarResponse respuesta = cuentaService.solicitarRecuperacion(new RecuperarRequest("gestor@ejemplo.cl"));

        assertNull(respuesta.getCodigoDemo());
        verify(usuarioRepository, never()).save(any());
    }

    // ---------- recuperar clave: paso 2 (usar el código) ----------

    @Test
    void restablecerClave_conCodigoCorrecto_cambiaLaClaveYBorraElCodigo() {
        Usuario usuario = crearUsuarioConCodigo(LocalDateTime.now().plusMinutes(10), 2);
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(usuario));

        cuentaService.restablecerClave(new RestablecerRequest("gestor@ejemplo.cl", "123456", "ClaveNueva2026"));

        verify(usuarioRepository).save(usuario);
        assertTrue(passwordEncoder.matches("ClaveNueva2026", usuario.getClaveHash()));
        assertFalse(passwordEncoder.matches("Gestor2026", usuario.getClaveHash()));
        // el código sirve una sola vez
        assertNull(usuario.getCodigoRecuperacionHash());
        assertNull(usuario.getCodigoExpira());
        assertEquals(0, usuario.getIntentosCodigo());
    }

    @Test
    void restablecerClave_conCodigoIncorrecto_sumaUnIntentoYNoCambiaLaClave() {
        Usuario usuario = crearUsuarioConCodigo(LocalDateTime.now().plusMinutes(10), 0);
        String claveAnterior = usuario.getClaveHash();
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(usuario));

        BadRequestException error = assertThrows(BadRequestException.class,
                () -> cuentaService.restablecerClave(new RestablecerRequest("gestor@ejemplo.cl", "000000", "ClaveNueva2026")));

        assertEquals(CuentaService.CODIGO_INVALIDO, error.getMessage());
        assertEquals(1, usuario.getIntentosCodigo());
        assertEquals(claveAnterior, usuario.getClaveHash());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void restablecerClave_conCodigoVencido_lanzaBadRequestAunqueElCodigoSeaCorrecto() {
        Usuario usuario = crearUsuarioConCodigo(LocalDateTime.now().minusMinutes(1), 0);
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(usuario));

        BadRequestException error = assertThrows(BadRequestException.class,
                () -> cuentaService.restablecerClave(new RestablecerRequest("gestor@ejemplo.cl", "123456", "ClaveNueva2026")));

        assertEquals(CuentaService.CODIGO_INVALIDO, error.getMessage());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void restablecerClave_conElMaximoDeIntentos_lanzaBadRequestAunqueElCodigoSeaCorrecto() {
        Usuario usuario = crearUsuarioConCodigo(LocalDateTime.now().plusMinutes(10), CuentaService.MAX_INTENTOS);
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(usuario));

        assertThrows(BadRequestException.class,
                () -> cuentaService.restablecerClave(new RestablecerRequest("gestor@ejemplo.cl", "123456", "ClaveNueva2026")));

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void restablecerClave_sinHaberPedidoCodigo_lanzaBadRequest() {
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(crearUsuario()));

        assertThrows(BadRequestException.class,
                () -> cuentaService.restablecerClave(new RestablecerRequest("gestor@ejemplo.cl", "123456", "ClaveNueva2026")));

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void restablecerClave_conCorreoInexistente_lanzaElMismoMensaje() {
        when(usuarioRepository.findByCorreo("nadie@ejemplo.cl")).thenReturn(Optional.empty());

        BadRequestException error = assertThrows(BadRequestException.class,
                () -> cuentaService.restablecerClave(new RestablecerRequest("nadie@ejemplo.cl", "123456", "ClaveNueva2026")));

        assertEquals(CuentaService.CODIGO_INVALIDO, error.getMessage());
    }

    // ---------- perfil ----------

    @Test
    void obtenerPerfil_devuelveLosDatosDelUsuarioSinLaClave() {
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(crearUsuario()));

        UsuarioResponse perfil = cuentaService.obtenerPerfil("gestor@ejemplo.cl");

        assertEquals("Gestor demo", perfil.getNombre());
        assertEquals("gestor@ejemplo.cl", perfil.getCorreo());
        assertEquals("GESTOR", perfil.getRol());
    }

    @Test
    void obtenerPerfil_conUsuarioInexistente_lanzaNotFound() {
        when(usuarioRepository.findByCorreo("nadie@ejemplo.cl")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> cuentaService.obtenerPerfil("nadie@ejemplo.cl"));
    }

    @Test
    void actualizarPerfil_soloConNombre_cambiaElNombreYNoTocaLaClave() {
        Usuario usuario = crearUsuario();
        String claveAnterior = usuario.getClaveHash();
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(llamada -> llamada.getArgument(0));

        UsuarioResponse perfil = cuentaService.actualizarPerfil("gestor@ejemplo.cl",
                new PerfilRequest("  Nombre Nuevo ", null, null));

        assertEquals("Nombre Nuevo", perfil.getNombre());
        assertEquals(claveAnterior, usuario.getClaveHash());
    }

    @Test
    void actualizarPerfil_conClaveActualCorrecta_cambiaLaClave() {
        Usuario usuario = crearUsuario();
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(llamada -> llamada.getArgument(0));

        cuentaService.actualizarPerfil("gestor@ejemplo.cl", new PerfilRequest("Gestor demo", "Gestor2026", "ClaveNueva2026"));

        assertTrue(passwordEncoder.matches("ClaveNueva2026", usuario.getClaveHash()));
    }

    @Test
    void actualizarPerfil_conClaveActualIncorrecta_lanzaBadRequestYNoGuarda() {
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(crearUsuario()));

        BadRequestException error = assertThrows(BadRequestException.class,
                () -> cuentaService.actualizarPerfil("gestor@ejemplo.cl",
                        new PerfilRequest("Gestor demo", "claveMala", "ClaveNueva2026")));

        assertEquals("La clave actual no es correcta", error.getMessage());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void actualizarPerfil_conClaveNuevaPeroSinLaActual_lanzaBadRequest() {
        when(usuarioRepository.findByCorreo("gestor@ejemplo.cl")).thenReturn(Optional.of(crearUsuario()));

        assertThrows(BadRequestException.class,
                () -> cuentaService.actualizarPerfil("gestor@ejemplo.cl",
                        new PerfilRequest("Gestor demo", null, "ClaveNueva2026")));

        verify(usuarioRepository, never()).save(any());
    }
}
