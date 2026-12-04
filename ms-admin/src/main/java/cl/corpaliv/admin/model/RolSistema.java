package cl.corpaliv.admin.model;

// LOS 4 ROLES DEL SISTEMA. Cada uno tiene un nombre (el que va dentro del token JWT) y una descripción.
// EXPLICAR: un enum es una lista fija de valores. Se usa para no escribir "ADMIN", "GESTOR"... a mano en cada archivo
// (si se escribiera mal una letra, el rol no funcionaría y no habría error de compilación).
//   ADMIN       -> todo: administra usuarios, gestiona solicitudes y contenidos
//   GESTOR      -> gestiona solicitudes (cambiar estado, eliminar) y contenidos
//   ANALISTA    -> solo LEE las solicitudes (no puede cambiarlas ni eliminarlas)
//   COLABORADOR -> persona que se registra desde la app: solo ve y edita su propia cuenta
public enum RolSistema {

    ADMIN("Gestiona además los usuarios del sistema"),
    GESTOR("Gestiona solicitudes de colaboración y contenidos"),
    ANALISTA("Consulta las solicitudes en modo solo lectura"),
    COLABORADOR("Persona registrada desde la app: solo administra su propia cuenta");

    private final String descripcion;

    RolSistema(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
