package cl.corpaliv.admin;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import cl.corpaliv.admin.model.Rol;
import cl.corpaliv.admin.model.RolSistema;
import cl.corpaliv.admin.model.Usuario;
import cl.corpaliv.admin.repository.RolRepository;
import cl.corpaliv.admin.repository.UsuarioRepository;

// DATOS DE EJEMPLO: se cargan al iniciar. Cada rol y cada usuario se crea SOLO si todavía no existe
// (así no se duplican al reiniciar, y si la base de datos ya tenía los roles antiguos se agregan los nuevos).
// EXPLICAR: CommandLineRunner es una interfaz de Spring: su método run() se ejecuta una vez, justo después de arrancar.
// Los usuarios son FICTICIOS (correos @ejemplo.cl). Son solo para probar: en un sistema real habría que cambiar las claves.
//   gestor@ejemplo.cl   / Gestor2026    (rol GESTOR, el mismo gestor de demostración de la app)
//   admin@ejemplo.cl    / Admin2026     (rol ADMIN)
//   analista@ejemplo.cl / Analista2026  (rol ANALISTA: solo lectura)
// El rol COLABORADOR no tiene usuario de ejemplo: se obtiene registrándose desde la app.
@Component
public class DataLoader implements CommandLineRunner {

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public DataLoader(RolRepository rolRepository, UsuarioRepository usuarioRepository,
                      PasswordEncoder passwordEncoder) {
        this.rolRepository = rolRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        // Los 4 roles salen del enum RolSistema (un solo lugar donde están sus nombres y descripciones)
        for (RolSistema rolSistema : RolSistema.values()) {
            crearRolSiNoExiste(rolSistema);
        }

        crearUsuarioSiNoExiste("Gestor de vinculación (demo)", "gestor@ejemplo.cl", "Gestor2026", RolSistema.GESTOR);
        crearUsuarioSiNoExiste("Administrador (demo)", "admin@ejemplo.cl", "Admin2026", RolSistema.ADMIN);
        crearUsuarioSiNoExiste("Analista (demo)", "analista@ejemplo.cl", "Analista2026", RolSistema.ANALISTA);
    }

    private void crearRolSiNoExiste(RolSistema rolSistema) {
        if (rolRepository.findByNombre(rolSistema.name()).isPresent()) {
            return;
        }
        Rol rol = new Rol();
        rol.setNombre(rolSistema.name());
        rol.setDescripcion(rolSistema.getDescripcion());
        rolRepository.save(rol);
    }

    private void crearUsuarioSiNoExiste(String nombre, String correo, String clave, RolSistema rolSistema) {
        if (usuarioRepository.existsByCorreo(correo)) {
            return;
        }
        Rol rol = rolRepository.findByNombre(rolSistema.name()).orElseThrow();
        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setCorreo(correo);
        usuario.setClaveHash(passwordEncoder.encode(clave)); // se guarda el hash, nunca la clave
        usuario.setActivo(true);
        usuario.setRol(rol);
        usuarioRepository.save(usuario);
    }
}
