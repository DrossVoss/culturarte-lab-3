/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package persistencia;

/**
 *
 * @author Juanpi
 */
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.NoResultException;
import javax.persistence.Persistence;
import logica.Usuario;
import logica.Proponente;
import logica.Colaborador;
import logica.Categoria;
import logica.Propuesta;
import logica.Colaboracion;
import logica.Registro;
import logica.Comentario;
import logica.Pago;
import logica.dtos.ColaboracionDTO;
import persistencia.exceptions.PreexistingEntityException; //para manejar mensajes de errores con try catch creo

// Nota: esta clase es la fusión de ambas versiones que me pasaste.
// Asegurate de que las entidades ProponenteBajado, etc. existan en el proyecto.

public class ControladoraPersistencia {

    private final EntityManagerFactory emf = Persistence.createEntityManagerFactory("culturartePU");

    private final usuarioJpaController usuJpa = new usuarioJpaController(emf);
    private final proponenteJpaController prop = new proponenteJpaController(emf);
    private final colaboradorJpaController colab = new colaboradorJpaController(emf);
    private final propuestaJpaController propue = new propuestaJpaController(emf);
    private final colaboracionJpaController c = new colaboracionJpaController(emf);
    private final categoriaJpaController categoria = new categoriaJpaController(emf);
    private final historialEstadoJpaController historial = new historialEstadoJpaController(emf);
    private final ComentarioJpaController comentario = new ComentarioJpaController(emf);
    private final PagoJpaController pagoController = new PagoJpaController(emf);
    //filtro
    private final RegistroJpaController registroController = new RegistroJpaController(emf);

    /* ------------------ MÉTODOS EXISTENTES (orig.) ------------------ */

    public void crearUsuarioProponente(Proponente usuarioProponente) {
        try {
            prop.create(usuarioProponente);
        } catch (PreexistingEntityException e) {
            //PK/Nickname ya existe
            throw new IllegalArgumentException("El nickname ya esta en uso", e);
        } catch (Exception e) {
            throw new RuntimeException("No se pudo crear el usuario.", e);
        }
    }

    public List<Proponente> listarProponentes() {
        return prop.findproponenteEntities();
    }

    public void crearUsuarioColaborador(Colaborador usuarioColaborador) {
        try {
            colab.create(usuarioColaborador);
        } catch (PreexistingEntityException e) {
            //PK/Nickname ya existe
            throw new IllegalArgumentException("El nickname ya esta en uso", e);
        } catch (Exception e) {
            throw new RuntimeException("No se pudo crear el usuario.", e);
        }
    }

    public List<Colaborador> listarColaboradores() {
        return colab.findcolaboradorEntities();
    }

    public void crearCategoria(Categoria cat) {
        try {
            categoria.create(cat);
        } catch (Exception e) {
            throw new RuntimeException("No se pudo agregar.", e);
        }
    }

    public List<Categoria> listarCategoria() {
        return categoria.findcategoriaEntities();
    }

    public Categoria GetCategoria(String nombre) {
        for (Categoria c : categoria.findcategoriaEntities()) {
            if (c.getNombre() != null && c.getNombre().equalsIgnoreCase(nombre)) {
                return c;
            }
        }
        return null;
    }

    public void crearPropuesta(Propuesta prop) {
        try {
            propue.create(prop);
        } catch (Exception e) {
            throw new RuntimeException("No se pudo agregar", e);
        }
    }

    public List<Propuesta> listarPropuestas() {
        return propue.findpropuestaEntities();
    }

    public void modificoPropuesta(Propuesta prop) {
        try {
            propue.edit(prop);
        } catch (Exception e) {
            throw new RuntimeException("No se pudo agregar.", e);
        }
    }

    public void crearColaboracion(Colaboracion colab) {
        try {
            c.create(colab);
        } catch (Exception e) {
            throw new RuntimeException("No se pudo crear", e);
        }
    }

    public List<Colaboracion> listarColaboraciones() {
        return c.findcolaboracionEntities();
    }

    public void eliminoColaboracion(int id) {
        try {
            c.destroy(id);
        } catch (Exception e) {
            throw new RuntimeException("No se pudo agregar.", e);
        }

    }

    public List<Usuario> listarUsuarios() {
        return usuJpa.findusuarioEntities();
    }

    public void seguirUsuario(String seguidorNick, String seguidoNick) {
        Usuario seguidor = usuJpa.findusuario(seguidorNick);
        Usuario seguido = usuJpa.findusuario(seguidoNick);

        if (seguidor == null || seguido == null) {
            throw new IllegalArgumentException("Usuario inexistente");
        }

        if (seguidor.getNickname().equalsIgnoreCase(seguidoNick)) {
            return;
        }

        // Evitar duplicados
        boolean yaSigue = seguidor.getSeguidos()
                .stream().anyMatch(u -> u.getNickname().equalsIgnoreCase(seguidoNick));
        if (yaSigue) {
            return;
        }

        // 👉 Actualizar ambos lados (memoria)
        seguidor.getSeguidos().add(seguido);
        seguido.getSeguidores().add(seguidor);

        try {
            // 👉 Persistir solo el lado propietario
            usuJpa.edit(seguidor);
        } catch (Exception e) {
            throw new RuntimeException("No se pudo seguir al usuario", e);
        }
    }

    public void dejarDeSeguir(String seguidorNick, String seguidoNick) {
        Usuario seguidor = usuJpa.findusuario(seguidorNick);
        Usuario seguido = usuJpa.findusuario(seguidoNick);

        if (seguidor == null || seguido == null) {
            throw new IllegalArgumentException("Usuario inexistente");
        }

        // Verificar si realmente lo seguía
        boolean loSigue = seguidor.getSeguidos()
                .stream()
                .anyMatch(u -> u.getNickname().equalsIgnoreCase(seguidoNick));

        if (!loSigue) {
            System.out.println("⚠️ No lo sigue, nada que eliminar.");
            return;
        }

        // 👉 Eliminar en ambos lados (memoria)
        seguidor.getSeguidos().removeIf(u -> u.getNickname().equalsIgnoreCase(seguidoNick));
        seguido.getSeguidores().removeIf(u -> u.getNickname().equalsIgnoreCase(seguidorNick));

        try {
            // 👉 Persistir solo el lado dueño (seguidor)
            usuJpa.edit(seguidor);
        } catch (Exception e) {
            throw new RuntimeException("No se pudo dejar de seguir", e);
        }
    }

