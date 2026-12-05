package cl.corpaliv.admin.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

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
import cl.corpaliv.admin.model.RolSistema;
import cl.corpaliv.admin.model.Usuario;
import cl.corpaliv.admin.repository.RolRepository;
import cl.corpaliv.admin.repository.UsuarioRepository;

// CUENTA PROPIA: lo que una persona puede hacer con SU cuenta: registrarse, recuperar la clave y ver o modificar su perfil.
// (La administración de OTROS usuarios está en UsuarioService y solo la usa un ADMIN.)
@Service
public class CuentaService {

    // El código de recuperación sirve 15 minutos y se puede escribir mal como máximo 5 veces
    static final int MINUTOS_VALIDEZ_CODIGO = 15;
    static final int MAX_INTENTOS = 5;

    static final String MENSAJE_RECUPERACION =
            "Si el correo está registrado, se generó un código de recuperación de 6 dígitos";
    // Si hay un correo configurado, el código se envía por correo y la respuesta lo dice
    static final String MENSAJE_ENVIADO =
            "Si el correo está registrado, te enviamos un código de recuperación de 6 dígitos";
    static final String CODIGO_INVALIDO = "El código no es válido o ya venció";

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CorreoService correoService;
    private final boolean mostrarCodigo;
    private final SecureRandom azar = new SecureRandom();

    // recuperacion.mostrar-codigo (application.properties): true = modo demostración (la respuesta trae el código).
    // El correo es opcional: si no está configurado, 'correoService' no envía nada.
    public CuentaService(UsuarioRepository usuarioRepository, RolRepository rolRepository,
                         PasswordEncoder passwordEncoder, JwtService jwtService, CorreoService correoService,
                         @Value("${recuperacion.mostrar-codigo:true}") boolean mostrarCodigo) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.correoService = correoService;
        this.mostrarCodigo = mostrarCodigo;
    }

    // ---------- REGISTRO ----------

    // Crea la cuenta y deja a la persona con la sesión iniciada (devuelve lo mismo que el login)
    public LoginResponse registrar(RegistroRequest request) {
        String correo = normalizar(request.getCorreo());
        if (usuarioRepository.existsByCorreo(correo)) {
            throw new BadRequestException("Ya existe un usuario con ese correo");
        }

        // EXPLICAR: el rol NO viene en la petición. Quien se registra SIEMPRE queda como COLABORADOR (el rol de menos permisos)
        Rol rol = rolRepository.findByNombre(RolSistema.COLABORADOR.name())
                .orElseThrow(() -> new IllegalStateException("El rol COLABORADOR no existe en la base de datos"));

        Usuario usuario = new Usuario();
        usuario.setNombre(request.getNombre().trim());
        usuario.setCorreo(correo);
        usuario.setClaveHash(passwordEncoder.encode(request.getClave()));
        usuario.setActivo(true);
        usuario.setRol(rol);
        return sesionDe(usuarioRepository.save(usuario));
    }

    // ---------- RECUPERAR CLAVE (2 pasos) ----------

    // Paso 1: la persona escribe su correo y se genera un código de 6 dígitos que vence en 15 minutos
    public RecuperarResponse solicitarRecuperacion(RecuperarRequest request) {
        String correo = normalizar(request.getCorreo());
        Optional<Usuario> encontrado = usuarioRepository.findByCorreo(correo).filter(Usuario::isActivo);

        String codigoDemo = null;
        if (encontrado.isPresent()) {
            Usuario usuario = encontrado.get();
            String codigo = generarCodigo();
            // El código se guarda con hash, igual que las claves
            usuario.setCodigoRecuperacionHash(passwordEncoder.encode(codigo));
            usuario.setCodigoExpira(LocalDateTime.now().plusMinutes(MINUTOS_VALIDEZ_CODIGO));
            usuario.setIntentosCodigo(0);
            usuarioRepository.save(usuario);
            // Si hay correo configurado se envía el código a la persona (si no, no pasa nada: queda el modo demostración)
            correoService.enviarCodigoRecuperacion(usuario.getCorreo(), usuario.getNombre(), codigo, MINUTOS_VALIDEZ_CODIGO);
            if (mostrarCodigo) {
                codigoDemo = codigo;
            }
        }
        // Misma respuesta exista o no el correo
        String mensaje = correoService.estaConfigurado() ? MENSAJE_ENVIADO : MENSAJE_RECUPERACION;
        return new RecuperarResponse(mensaje, codigoDemo);
    }

    // Paso 2: la persona envía el código y la clave nueva
    public void restablecerClave(RestablecerRequest request) {
        String correo = normalizar(request.getCorreo());
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new BadRequestException(CODIGO_INVALIDO));

        boolean sinCodigo = usuario.getCodigoRecuperacionHash() == null || usuario.getCodigoExpira() == null;
        if (!usuario.isActivo() || sinCodigo
                || LocalDateTime.now().isAfter(usuario.getCodigoExpira())
                || usuario.getIntentosCodigo() >= MAX_INTENTOS) {
            throw new BadRequestException(CODIGO_INVALIDO);
        }

        if (!passwordEncoder.matches(request.getCodigo(), usuario.getCodigoRecuperacionHash())) {
            // Código equivocado: se cuenta el intento (así no se pueden probar los 1.000.000 de códigos)
            usuario.setIntentosCodigo(usuario.getIntentosCodigo() + 1);
            usuarioRepository.save(usuario);
            throw new BadRequestException(CODIGO_INVALIDO);
        }

        usuario.setClaveHash(passwordEncoder.encode(request.getNuevaClave()));
        // El código sirve UNA sola vez: se borra al usarlo
        usuario.setCodigoRecuperacionHash(null);
        usuario.setCodigoExpira(null);
        usuario.setIntentosCodigo(0);
        usuarioRepository.save(usuario);
    }

    // ---------- PERFIL ----------

    public UsuarioResponse obtenerPerfil(String correo) {
        return UsuarioResponse.desde(buscar(correo));
    }

    public UsuarioResponse actualizarPerfil(String correo, PerfilRequest request) {
        Usuario usuario = buscar(correo);

        // Para cambiar la clave hay que demostrar que se conoce la actual
        String nuevaClave = request.getNuevaClave();
        if (nuevaClave != null && !nuevaClave.isBlank()) {
            boolean claveActualCorrecta = request.getClaveActual() != null
                    && passwordEncoder.matches(request.getClaveActual(), usuario.getClaveHash());
            if (!claveActualCorrecta) {
                throw new BadRequestException("La clave actual no es correcta");
            }
            usuario.setClaveHash(passwordEncoder.encode(nuevaClave));
        }

        usuario.setNombre(request.getNombre().trim());
        return UsuarioResponse.desde(usuarioRepository.save(usuario));
    }

    // ---------- Apoyo ----------

    private Usuario buscar(String correo) {
        return usuarioRepository.findByCorreo(normalizar(correo))
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no existe"));
    }

    // 6 dígitos, con ceros a la izquierda si hace falta (por ejemplo 004821)
    private String generarCodigo() {
        return String.format("%06d", azar.nextInt(1_000_000));
    }

    private LoginResponse sesionDe(Usuario usuario) {
        String token = jwtService.generarToken(usuario);
        return new LoginResponse(token, "Bearer", jwtService.segundosDeVida(),
                usuario.getNombre(), usuario.getCorreo(), usuario.getRol().getNombre());
    }

    private String normalizar(String correo) {
        return correo.trim().toLowerCase();
    }
}
