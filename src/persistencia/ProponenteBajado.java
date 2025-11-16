package persistencia;

import javax.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "proponentebajado")
public class ProponenteBajado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nickname;

    private String nombre;
    private String apellido;
    private String correo;

    private LocalDate fechaEliminacion;

    // Nueva columna para guardar la contraseña original del usuario
    private String contrasena;

    // Ruta al fichero JSON guardado en disco
    private String backupPath;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String propuestasJson;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String colaboracionesJson;

    public ProponenteBajado() {}

    // --- Getters y Setters ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public LocalDate getFechaEliminacion() { return fechaEliminacion; }
    public void setFechaEliminacion(LocalDate fechaEliminacion) { this.fechaEliminacion = fechaEliminacion; }

    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }

    public String getBackupPath() { return backupPath; }
    public void setBackupPath(String backupPath) { this.backupPath = backupPath; }

    public String getPropuestasJson() { return propuestasJson; }
    public void setPropuestasJson(String propuestasJson) { this.propuestasJson = propuestasJson; }

    public String getColaboracionesJson() { return colaboracionesJson; }
    public void setColaboracionesJson(String colaboracionesJson) { this.colaboracionesJson = colaboracionesJson; }
}