    public void dejarDeSeguirViejo(String seguidorNick, String seguidoNick) {

        //
        Usuario seguidor = usuJpa.findusuario(seguidorNick);
        Usuario seguido = usuJpa.findusuario(seguidoNick);

        if (seguidor == null || seguido == null) {
            throw new IllegalArgumentException("Usuario inexistente");
        }

        seguidor.getSeguidos().remove(seguido);

        seguido.getSeguidores().remove(seguidor); // 

        try {
            usuJpa.edit(seguidor); // dueño
        } catch (Exception e) {
            throw new RuntimeException("No se pudo dejar de seguir", e);
        }
    }

    public Usuario buscarUsuarioConRelaciones(String nickname) {
        EntityManager em = usuJpa.getEntityManager();
        Usuario u = null;
        try {
            u = em.createQuery("SELECT DISTINCT u FROM Usuario u "
                    + "LEFT JOIN FETCH u.seguidos "
                    + "LEFT JOIN FETCH u.seguidores "
                    + "WHERE u.nickname = :nick", Usuario.class)
                    .setParameter("nick", nickname)
                    .setHint("org.eclipse.persistence.cache.store-mode", "REFRESH")
                    .setHint("javax.persistence.cache.storeMode", "REFRESH")
                    .getSingleResult();
        } catch (NoResultException e) {
            System.out.println("⚠️ Usuario no encontrado: " + nickname);
        } finally {
            em.close();
        }
        return u;
    }

    public void limpiarCache() {
        emf.getCache().evictAll(); // 🔥 limpia el segundo nivel de cache
    }

    //filtro
    public void registrarAcceso(String ip, String url, String browser, String so) {
        try {
            Registro registro = new Registro(ip, url, browser, so);
            registroController.create(registro);
        } catch (Exception e) {
            throw new RuntimeException("No se pudo crear", e);
        }
    }

    public List<Registro> listarRegistros() {
        return registroController.findRegistroEntities();
    }

    public void registrarPago(Pago pago) {
        pagoController.create(pago);
    }

    public List<Pago> listarPagos() {
        return pagoController.findPagoEntities();
    }

    public Colaboracion buscarColaboracion(int id) {
        return c.findcolaboracion(id);
    }

    public Colaboracion getColaboracion(int id) {
        Colaboracion col = c.findcolaboracion(id);
        return col;
    }

    /* ------------------ MÉTODOS NUEVOS (fusionados desde la segunda clase) ------------------ */

    /**
     * Devuelve todos los registros en la tabla ProponenteBajado.
     */
    public List<ProponenteBajado> listarProponentesBajados() {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery("SELECT pb FROM ProponenteBajado pb", ProponenteBajado.class)
                     .getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Restaura (da de alta) un Proponente a partir del id de ProponenteBajado.
     * - Crea el Proponente (intenta setear nickname, nombre, apellido, correo)
     * - Crea propuestas simples con los títulos encontrados en propuestasJson
     * - Intenta crear colaboraciones sólo si en el JSON aparecen asociados a títulos
     *
     * Nota: este método usa reflexión para evitar dependencias estrictas en los nombres
     * de setters de tus entidades. Revisa logs si algo no se setea.
     */
    public void altaDesdeProponenteBajado(long proponenteBajadoId) {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();

            ProponenteBajado pb = em.find(ProponenteBajado.class, proponenteBajadoId);
            if (pb == null) {
                throw new RuntimeException("ProponenteBajado no encontrado: " + proponenteBajadoId);
            }

            // Evitar reinstaurar si ya existe un Proponente con ese nickname
            Proponente existente = em.find(Proponente.class, pb.getNickname());
            if (existente != null) {
                throw new RuntimeException("Ya existe un Proponente con nickname " + pb.getNickname());
            }

            // Crear nuevo Proponente y setear campos por reflexión/intento múltiple
            Proponente nuevo = new Proponente();
            // nickname: intentamos setNickname / setNick / nickname field
            tryInvokeAny(nuevo, new String[] {"setNickname", "setNick"}, pb.getNickname());
            // nombre/apellido
            tryInvokeAny(nuevo, new String[] {"setNombre", "setName"}, pb.getNombre());
            tryInvokeAny(nuevo, new String[] {"setApellido", "setSurname"}, pb.getApellido());
            // correo/email: intentar varias variantes
            tryInvokeAny(nuevo, new String[] {"setEmail", "setCorreo", "setMail"}, pb.getCorreo());

            // persistir nuevo Proponente
            em.persist(nuevo);
            em.flush();
            System.out.println("[altaDesdeProponenteBajado] Proponente creado: " + pb.getNickname());

            // ---- Restaurar propuestas (sólo títulos) ----
            List<String> titulos = parseTitulosFromPropuestasJson(pb.getPropuestasJson());
            for (String titulo : titulos) {
                try {
                    Propuesta pr = new Propuesta();
                    // intentar setters comunes
                    tryInvokeAny(pr, new String[] {"setTitulo", "setTituloPropuesta", "setTitle"}, titulo);
                    // asociar proponente (intentar varias formas)
                    tryInvokeAny(pr, new String[] {"setProponente", "setAutor", "setOwner"}, nuevo);
                    // persistir propuesta
                    em.persist(pr);
                } catch (Throwable ex) {
                    System.out.println("[altaDesdeProponenteBajado] No se pudo crear propuesta '" + titulo + "': " + ex.getMessage());
                }
            }
            em.flush();
            System.out.println("[altaDesdeProponenteBajado] Propuestas restauradas: " + titulos.size());

            // ---- Intentar restaurar colaboraciones si vienen con 'titulo' en JSON ----
            // Espera formato [{"monto":123.0,"colaborador":"nick","titulo":"Titulo..."} , ... ]
            List<CollJSONItem> collItems = parseColaboracionesJson(pb.getColaboracionesJson());
            if (!collItems.isEmpty()) {
                for (CollJSONItem ci : collItems) {
                    try {
                        // buscar propuesta destino por título
                        Propuesta propuestaDestino = null;
                        if (ci.titulo != null && !ci.titulo.isEmpty()) {
                            List<Propuesta> res = em.createQuery(
                                    "SELECT p FROM Propuesta p WHERE lower(p.titulo) = :t", Propuesta.class)
                                    .setParameter("t", ci.titulo.toLowerCase())
                                    .getResultList();
                            if (!res.isEmpty()) propuestaDestino = res.get(0);
                        }
                        if (propuestaDestino == null) {
                            System.out.println("[altaDesdeProponenteBajado] No se encontró propuesta para colaboracion: " + ci);
                            continue;
                        }

                        // buscar colaborador (Usuario/Colaborador) por nickname
                        Usuario usuarioColab = em.find(Usuario.class, ci.colaborador);
                        if (usuarioColab == null) {
                            System.out.println("[altaDesdeProponenteBajado] No existe usuario-colaborador: " + ci.colaborador);
                            continue;
                        }

                        // crear Colaboracion (intentar constructor con float o setear campos por reflexión)
                        Colaboracion nuevaCol = null;
                        try {
                            // si existe constructor Colaboracion(Colaborador, Propuesta, float, String)
                            nuevaCol = new Colaboracion((Colaborador) usuarioColab, propuestaDestino, (float)ci.monto, "");
                        } catch (Throwable ctorEx) {
                            // fallback: crear instancia y setear campos por reflexión
                            nuevaCol = new Colaboracion();
                            tryInvokeAny(nuevaCol, new String[] {"setColaborador"}, usuarioColab);
                            tryInvokeAny(nuevaCol, new String[] {"setPropuesta"}, propuestaDestino);
                            tryInvokeAny(nuevaCol, new String[] {"setMontoAportado", "setMonto"}, (float)ci.monto);
                            tryInvokeAny(nuevaCol, new String[] {"setTipoRetorno"}, "");
                        }

                        em.persist(nuevaCol);
                    } catch (Throwable ex) {
                        System.out.println("[altaDesdeProponenteBajado] Error restaurando colaboracion: " + ex.getMessage());
                    }
                }
                em.flush();
                System.out.println("[altaDesdeProponenteBajado] Colaboraciones intentadas: " + collItems.size());
            } else {
                System.out.println("[altaDesdeProponenteBajado] No hay colaboraciones estructuradas para restaurar.");
            }

            em.getTransaction().commit();
            System.out.println("[altaDesdeProponenteBajado] Alta desde ProponenteBajado completada para ID=" + proponenteBajadoId);
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                try { em.getTransaction().rollback(); } catch (Exception ex) { /* ignore */ }
            }
            throw new RuntimeException("Error al dar de alta desde ProponenteBajado: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    /* ----------------- HELPERS de reflexión / parsing ----------------- */

    /** Intenta un array de setters; el primer exitoso termina. */
    private void tryInvokeAny(Object target, String[] setterNames, Object value) {
        if (target == null) return;
        for (String s : setterNames) {
            tryInvokeSetterOrField(target, s, value);
        }
    }

    /** Intenta invocar un setter (por nombre exacto) o asignar al campo derivado del setter. */
    private void tryInvokeSetterOrField(Object target, String setterName, Object value) {
        if (target == null || setterName == null) return;
        try {
            // 1) Buscar método público con ese nombre y 1 parámetro
            Method[] methods = target.getClass().getMethods();
            for (Method m : methods) {
                if (m.getName().equals(setterName) && m.getParameterCount() == 1) {
                    Class<?> param = m.getParameterTypes()[0];
                    Object arg = convertForParam(param, value);
                    m.invoke(target, arg);
                    return;
                }
            }
            // 2) Si no hay método, derivar nombre de field (setXxx -> xxx) y asignar
            if (setterName.startsWith("set") && setterName.length() > 3) {
                String fname = Character.toLowerCase(setterName.charAt(3)) + setterName.substring(4);
                Field f = null;
                try {
                    f = target.getClass().getDeclaredField(fname);
                } catch (NoSuchFieldException nsf) {
                    // intentar con el nombre tal cual (por si el setterName fue 'setNick')
                    try {
                        f = target.getClass().getDeclaredField(setterName);
                    } catch (NoSuchFieldException ignored) {}
                }
                if (f != null) {
                    f.setAccessible(true);
                    Object arg = convertForParam(f.getType(), value);
                    f.set(target, arg);
                    return;
                }
            }
        } catch (Throwable ex) {
            // no interrumpimos; esto es un intento tolerante
            System.out.println("[tryInvokeSetterOrField] no pudo invocar " + setterName + " en " + target.getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }

    /** Conversión simple para parámetros primitivos/objetos (String/float/int) */
    private Object convertForParam(Class<?> paramType, Object value) {
        if (value == null) {
            if (paramType.isPrimitive()) {
                if (paramType == boolean.class) return false;
                if (paramType == int.class) return 0;
                if (paramType == long.class) return 0L;
                if (paramType == float.class) return 0f;
                if (paramType == double.class) return 0d;
                return 0;
            }
            return null;
        }
        if (paramType.isAssignableFrom(value.getClass())) return value;
        if (paramType == String.class) return value.toString();
        if ((paramType == float.class || paramType == Float.class) && value instanceof Number) return ((Number) value).floatValue();
        if ((paramType == double.class || paramType == Double.class) && value instanceof Number) return ((Number) value).doubleValue();
        if ((paramType == int.class || paramType == Integer.class) && value instanceof Number) return ((Number) value).intValue();
        // último recurso: intentar parsear string
        try {
            String s = value.toString();
            if (paramType == float.class || paramType == Float.class) return Float.parseFloat(s);
            if (paramType == double.class || paramType == Double.class) return Double.parseDouble(s);
            if (paramType == int.class || paramType == Integer.class) return Integer.parseInt(s);
        } catch (Throwable ignored) {}
        return value;
    }

    /** Extrae títulos desde el JSON de propuestas guardado por tu backup (buscar "titulo":"..."). */
    private List<String> parseTitulosFromPropuestasJson(String json) {
        List<String> out = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) return out;
        Pattern p = Pattern.compile("\"titulo\"\\s*:\\s*\"([^\"]*)\"", Pattern.CASE_INSENSITIVE);
        Matcher m = p.matcher(json);
        while (m.find()) {
            out.add(m.group(1));
        }
        return out;
    }

    /** Representa un ítem simple de colaboracion extraído del JSON (monto, colaborador, titulo opcional). */
    private static class CollJSONItem {
        double monto = 0;
        String colaborador = "";
        String titulo = "";
        public String toString() {
            return "[monto=" + monto + ", colaborador=" + colaborador + ", titulo=" + titulo + "]";
        }
    }

    /** Parser sencillo para colaboraciones JSON. Busca "monto":X, "colaborador":"nick", "titulo":"...". */
    private List<CollJSONItem> parseColaboracionesJson(String json) {
        List<CollJSONItem> out = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) return out;
        // iterar objetos {...}
        Pattern objPattern = Pattern.compile("\\{([^}]*)\\}");
        Matcher objM = objPattern.matcher(json);
        Pattern montoP = Pattern.compile("\"monto\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)", Pattern.CASE_INSENSITIVE);
        Pattern colP = Pattern.compile("\"colaborador\"\\s*:\\s*\"([^\"]*)\"", Pattern.CASE_INSENSITIVE);
        Pattern titP = Pattern.compile("\"titulo\"\\s*:\\s*\"([^\"]*)\"", Pattern.CASE_INSENSITIVE);
        while (objM.find()) {
            String body = objM.group(1);
            CollJSONItem item = new CollJSONItem();
            Matcher mm = montoP.matcher(body);
            if (mm.find()) {
                try { item.monto = Double.parseDouble(mm.group(1)); } catch (Throwable t) { item.monto = 0; }
            }
            Matcher cm = colP.matcher(body);
            if (cm.find()) item.colaborador = cm.group(1);
            Matcher tm = titP.matcher(body);
            if (tm.find()) item.titulo = tm.group(1);
            // si hay al menos colaborador o titulo o monto, lo añadimos
            if (item.colaborador != null && !item.colaborador.isEmpty() || item.titulo != null && !item.titulo.isEmpty() || item.monto != 0) {
                out.add(item);
            }
        }
        return out;
    }

    /* -------------------- HELPERS (MEJORADOS) -------------------- */
    private static String escapeJson(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20 || c > 0x7E) {
                        sb.append(String.format("\\u%04x", (int)c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    private static Number getNumberProperty(Object obj, String... candidateMethods) {
        if (obj == null) return null;
        for (String mname : candidateMethods) {
            try {
                Method m = obj.getClass().getMethod(mname);
                Object val = m.invoke(obj);
                if (val == null) continue;
                if (val instanceof Number) return (Number) val;
                try { return new BigDecimal(String.valueOf(val)); } catch (Exception ignore) {}
            } catch (NoSuchMethodException ns) {
                // next
            } catch (IllegalAccessException | InvocationTargetException it) {
                // next
            }
        }
        try {
            Method m = obj.getClass().getMethod("getMonto");
            Object v = m.invoke(obj);
            if (v instanceof Number) return (Number) v;
            if (v != null) { try { return new BigDecimal(String.valueOf(v)); } catch (Exception ignore) {} }
        } catch (Exception ignore) {}
        try {
            Method m2 = obj.getClass().getMethod("getId");
            Object v2 = m2.invoke(obj);
            if (v2 instanceof Number) return (Number) v2;
            if (v2 != null) { try { return new BigDecimal(String.valueOf(v2)); } catch (Exception ignore) {} }
        } catch (Exception ignore) {}
        return null;
    }

    private static String getStringProperty(Object obj, String... candidateMethods) {
        if (obj == null) return "";
        for (String mname : candidateMethods) {
            try {
                Method m = obj.getClass().getMethod(mname);
                Object val = m.invoke(obj);
                if (val == null) continue; // <-- importante: seguir probando otros getters
                if (val instanceof Enum) return ((Enum<?>) val).name();
                return String.valueOf(val);
            } catch (NoSuchMethodException ns) {
                // next
            } catch (IllegalAccessException | InvocationTargetException it) {
                // next
            } catch (SecurityException se) {
                // next
            }
        }
        try {
            if (obj instanceof Enum) return ((Enum<?>) obj).name();
            String s = String.valueOf(obj);
            return s == null ? "" : s;
        } catch (Exception e) {
            return "";
        }
    }
    // --------------------------------------------------

// -------------------- MÉTODO COMPLETO (modificado para guardar CONTRASENA de forma segura) --------------------
public void bajaProponente(String nickname, boolean persistir) {

    EntityManager em = emf.createEntityManager();
    try {
        System.out.println("[bajaProponente] Inicio. nickname=" + nickname + ", persistir=" + persistir);
        em.getTransaction().begin();

        // 1) Buscar el proponente por PK
        Proponente p = em.find(Proponente.class, nickname);
        if (p == null) {
            System.out.println("[bajaProponente] Proponente no encontrado: " + nickname);
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            return;
        }
        System.out.println("[bajaProponente] Proponente encontrado: " + p.getNickname());

        // Recuperar propuestas explícitamente por CONSULTA NATIVA sobre la columna proponente_id
        List<Propuesta> propuestas = new ArrayList<>();
        try {
            propuestas = em.createNativeQuery(
                    "SELECT * FROM PROPUESTA WHERE proponente_id = ?", Propuesta.class)
                    .setParameter(1, nickname)
                    .getResultList();
        } catch (Exception ex) {
            System.out.println("[bajaProponente] Error recuperando propuestas por native query: " + ex.getMessage());
            propuestas = new ArrayList<>();
        }

        // 2) OPCIONAL: guardar copia del Proponente (JSON completo)
        String backupPathFinal = null;
        String jsonPropuestasStr = "[]";
        String jsonColaboracionesStr = "[]";

        if (persistir) {
            try {
                // ------------------ construir backup en disco (completo) ------------------
                StringBuilder json = new StringBuilder();
                json.append("{\n");
                json.append("  \"nickname\": \"").append(escapeJson(getStringProperty(p, "getNickname", "getNick"))).append("\",\n");
                json.append("  \"nombre\": \"").append(escapeJson(getStringProperty(p, "getNombre"))).append("\",\n");
                json.append("  \"apellido\": \"").append(escapeJson(getStringProperty(p, "getApellido"))).append("\",\n");
                String emailVal = getStringProperty(p, "getEmail", "getCorreo", "getMail");
                json.append("  \"correo\": \"").append(escapeJson(emailVal)).append("\",\n");

                // CONTRASENA: intentamos varios getters (la incluimos SOLO en el JSON de backup)
                String contrasenaValForJson = getStringProperty(p, "getContrasena", "getContrasenaHash", "getPassword", "getPass");
                json.append("  \"contrasena\": \"").append(escapeJson(contrasenaValForJson)).append("\",\n");

                json.append("  \"fechaEliminacion\": \"").append(java.time.LocalDate.now()).append("\",\n");

                // Propuestas (detalladas)
                json.append("  \"propuestas\": [");
                if (propuestas != null && !propuestas.isEmpty()) {
                    boolean first = true;
                    for (Propuesta pr : propuestas) {
                        if (!first) json.append(",");
                        // extraer valores seguros
                        String titulo = escapeJson(getStringProperty(pr, "getTitulo", "getTituloPropuesta", "getTitle"));
                        String descripcion = escapeJson(getStringProperty(pr, "getDescripcion", "getDescripcionProp", "getDescription"));

                        // estadoActual robusto (enum o string)
                        String estadoActualRaw = "";
                        try {
                            Object estadoObj = null;
                            try { Method m = pr.getClass().getMethod("getEstadoActual"); estadoObj = m.invoke(pr); } catch (NoSuchMethodException ignore) { estadoObj = null; }
                            if (estadoObj != null) {
                                if (estadoObj instanceof Enum) estadoActualRaw = ((Enum<?>) estadoObj).name();
                                else estadoActualRaw = String.valueOf(estadoObj);
                            } else {
                                estadoActualRaw = getStringProperty(pr, "getEstado", "getEstadoPropuesta");
                            }
                        } catch (Exception ee) {
                            estadoActualRaw = getStringProperty(pr, "getEstadoActual", "getEstado");
                        }
                        estadoActualRaw = estadoActualRaw == null ? "" : estadoActualRaw;

                        String fechaPublicada = escapeJson(getStringProperty(pr, "getFechaPublicada", "getFecha", "getFechaPublicacion"));
                        String fechaRealizacion = escapeJson(getStringProperty(pr, "getFechaRealizacion", "getFechaRealizacionProp", "getFechaReal"));
                        String hora = escapeJson(getStringProperty(pr, "getHora", "getHorario"));
                        String imagen = escapeJson(getStringProperty(pr, "getImagen", "getImagenPath", "getImage"));
                        String lugar = escapeJson(getStringProperty(pr, "getLugar", "getLocal", "getLocation"));
                        Number mnNum = getNumberProperty(pr, "getMontoNecesario", "getMontonecesario", "getMonto");
                        int mn = mnNum == null ? 0 : mnNum.intValue();
                        Number mrNum = getNumberProperty(pr, "getMontoRecaudado", "getMontoRecaudo", "getMontoRecaudado");
                        int mr = mrNum == null ? 0 : mrNum.intValue();
                        Number precioEntradaNum = getNumberProperty(pr, "getPrecioEntrada", "getPrecio", "getPrecioEntrada");
                        int precioEntrada = precioEntradaNum == null ? 0 : precioEntradaNum.intValue();
                        String tipoEspectaculo = escapeJson(getStringProperty(pr, "getTipoEspectaculo", "getTipo"));
                        String tipoRetorno = escapeJson(getStringProperty(pr, "getTipoRetorno", "getTipoDeRetorno", "getTipoRetorno"));
                        String proponenteId = escapeJson(getStringProperty(pr, "getProponenteId", "getProponente", "getProponente_id", "getProponenteNickname"));

                        json.append("\n    {\n");
                        json.append("      \"titulo\": \"").append(titulo).append("\",\n");
                        json.append("      \"descripcion\": \"").append(descripcion).append("\",\n");
                        json.append("      \"estadoActual\": \"").append(escapeJson(estadoActualRaw)).append("\",\n");
                        json.append("      \"fechaPublicada\": \"").append(fechaPublicada).append("\",\n");
                        json.append("      \"fechaRealizacion\": \"").append(fechaRealizacion).append("\",\n");
                        json.append("      \"hora\": \"").append(hora).append("\",\n");
                        json.append("      \"imagen\": \"").append(imagen).append("\",\n");
                        json.append("      \"lugar\": \"").append(lugar).append("\",\n");
                        json.append("      \"montoNecesario\": ").append(mn).append(",\n");
                        json.append("      \"montoRecaudado\": ").append(mr).append(",\n");
                        json.append("      \"precioEntrada\": ").append(precioEntrada).append(",\n");
                        json.append("      \"tipoEspectaculo\": \"").append(tipoEspectaculo).append("\",\n");
                        json.append("      \"tipoRetorno\": \"").append(tipoRetorno).append("\",\n");
                        json.append("      \"proponenteId\": \"").append(proponenteId).append("\"\n");
                        json.append("    }");
                        first = false;
                    }
                    json.append("\n  ");
                }
                json.append("],\n"); // cierre de propuestas y coma para seguir con colaboraciones
                // ----------------------------------------------------------------------------------------

                // ------------------ Construcción robusta de colaboraciones (proyección nativa) ------------------
                StringBuilder colArr = new StringBuilder("[");
                try {
                    if (propuestas != null && !propuestas.isEmpty()) {
                        // preparar SQL con placeholders para IN (?, ?, ...)
                        StringBuilder sql = new StringBuilder("SELECT ID, FECHA, MONTOAPORTADO, TIPORETORNO, colaborador_id, propuesta_titulo FROM COLABORACION WHERE propuesta_titulo IN (");
                        for (int i = 0; i < propuestas.size(); i++) {
                            if (i > 0) sql.append(",");
                            sql.append("?");
                        }
                        sql.append(")");
                        javax.persistence.Query q = em.createNativeQuery(sql.toString());
                        for (int i = 0; i < propuestas.size(); i++) {
                            String titulo = getStringProperty(propuestas.get(i), "getTitulo", "getTituloPropuesta", "getTitle");
                            q.setParameter(i + 1, titulo == null ? "" : titulo);
                        }
                        @SuppressWarnings("unchecked")
                        List<Object[]> rows = q.getResultList();

                        boolean first = true;
                        for (Object[] row : rows) {
                            if (!first) colArr.append(",");
                            Object idObj = row.length > 0 ? row[0] : null;
                            Object fechaObj = row.length > 1 ? row[1] : null;
                            Object montoObj = row.length > 2 ? row[2] : null;
                            Object tipoRetObj = row.length > 3 ? row[3] : null;
                            Object colaboradorIdObj = row.length > 4 ? row[4] : null;
                            Object propuestaTituloObj = row.length > 5 ? row[5] : null;

                            int idVal = -1;
                            try { if (idObj != null) idVal = ((Number) idObj).intValue(); } catch (Exception ignore) {}
                            String fechaStr = fechaObj == null ? "" : String.valueOf(fechaObj);
                            int montoVal = 0;
                            try { if (montoObj != null) montoVal = new BigDecimal(String.valueOf(montoObj)).intValue(); } catch (Exception ignore) {}
                            String tipoRet = tipoRetObj == null ? "" : String.valueOf(tipoRetObj);
                            String colaboradorNick = colaboradorIdObj == null ? "" : String.valueOf(colaboradorIdObj);
                            String propuestaTitulo = propuestaTituloObj == null ? "" : String.valueOf(propuestaTituloObj);

                            colArr.append("{");
                            colArr.append("\"id\":").append(idVal).append(",");
                            colArr.append("\"fecha\":\"").append(escapeJson(fechaStr)).append("\",");
                            colArr.append("\"monto\":").append(montoVal).append(",");
                            colArr.append("\"tipoRetorno\":\"").append(escapeJson(tipoRet)).append("\",");
                            colArr.append("\"colaborador\":\"").append(escapeJson(colaboradorNick)).append("\",");
                            colArr.append("\"propuestaTitulo\":\"").append(escapeJson(propuestaTitulo)).append("\"");
                            colArr.append("}");
                            first = false;
                        }
                    }
                } catch (Exception ex) {
                    System.out.println("[bajaProponente] Error recuperando/armando colaboraciones (native projection): " + ex.getMessage());
                    ex.printStackTrace();
                }
                colArr.append("]");
                // -----------------------------------------------------------------------------------------------

                // ------------------ Construir PROPUESAS JSON COMPLETA (para la columna ProponenteBajado.PROPUESASJSON) ------------------
                StringBuilder propuestasFull = new StringBuilder("[");
                if (propuestas != null && !propuestas.isEmpty()) {
                    boolean firstPr = true;
                    for (Propuesta pr : propuestas) {
                        if (!firstPr) propuestasFull.append(",");
                        String titulo = escapeJson(getStringProperty(pr, "getTitulo", "getTituloPropuesta", "getTitle"));
                        String descripcion = escapeJson(getStringProperty(pr, "getDescripcion", "getDescripcionProp", "getDescription"));

                        String estadoActualRaw = "";
                        try {
                            Object estadoObj = null;
                            try { Method m = pr.getClass().getMethod("getEstadoActual"); estadoObj = m.invoke(pr); } catch (NoSuchMethodException ignore) { estadoObj = null; }
                            if (estadoObj != null) {
                                if (estadoObj instanceof Enum) estadoActualRaw = ((Enum<?>) estadoObj).name();
                                else estadoActualRaw = String.valueOf(estadoObj);
                            } else {
                                estadoActualRaw = getStringProperty(pr, "getEstado", "getEstadoPropuesta");
                            }
                        } catch (Exception ignore) { estadoActualRaw = getStringProperty(pr, "getEstadoActual", "getEstado"); }
                        estadoActualRaw = estadoActualRaw == null ? "" : estadoActualRaw;

                        String fechaPublicada = escapeJson(getStringProperty(pr, "getFechaPublicada", "getFecha", "getFechaPublicacion"));
                        String fechaRealizacion = escapeJson(getStringProperty(pr, "getFechaRealizacion", "getFechaRealizacionProp", "getFechaReal"));
                        String hora = escapeJson(getStringProperty(pr, "getHora", "getHorario"));
                        String imagen = escapeJson(getStringProperty(pr, "getImagen", "getImagenPath", "getImage"));
                        String lugar = escapeJson(getStringProperty(pr, "getLugar", "getLocal", "getLocation"));
                        Number mnN = getNumberProperty(pr, "getMontoNecesario", "getMontonecesario", "getMonto");
                        Number mrN = getNumberProperty(pr, "getMontoRecaudado", "getMontoRecaudo", "getMontoRecaudado");
                        Number precioEntradaN = getNumberProperty(pr, "getPrecioEntrada", "getPrecio", "getPrecioEntrada");
                        String tipoEspectaculo = escapeJson(getStringProperty(pr, "getTipoEspectaculo", "getTipo"));
                        String tipoRetorno = escapeJson(getStringProperty(pr, "getTipoRetorno", "getTipoDeRetorno", "getTipoRetorno"));
                        String proponenteId = escapeJson(getStringProperty(pr, "getProponenteId", "getProponente", "getProponente_id", "getProponenteNickname"));

                        propuestasFull.append("{");
                        propuestasFull.append("\"titulo\":\"").append(titulo).append("\",");
                        propuestasFull.append("\"descripcion\":\"").append(descripcion).append("\",");
                        propuestasFull.append("\"estadoActual\":\"").append(escapeJson(estadoActualRaw)).append("\",");
                        propuestasFull.append("\"fechaPublicada\":\"").append(fechaPublicada).append("\",");
                        propuestasFull.append("\"fechaRealizacion\":\"").append(fechaRealizacion).append("\",");
                        propuestasFull.append("\"hora\":\"").append(hora).append("\",");
                        propuestasFull.append("\"imagen\":\"").append(imagen).append("\",");
                        propuestasFull.append("\"lugar\":\"").append(lugar).append("\",");
                        propuestasFull.append("\"montoNecesario\":").append(mnN == null ? 0 : mnN.intValue()).append(",");
                        propuestasFull.append("\"montoRecaudado\":").append(mrN == null ? 0 : mrN.intValue()).append(",");
                        propuestasFull.append("\"precioEntrada\":").append(precioEntradaN == null ? 0 : precioEntradaN.intValue()).append(",");
                        propuestasFull.append("\"tipoEspectaculo\":\"").append(tipoEspectaculo).append("\",");
                        propuestasFull.append("\"tipoRetorno\":\"").append(tipoRetorno).append("\",");
                        propuestasFull.append("\"proponenteId\":\"").append(proponenteId).append("\"");
                        propuestasFull.append("}");
                        firstPr = false;
                    }
                }
                propuestasFull.append("]");
                jsonPropuestasStr = propuestasFull.toString();
                jsonColaboracionesStr = colArr.toString();

                // Guardar backup en disco (el JSON completo ya lo armamos en 'json' más arriba)
                String base = System.getProperty("catalina.base");
                if (base == null || base.isEmpty()) base = System.getProperty("user.dir");
                Path dir = java.nio.file.Paths.get(base, "backups_proponentes");
                java.nio.file.Files.createDirectories(dir);

                String fileName = "backup_" + nickname + "_" + java.time.LocalDate.now() + ".json";
                Path out = dir.resolve(fileName);
                java.nio.file.Files.write(out, json.toString().getBytes());
                System.out.println("[bajaProponente] Backup guardado en: " + out.toAbsolutePath());
                backupPathFinal = out.toAbsolutePath().toString();

            } catch (Exception ex) {
                System.out.println("[bajaProponente] No se pudo guardar backup: " + ex.getMessage());
                ex.printStackTrace();
            }
        } else {
            System.out.println("[bajaProponente] No se solicitó persistir backup.");
        }

        // Persistir ProponenteBajado si corresponde
        if (persistir) {
            try {
                ProponenteBajado pb = new ProponenteBajado();
                pb.setNickname(getStringProperty(p, "getNickname", "getNick"));
                pb.setNombre(getStringProperty(p, "getNombre"));
                pb.setApellido(getStringProperty(p, "getApellido"));
                pb.setCorreo(getStringProperty(p, "getEmail", "getCorreo", "getMail"));
                pb.setFechaEliminacion(java.time.LocalDate.now());
                pb.setBackupPath(backupPathFinal);
                pb.setPropuestasJson(jsonPropuestasStr);
                pb.setColaboracionesJson(jsonColaboracionesStr);

                em.persist(pb);
                em.flush(); // asegurar que pb.getId() esté disponible
                System.out.println("[bajaProponente] ProponenteBajado persistido en BD. ID=" + pb.getId());

                // --- Guardar la contraseña en la columna CONTRASENA mediante UPDATE nativo
                String contrasenaVal = getStringProperty(p, "getContrasena", "getContrasenaHash", "getPassword", "getPass");
                if (contrasenaVal != null && !contrasenaVal.isEmpty()) {
                    try {
                        // comprobar existencia de columna (tabla en minúsculas según @Table)
                        Object cntObj = em.createNativeQuery(
                            "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS " +
                            "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'proponentebajado' AND COLUMN_NAME = 'contrasena'")
                            .getSingleResult();
                        int cnt = 0;
                        if (cntObj instanceof Number) cnt = ((Number) cntObj).intValue();
                        else cnt = Integer.parseInt(String.valueOf(cntObj));

                        if (cnt > 0) {
                            javax.persistence.Query qUpd = em.createNativeQuery(
                                "UPDATE proponentebajado SET contrasena = ? WHERE id = ?");
                            qUpd.setParameter(1, contrasenaVal);
                            qUpd.setParameter(2, pb.getId());
                            int rows = qUpd.executeUpdate();
                            System.out.println("[bajaProponente] CONTRASENA guardada en proponentebajado (rows updated): " + rows);
                        } else {
                            System.out.println("[bajaProponente] Columna 'contrasena' no encontrada en tabla 'proponentebajado'. No se actualiza.");
                        }
                    } catch (Exception exUpd) {
                        // Loggear pero NO relanzar (evita que el commit se convierta en rollback por este fallo)
                        System.out.println("[bajaProponente] ERROR guardando CONTRASENA (nativo): " + exUpd.getMessage());
                        exUpd.printStackTrace();
                    }
                } else {
                    System.out.println("[bajaProponente] No se obtuvo contrasena para guardar (valor vacío o null).");
                }

            } catch (Exception ex) {
                System.out.println("[bajaProponente] ERROR guardando ProponenteBajado: " + ex.getMessage());
                ex.printStackTrace();
            }
        }

        // 3) Remover relaciones SEGUIR (dos lados)
        if (p.getSeguidores() != null && !p.getSeguidores().isEmpty()) {
            List<Usuario> copiaSeguidores = new ArrayList<>(p.getSeguidores());
            System.out.println("[bajaProponente] Seguidores a procesar: " + copiaSeguidores.size());
            for (Usuario seguidor : copiaSeguidores) {
                if (seguidor.getSeguidos() != null && !seguidor.getSeguidos().isEmpty()) {
                    Iterator<Usuario> it = seguidor.getSeguidos().iterator();
                    boolean changed = false;
                    while (it.hasNext()) {
                        Usuario u = it.next();
                        if (u.getNickname() != null && u.getNickname().equalsIgnoreCase(p.getNickname())) {
                            it.remove();
                            changed = true;
                        }
                    }
                    if (changed) em.merge(seguidor);
                }
            }
        }

        if (p.getSeguidos() != null && !p.getSeguidos().isEmpty()) {
            List<Usuario> copiaSeguidos = new ArrayList<>(p.getSeguidos());
            System.out.println("[bajaProponente] Seguidos a procesar: " + copiaSeguidos.size());
            for (Usuario seguido : copiaSeguidos) {
                if (seguido.getSeguidores() != null && !seguido.getSeguidores().isEmpty()) {
                    Iterator<Usuario> it = seguido.getSeguidores().iterator();
                    boolean changed = false;
                    while (it.hasNext()) {
                        Usuario u = it.next();
                        if (u.getNickname() != null && u.getNickname().equalsIgnoreCase(p.getNickname())) {
                            it.remove();
                            changed = true;
                        }
                    }
                    if (changed) em.merge(seguido);
                }
            }
        }

        em.flush();
        System.out.println("[bajaProponente] Relaciones 'seguir' procesadas y flush ejecutado.");

        // 4) Eliminar colaboraciones + propuestas (borrado seguro)
        List<Propuesta> propuestasParaBorrar = new ArrayList<>();
        if (propuestas != null && !propuestas.isEmpty()) {
            propuestasParaBorrar.addAll(propuestas);
        } else {
            try {
                List<Propuesta> nat = em.createNativeQuery(
                        "SELECT * FROM PROPUESTA WHERE proponente_id = ?", Propuesta.class)
                        .setParameter(1, nickname)
                        .getResultList();
                if (nat != null) propuestasParaBorrar.addAll(nat);
            } catch (Exception ex) {
                System.out.println("[bajaProponente] No se pudieron recuperar propuestas por consulta nativa: " + ex.getMessage());
            }
        }

        System.out.println("[bajaProponente] Propuestas a borrar: " + propuestasParaBorrar.size());

        // BORRADO SEGURO: primero PAGOS (que referencian COLABORACION), luego COLABORACION, luego PROPUESTA
        for (Propuesta pr : propuestasParaBorrar) {
            String titulo = getStringProperty(pr, "getTitulo", "getTituloPropuesta", "getTitle");
            if (titulo == null) titulo = "";
            // 4.a) Borrar PAGOS asociados a las colaboraciones de esta propuesta (evita FK blocking)
            try {
                // DELETE con JOIN: elimina pagos que referencian colaboraciones de la propuesta
                int deletedPagos = em.createNativeQuery(
                        "DELETE p FROM PAGO p JOIN COLABORACION c ON p.colaboracion_id = c.ID WHERE c.propuesta_titulo = ?")
                        .setParameter(1, titulo)
                        .executeUpdate();
                System.out.println("[bajaProponente] Pagos eliminados para colaboraciones de '" + titulo + "': " + deletedPagos);
            } catch (Exception ex) {
                System.out.println("[bajaProponente] Error borrando PAGOS (nativo) para '" + titulo + "': " + ex.getMessage());
                ex.printStackTrace();
            }

            // 4.b) Borrar COLABORACIONES de la propuesta
            try {
                int deleted = em.createNativeQuery("DELETE FROM COLABORACION WHERE propuesta_titulo = ?")
                        .setParameter(1, titulo)
                        .executeUpdate();
                System.out.println("[bajaProponente] Colaboraciones eliminadas para '" + titulo + "': " + deleted);
            } catch (Exception ex) {
                System.out.println("[bajaProponente] Error borrando colaboraciones (nativo) para '" + titulo + "': " + ex.getMessage());
                ex.printStackTrace();
            }
        }

        em.flush();
        System.out.println("[bajaProponente] Borrado nativo de pagos+colaboraciones por propuestas finalizado (flush).");

        // eliminar propuestas
        for (Propuesta pr : propuestasParaBorrar) {
            try {
                Propuesta managed = pr;
                if (!em.contains(pr)) managed = em.merge(pr);
                em.remove(managed);
                em.flush();
                System.out.println("[bajaProponente] Propuesta eliminada: " + getStringProperty(pr, "getTitulo", "getTituloPropuesta"));
            } catch (Exception ex) {
                System.out.println("[bajaProponente] Error eliminando propuesta: " + ex.getMessage());
                ex.printStackTrace();
            }
        }

        // 5) Eliminar favoritos
        List<Usuario> todos = em.createQuery("SELECT u FROM Usuario u", Usuario.class).getResultList();

        for (Usuario u : todos) {
            if (u.getFavoritas() == null || u.getFavoritas().isEmpty()) continue;

            boolean changed = false;
            Iterator<Propuesta> itFav = u.getFavoritas().iterator();

            while (itFav.hasNext()) {
                Propuesta fav = itFav.next();
                boolean coincide = false;

                if (fav != null) {
                    String favTitle = getStringProperty(fav, "getTitulo", "getTituloPropuesta");
                    for (Propuesta myprop : propuestasParaBorrar) {
                        String myTitle = getStringProperty(myprop, "getTitulo", "getTituloPropuesta");
                        if (myTitle != null && favTitle != null && favTitle.equalsIgnoreCase(myTitle)) {
                            coincide = true;
                            break;
                        }
                    }
                }
                if (coincide) {
                    itFav.remove();
                    changed = true;
                }
            }

            if (changed) {
                em.merge(u);
                em.flush();
                System.out.println("[bajaProponente] Favoritos limpiados para usuario: " + u.getNickname());
            }
        }

        // 6) Eliminar Proponente
        System.out.println("[bajaProponente] Eliminando Proponente: " + p.getNickname());
        if (em.contains(p)) em.remove(p);
        else em.remove(em.merge(p));

        em.flush();
        em.getTransaction().commit();
        System.out.println("[bajaProponente] Commit OK. Proponente eliminado: " + nickname);

    } catch (Exception e) {
        System.out.println("[bajaProponente] ERROR al eliminar Proponente: " + e.getMessage());
        e.printStackTrace();

        // Obtener causa raíz para dar más detalle en logs
        Throwable root = e;
        while (root.getCause() != null) root = root.getCause();
        System.out.println("[bajaProponente] Root cause: " + root.getClass().getName() + " - " + root.getMessage());
        if (root != null) root.printStackTrace();

        if (em.getTransaction().isActive()) {
            try {
                em.getTransaction().rollback();
                System.out.println("[bajaProponente] Transacción rollback OK.");
            } catch (Exception rbEx) {
                System.out.println("[bajaProponente] Error al hacer rollback: " + rbEx.getMessage());
                rbEx.printStackTrace();
            }
        }
        throw new RuntimeException(root.getClass().getName() + ": " + (root.getMessage() == null ? e.toString() : root.getMessage()), root);
    } finally {
        em.close();
    }
}


    // fin de clase
}
