package presentacion;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static javax.swing.WindowConstants.DISPOSE_ON_CLOSE;

/**
 * AdminProponentesBajadosSwing
 *
 * Panel Swing para listar y restaurar ProponentesBajados (incluye restauración de propuestas y colaboraciones
 * a partir del JSON guardado en la tabla ProponenteBajado).
 *
 * Ajustá JDBC_URL / DB_USER / DB_PASS si tu entorno es distinto.
 */
public class AdminProponentesBajadosSwing extends JFrame {

    private static final String JDBC_URL =
            "jdbc:mysql://127.0.0.1:3307/culturarte"
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    private static final String DB_USER = "root";
    private static final String DB_PASS = "root";

    private JTable table;
    private DefaultTableModel model;

    public AdminProponentesBajadosSwing() {
        super("Panel — Proponentes Eliminados (Swing)");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1100, 640);
        setLocationRelativeTo(null);

        // Agregué la columna "Contrasena" entre CORREO y FECHAELIMINACION
        model = new DefaultTableModel(
                new String[]{"ID","Nickname","Nombre","Apellido","Correo","Contrasena","FechaElim","BackupPath","PropuestasJson","ColabsJson"}, 0
        ) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };

        table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane sp = new JScrollPane(table);

        JButton btnReload = new JButton("Recargar");
        JButton btnVer = new JButton("Ver JSON");
        JButton btnGenSQL = new JButton("Generar SQL");
        JButton btnRestore = new JButton("Restaurar seleccionado");

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(btnReload);
        top.add(btnVer);
        top.add(btnGenSQL);
        top.add(btnRestore);

        getContentPane().setLayout(new BorderLayout(8,8));
        getContentPane().add(top, BorderLayout.NORTH);
        getContentPane().add(sp, BorderLayout.CENTER);

        btnReload.addActionListener(e -> loadData());

        btnVer.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r == -1) {
                JOptionPane.showMessageDialog(this, "Seleccioná una fila primero.");
                return;
            }
            int modelRow = table.convertRowIndexToModel(r);

            String propuestas = (String) model.getValueAt(modelRow, 8);
            String colabs =     (String) model.getValueAt(modelRow, 9);
            String backup =     (String) model.getValueAt(modelRow, 7);
            String contrasena = (String) model.getValueAt(modelRow, 5);

            JTextArea ta = new JTextArea();
            ta.setEditable(false);
            ta.setText("BackupPath: " + backup + "\nContrasena: " + (contrasena == null ? "" : contrasena) +
                    "\n\nPropuestas JSON:\n" + propuestas + "\n\nColaboraciones JSON:\n" + colabs);
            ta.setCaretPosition(0);

            JScrollPane jsp = new JScrollPane(ta);
            jsp.setPreferredSize(new Dimension(900,480));

            JOptionPane.showMessageDialog(this, jsp, "Detalle JSON", JOptionPane.PLAIN_MESSAGE);
        });

        btnGenSQL.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r == -1) {
                JOptionPane.showMessageDialog(this, "Seleccioná una fila primero.");
                return;
            }

            int modelRow = table.convertRowIndexToModel(r);

            String nickname = (String) model.getValueAt(modelRow,1);
            String nombre   = (String) model.getValueAt(modelRow,2);
            String apellido = (String) model.getValueAt(modelRow,3);
            String correo   = (String) model.getValueAt(modelRow,4);
            String contrasena = (String) model.getValueAt(modelRow,5);
            String propuestasJson = (String) model.getValueAt(modelRow,8);
            String colabsJson = (String) model.getValueAt(modelRow,9);

            String sql = generateSqlForRestore(nickname, nombre, apellido, correo, contrasena, propuestasJson, colabsJson);

            JTextArea ta = new JTextArea(sql);
            ta.setCaretPosition(0);

            JScrollPane jsp = new JScrollPane(ta);
            jsp.setPreferredSize(new Dimension(1000,420));

            JOptionPane.showMessageDialog(this, jsp, "SQL de restauración", JOptionPane.PLAIN_MESSAGE);
        });

        btnRestore.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r == -1) {
                JOptionPane.showMessageDialog(this, "Seleccioná una fila primero.");
                return;
            }

            int modelRow = table.convertRowIndexToModel(r);

            Long id = Long.parseLong(model.getValueAt(modelRow,0).toString());
            String nickname = (String) model.getValueAt(modelRow,1);
            String nombre   = (String) model.getValueAt(modelRow,2);
            String apellido = (String) model.getValueAt(modelRow,3);
            String correo   = (String) model.getValueAt(modelRow,4);
            String contrasena = (String) model.getValueAt(modelRow,5);
            String propuestasJson = (String) model.getValueAt(modelRow,8);
            String colabsJson = (String) model.getValueAt(modelRow,9);

            int opt = JOptionPane.showConfirmDialog(
                    this,
                    "Restaurar proponente '"+nickname+"'?\nSe ejecutarán los comandos SQL en la BD.\n¿Continuar?",
                    "Confirmar restauración",
                    JOptionPane.YES_NO_OPTION
            );

            if (opt != JOptionPane.YES_OPTION) return;

            try {
                restoreProponente(id, nickname, nombre, apellido, correo, contrasena, propuestasJson, colabsJson);
                JOptionPane.showMessageDialog(this, "Restauración completada.");
                loadData();
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Error al restaurar: " + ex.getMessage());
            }
        });

        loadData();
    }

    private void loadData() {
        model.setRowCount(0);
        try (Connection conn = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASS)) {

            String q =
                "SELECT ID, NICKNAME, NOMBRE, APELLIDO, CORREO, CONTRASENA, FECHAELIMINACION, BACKUPPATH, PROPUESTASJSON, COLABORACIONESJSON " +
                "FROM ProponenteBajado ORDER BY FECHAELIMINACION DESC";

            try (PreparedStatement ps = conn.prepareStatement(q);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    Vector<Object> row = new Vector<>();
                    row.add(rs.getObject("ID"));
                    row.add(rs.getString("NICKNAME"));
                    row.add(rs.getString("NOMBRE"));
                    row.add(rs.getString("APELLIDO"));
                    row.add(rs.getString("CORREO"));
                    // leer CONTRASENA (puede ser null)
                    row.add(rs.getString("CONTRASENA"));
                    row.add(rs.getString("FECHAELIMINACION"));
                    row.add(rs.getString("BACKUPPATH"));
                    row.add(rs.getString("PROPUESTASJSON"));
                    row.add(rs.getString("COLABORACIONESJSON"));
                    model.addRow(row);
                }
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error conectando a DB: " + ex.getMessage());
        }
    }

    // ----------------- Generar SQL (para revisar / presentar) -----------------
    private String generateSqlForRestore(String nickname, String nombre, String apellido, String correo,
                                        String contrasena, String propuestasJson, String colabsJson) {

        StringBuilder sb = new StringBuilder();

        sb.append("-- Insertar en USUARIO si no existe (y asegurar tipo 'proponente')\n");
        sb.append(
            "INSERT INTO USUARIO (NICKNAME, tipo, APELLIDO, CONTRASENA, CORREO, FECHANACIMIENTO, IMAGEN, NOMBRE, biografia, DIRECCION, LINKSITIO)\n"
        );

        // si hay contraseña, la incluimos; si no, dejamos NULL
        String contrSql = (contrasena == null || contrasena.isBlank()) ? "NULL" : ("'" + escapeSql(contrasena) + "'");
        sb.append(
            "SELECT '" + escapeSql(nickname) + "', 'proponente', '" + escapeSql(apellido) + "', " + contrSql + ", '" +
            escapeSql(correo) + "', NULL, NULL, '" + escapeSql(nombre) +
            "', NULL, NULL, NULL FROM DUAL\n"
        );
        sb.append(
            "WHERE NOT EXISTS (SELECT 1 FROM USUARIO WHERE NICKNAME = '" + escapeSql(nickname) + "');\n\n"
        );

        sb.append("-- Asegurar que el usuario sea de tipo 'proponente' (si ya existía con otro tipo)\n");
        sb.append("UPDATE USUARIO SET tipo = 'proponente' WHERE NICKNAME = '" + escapeSql(nickname) + "';\n\n");

        // parse propuestas JSON
        List<Map<String,String>> propuestas = parsePropuestasJson(propuestasJson);
        if (!propuestas.isEmpty()) {
            sb.append("-- Insertar propuestas (con todos los campos presentes en JSON)\n");
            for (Map<String,String> pr : propuestas) {
                String titulo = pr.getOrDefault("titulo", "");
                String descripcion = pr.getOrDefault("descripcion", "");
                String fechaPublicada = pr.getOrDefault("fechaPublicada", "");
                String fechaSql = tryParseDateToSql(fechaPublicada);
                String fechaReal = pr.getOrDefault("fechaRealizacion", "");
                String fechaRealSql = tryParseDateToSql(fechaReal);
                String hora = pr.getOrDefault("hora", "");
                String imagen = pr.getOrDefault("imagen", "");
                String lugar = pr.getOrDefault("lugar", "");
                String montoNecesario = pr.getOrDefault("montoNecesario", "0");
                String montoRecaudado = pr.getOrDefault("montoRecaudado", "0");
                String precioEntrada = pr.getOrDefault("precioEntrada", "");
                String tipoEspectaculo = pr.getOrDefault("tipoEspectaculo", "");
                String tipoRetorno = pr.getOrDefault("tipoRetorno", "");
                String estadoActual = pr.getOrDefault("estadoActual", "");
                // proponenteId si viene (normalmente será el nickname que estás restaurando)
                String proponenteId = pr.getOrDefault("proponenteId", nickname);

                sb.append("INSERT INTO PROPUESTA (TITULO, descripcion, ESTADOACTUAL, FECHAPUBLICADA, FECHAREALIZACION, HORA, IMAGEN, LUGAR, MONTONECESARIO, MONTORECAUDADO, PRECIOENTRADA, TIPOESPECTACULO, TIPORETORNO, proponente_id) VALUES (\n");
                sb.append("  '" + escapeSql(titulo) + "',\n");
                sb.append("  '" + escapeSql(descripcion) + "',\n");

                if (!estadoActual.isBlank()) sb.append("  '" + escapeSql(estadoActual) + "',\n"); else sb.append("  NULL,\n");
                if (fechaSql != null) sb.append("  '" + escapeSql(fechaSql) + "',\n"); else sb.append("  NULL,\n");

                if (fechaRealSql != null) sb.append("  '" + escapeSql(fechaRealSql) + "',\n"); else sb.append("  NULL,\n");

                if (!hora.isBlank()) sb.append("  '" + escapeSql(hora) + "',\n"); else sb.append("  NULL,\n");

                if (!imagen.isBlank()) sb.append("  '" + escapeSql(imagen) + "',\n"); else sb.append("  NULL,\n");
                if (!lugar.isBlank()) sb.append("  '" + escapeSql(lugar) + "',\n"); else sb.append("  NULL,\n");

                sb.append("  " + safeNumber(montoNecesario) + ",\n");
                sb.append("  " + safeNumber(montoRecaudado) + ",\n");

                if (!precioEntrada.isBlank()) sb.append("  " + safeNumber(precioEntrada) + ",\n"); else sb.append("  NULL,\n");
                if (!tipoEspectaculo.isBlank()) sb.append("  '" + escapeSql(tipoEspectaculo) + "',\n"); else sb.append("  NULL,\n");
                if (!tipoRetorno.isBlank()) sb.append("  '" + escapeSql(tipoRetorno) + "',\n"); else sb.append("  NULL,\n");

                sb.append("  '" + escapeSql(proponenteId) + "'\n");
                sb.append(");\n\n");
            }
        }

        // parse colaboraciones JSON
        List<Map<String,String>> colabs = parseColaboracionesJson(colabsJson);
        if (!colabs.isEmpty()) {
            sb.append("-- Insertar colaboraciones (asegurar existencia del colaborador)\n");
            for (Map<String,String> c : colabs) {
                String id = c.getOrDefault("id", "");
                String fecha = c.getOrDefault("fecha", "");
                String fechaSql = tryParseDateToSql(fecha);
                String monto = c.getOrDefault("monto", "0");
                String tipoRet = c.getOrDefault("tipoRetorno", c.getOrDefault("tipo",""));
                String colaborador = c.getOrDefault("colaborador", "");
                String propuestaTitulo = c.getOrDefault("propuestaTitulo", c.getOrDefault("propuesta_titulo",""));

                // asegurar usuario
                if (!colaborador.isBlank()) {
                    sb.append("INSERT INTO USUARIO (NICKNAME, tipo) SELECT '" + escapeSql(colaborador) + "', 'colaborador' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM USUARIO WHERE NICKNAME='" + escapeSql(colaborador) + "');\n");
                }

                // si id es numérico incluimos ID, si no lo dejamos al autoinc
                if (!id.isBlank() && id.matches("\\d+")) {
                    sb.append("INSERT INTO COLABORACION (ID, FECHA, MONTOAPORTADO, TIPORETORNO, colaborador_id, propuesta_titulo) VALUES (\n");
                    sb.append("  " + safeNumber(id) + ",\n");
                } else {
                    sb.append("INSERT INTO COLABORACION (FECHA, MONTOAPORTADO, TIPORETORNO, colaborador_id, propuesta_titulo) VALUES (\n");
                }

                if (fechaSql != null) sb.append("  '" + escapeSql(fechaSql) + "',\n"); else sb.append("  NULL,\n");
                sb.append("  " + safeNumber(monto) + ",\n");
                if (!tipoRet.isBlank()) sb.append("  '" + escapeSql(tipoRet) + "',\n"); else sb.append("  NULL,\n");
                if (!colaborador.isBlank()) sb.append("  '" + escapeSql(colaborador) + "',\n"); else sb.append("  NULL,\n");
                if (!propuestaTitulo.isBlank()) sb.append("  '" + escapeSql(propuestaTitulo) + "'\n"); else sb.append("  NULL\n");

                sb.append(");\n\n");
            }
        }

        sb.append("-- Finalmente: borrar el registro de ProponenteBajado (opcional)\n");
        sb.append("-- DELETE FROM ProponenteBajado WHERE ID = <ID>;\n");

        return sb.toString();
    }

    // ----------------- Restauración real (ejecuta inserts) -----------------
    private void restoreProponente(Long pbId, String nickname, String nombre, String apellido, String correo,
                                   String contrasena, String propuestasJson, String colabsJson) throws Exception {

        try (Connection conn = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASS)) {
            conn.setAutoCommit(false);

            try {
                // 1) Insertar USUARIO si no existe (tipo 'proponente') y luego forzar tipo='proponente'
                // ahora la sentencia incluye CONTRASENA como parámetro (puede ser NULL)
                String sqlUsuario =
                        "INSERT INTO USUARIO (NICKNAME, tipo, APELLIDO, CONTRASENA, CORREO, FECHANACIMIENTO, IMAGEN, NOMBRE, biografia, DIRECCION, LINKSITIO) " +
                        "SELECT ?, 'proponente', ?, ?, ?, NULL, NULL, ?, NULL, NULL, NULL " +
                        "FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM USUARIO WHERE NICKNAME=? )";

                try (PreparedStatement ps = conn.prepareStatement(sqlUsuario)) {
                    ps.setString(1, nickname);
                    ps.setString(2, apellido);
                    if (contrasena == null || contrasena.isBlank()) ps.setNull(3, Types.VARCHAR);
                    else ps.setString(3, contrasena);
                    ps.setString(4, correo);
                    ps.setString(5, nombre);
                    ps.setString(6, nickname);
                    int changed = ps.executeUpdate();
                    System.out.println("[restore] Usuario insertado/omitido (rows): " + changed);
                }

                // Forzar tipo = 'proponente' para este nickname (si existía con otro tipo)
                String updTipo = "UPDATE USUARIO SET tipo = 'proponente' WHERE NICKNAME = ?";
                try (PreparedStatement ps2 = conn.prepareStatement(updTipo)) {
                    ps2.setString(1, nickname);
                    ps2.executeUpdate();
                }

                // Si se proporcionó contraseña, actualizamos la columna CONTRASENA en USUARIO (sea nuevo o viejo)
                if (contrasena != null && !contrasena.isBlank()) {
                    String updPass = "UPDATE USUARIO SET CONTRASENA = ? WHERE NICKNAME = ?";
                    try (PreparedStatement psp = conn.prepareStatement(updPass)) {
                        psp.setString(1, contrasena);
                        psp.setString(2, nickname);
                        psp.executeUpdate();
                    } catch (SQLException ex) {
                        // no crítico; sólo loguear
                        System.out.println("[restore] No se pudo actualizar CONTRASENA en USUARIO: " + ex.getMessage());
                    }
                }

                // 2) Insertar propuestas desde JSON
                List<Map<String,String>> propuestas = parsePropuestasJson(propuestasJson);
                if (!propuestas.isEmpty()) {
                    String insertProp = "INSERT INTO PROPUESTA (TITULO, descripcion, ESTADOACTUAL, FECHAPUBLICADA, FECHAREALIZACION, HORA, IMAGEN, LUGAR, MONTONECESARIO, MONTORECAUDADO, PRECIOENTRADA, TIPOESPECTACULO, TIPORETORNO, proponente_id) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(insertProp)) {
                        for (Map<String,String> pr : propuestas) {
                            String titulo = pr.getOrDefault("titulo", "");
                            String descripcion = nullSafe(pr.getOrDefault("descripcion", null));
                            String fechaPublicada = pr.getOrDefault("fechaPublicada", null);
                            java.sql.Date fechaPubSql = parseToSqlDate(fechaPublicada);
                            String fechaReal = pr.getOrDefault("fechaRealizacion", null);
                            java.sql.Date fechaRealSql = parseToSqlDate(fechaReal);
                            String hora = pr.getOrDefault("hora", null);
                            String imagen = pr.getOrDefault("imagen", null);
                            String lugar = pr.getOrDefault("lugar", null);
                            Integer montoNecesario = parseToInteger(pr.getOrDefault("montoNecesario", "0"));
                            Integer montoRecaudado = parseToInteger(pr.getOrDefault("montoRecaudado", "0"));
                            Integer precioEntrada = parseToInteger(pr.getOrDefault("precioEntrada", null));
                            String tipoEspectaculo = pr.getOrDefault("tipoEspectaculo", null);
                            String tipoRetorno = pr.getOrDefault("tipoRetorno", null);
                            String estadoActual = pr.getOrDefault("estadoActual", null);
                            String proponenteId = pr.getOrDefault("proponenteId", nickname);

                            ps.setString(1, titulo);
                            ps.setString(2, descripcion);
                            if (estadoActual != null && !estadoActual.isEmpty()) ps.setString(3, estadoActual); else ps.setNull(3, Types.VARCHAR);
                            if (fechaPubSql != null) ps.setDate(4, fechaPubSql); else ps.setNull(4, Types.DATE);
                            if (fechaRealSql != null) ps.setDate(5, fechaRealSql); else ps.setNull(5, Types.DATE);
                            if (hora != null && !hora.isEmpty()) ps.setString(6, hora); else ps.setNull(6, Types.TIME);
                            if (imagen != null && !imagen.isEmpty()) ps.setString(7, imagen); else ps.setNull(7, Types.VARCHAR);
                            if (lugar != null && !lugar.isEmpty()) ps.setString(8, lugar); else ps.setNull(8, Types.VARCHAR);
                            if (montoNecesario != null) ps.setInt(9, montoNecesario); else ps.setNull(9, Types.INTEGER);
                            if (montoRecaudado != null) ps.setInt(10, montoRecaudado); else ps.setNull(10, Types.INTEGER);
                            if (precioEntrada != null) ps.setInt(11, precioEntrada); else ps.setNull(11, Types.INTEGER);
                            if (tipoEspectaculo != null && !tipoEspectaculo.isEmpty()) ps.setString(12, tipoEspectaculo); else ps.setNull(12, Types.VARCHAR);
                            if (tipoRetorno != null && !tipoRetorno.isEmpty()) ps.setString(13, tipoRetorno); else ps.setNull(13, Types.VARCHAR);
                            ps.setString(14, proponenteId);

                            try {
                                ps.executeUpdate();
                                System.out.println("[restore] Propuesta insertada: " + titulo);
                            } catch (SQLException ex) {
                                // si falla por duplicado u otro motivo, lo registramos y seguimos
                                System.out.println("[restore] Error insertando propuesta '" + titulo + "': " + ex.getMessage());
                            }
                        }
                    }
                }

                // 3) Insertar colaboraciones desde JSON (asegurar existencia de usuario colaborador)
                List<Map<String,String>> colabs = parseColaboracionesJson(colabsJson);
                if (!colabs.isEmpty()) {
                    String insertColWithId = "INSERT INTO COLABORACION (ID, FECHA, MONTOAPORTADO, TIPORETORNO, colaborador_id, propuesta_titulo) VALUES (?, ?, ?, ?, ?, ?)";
                    String insertColNoId = "INSERT INTO COLABORACION (FECHA, MONTOAPORTADO, TIPORETORNO, colaborador_id, propuesta_titulo) VALUES (?, ?, ?, ?, ?)";
                    String ensureUser = "INSERT INTO USUARIO (NICKNAME, tipo, APELLIDO, NOMBRE, CORREO) SELECT ?, 'colaborador', NULL, NULL, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM USUARIO WHERE NICKNAME=?)";

                    try (PreparedStatement psEnsure = conn.prepareStatement(ensureUser);
                         PreparedStatement psWithId = conn.prepareStatement(insertColWithId);
                         PreparedStatement psNoId = conn.prepareStatement(insertColNoId)) {

                        for (Map<String,String> c : colabs) {
                            Integer id = parseToInteger(c.getOrDefault("id", null));
                            java.sql.Date fechaSql = parseToSqlDate(c.getOrDefault("fecha", null));
                            Integer monto = parseToInteger(c.getOrDefault("monto", "0"));
                            String tipoRet = c.getOrDefault("tipoRetorno", c.getOrDefault("tipoRetorno", null));
                            String colaborador = c.getOrDefault("colaborador", null);
                            String propuestaTitulo = c.getOrDefault("propuestaTitulo", null);

                            // Asegurar usuario colaborador mínimo
                            if (colaborador != null && !colaborador.trim().isEmpty()) {
                                psEnsure.setString(1, colaborador);
                                psEnsure.setString(2, colaborador);
                                try {
                                    psEnsure.executeUpdate();
                                } catch (SQLException ex) {
                                    // no crítico; seguir
                                }
                            }

                            boolean inserted = false;
                            if (id != null) {
                                try {
                                    if (id != -1) {
                                        psWithId.setInt(1, id);
                                    } else {
                                        psWithId.setNull(1, Types.INTEGER);
                                    }
                                    if (fechaSql != null) psWithId.setDate(2, fechaSql); else psWithId.setNull(2, Types.DATE);
                                    if (monto != null) psWithId.setInt(3, monto); else psWithId.setNull(3, Types.INTEGER);
                                    if (tipoRet != null) psWithId.setString(4, tipoRet); else psWithId.setNull(4, Types.VARCHAR);
                                    if (colaborador != null) psWithId.setString(5, colaborador); else psWithId.setNull(5, Types.VARCHAR);
                                    if (propuestaTitulo != null) psWithId.setString(6, propuestaTitulo); else psWithId.setNull(6, Types.VARCHAR);

                                    psWithId.executeUpdate();
                                    inserted = true;
                                    System.out.println("[restore] Colaboracion insertada (con ID): " + id + " propuesta:" + propuestaTitulo);
                                } catch (SQLException ex) {
                                    // puede ser PK duplicada u otra restricción; intentamos insertar sin ID
                                    System.out.println("[restore] No se pudo insertar COLABORACION con ID " + id + " (" + ex.getMessage() + "), intentando sin ID...");
                                }
                            }
                            if (!inserted) {
                                try {
                                    if (fechaSql != null) psNoId.setDate(1, fechaSql); else psNoId.setNull(1, Types.DATE);
                                    if (monto != null) psNoId.setInt(2, monto); else psNoId.setNull(2, Types.INTEGER);
                                    if (tipoRet != null) psNoId.setString(3, tipoRet); else psNoId.setNull(3, Types.VARCHAR);
                                    if (colaborador != null) psNoId.setString(4, colaborador); else psNoId.setNull(4, Types.VARCHAR);
                                    if (propuestaTitulo != null) psNoId.setString(5, propuestaTitulo); else psNoId.setNull(5, Types.VARCHAR);

                                    psNoId.executeUpdate();
                                    System.out.println("[restore] Colaboracion insertada (autoinc) propuesta:" + propuestaTitulo + " colaborador:" + colaborador);
                                } catch (SQLException ex) {
                                    System.out.println("[restore] Error insertando colaboracion (autoinc) para propuesta '" + propuestaTitulo + "': " + ex.getMessage());
                                }
                            }
                        }
                    }
                }

                // 4) Borrar registro ProponenteBajado
                String del = "DELETE FROM ProponenteBajado WHERE ID = ?";
                try (PreparedStatement ps3 = conn.prepareStatement(del)) {
                    ps3.setLong(1, pbId);
                    ps3.executeUpdate();
                }

                conn.commit();

            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    // ----------------- Helpers de parseo JSON (simples, tolerantes) -----------------

    /**
     * Parsea PROPUESTASJSON esperado como array de objetos con campos:
     *  titulo, descripcion, fechaPublicada, fechaRealizacion, hora, imagen, lugar,
     *  montoNecesario, montoRecaudado, precioEntrada, tipoEspectaculo, tipoRetorno, estadoActual, proponenteId
     *
     * Devuelve lista de mapas (cada campo como String). Si no puede parsear, devuelve lista vacía.
     */
    private static List<Map<String,String>> parsePropuestasJson(String json) {
        List<Map<String,String>> out = new ArrayList<>();
        if (json == null) return out;
        json = json.trim();
        if (json.isEmpty() || json.equals("[]")) return out;

        // Extraer objetos {...}
        List<String> objs = extractJsonObjects(json);
        for (String obj : objs) {
            Map<String,String> map = new HashMap<>();
            map.put("titulo", extractJsonString(obj, "titulo"));
            map.put("descripcion", extractJsonString(obj, "descripcion"));
            map.put("fechaPublicada", extractJsonString(obj, "fechaPublicada"));
            map.put("fechaRealizacion", extractJsonString(obj, "fechaRealizacion"));
            map.put("hora", extractJsonString(obj, "hora"));
            map.put("imagen", extractJsonString(obj, "imagen"));
            map.put("lugar", extractJsonString(obj, "lugar"));
            map.put("montoNecesario", extractJsonNumber(obj, "montoNecesario"));
            map.put("montoRecaudado", extractJsonNumber(obj, "montoRecaudado"));
            map.put("precioEntrada", extractJsonNumber(obj, "precioEntrada"));
            map.put("tipoEspectaculo", extractJsonString(obj, "tipoEspectaculo"));
            map.put("tipoRetorno", extractJsonString(obj, "tipoRetorno"));
            // tolerancia a nombre alternativo
            if (map.get("tipoRetorno").isEmpty()) map.put("tipoRetorno", extractJsonString(obj, "tipo_Retorno"));
            String estado = extractJsonString(obj, "estadoActual");
            if (estado == null) estado = "";
            estado = estado.trim();
            if (estado.equals("[]") || estado.equalsIgnoreCase("null")) estado = "";
            map.put("estadoActual", estado);
            map.put("proponenteId", extractJsonString(obj, "proponenteId"));
            if (map.get("proponenteId").isEmpty()) map.put("proponenteId", extractJsonString(obj, "proponente_id"));
            out.add(map);
        }
        return out;
    }

    /**
     * Parsea COLABORACIONESJSON esperado como array de objetos con campos:
     * id, fecha, monto, tipoRetorno, colaborador, propuestaTitulo
     */
    private static List<Map<String,String>> parseColaboracionesJson(String json) {
        List<Map<String,String>> out = new ArrayList<>();
        if (json == null) return out;
        json = json.trim();
        if (json.isEmpty() || json.equals("[]")) return out;

        List<String> objs = extractJsonObjects(json);
        for (String obj : objs) {
            Map<String,String> map = new HashMap<>();
            map.put("id", extractJsonNumber(obj, "id"));
            map.put("fecha", extractJsonString(obj, "fecha"));
            map.put("monto", extractJsonNumber(obj, "monto"));
            map.put("tipoRetorno", extractJsonString(obj, "tipoRetorno"));
            // tolerancia a distintos nombres: "tipoRetorno" o "tipo"
            if (map.get("tipoRetorno").isEmpty()) map.put("tipoRetorno", extractJsonString(obj, "tipo"));
            map.put("colaborador", extractJsonString(obj, "colaborador"));
            map.put("propuestaTitulo", extractJsonString(obj, "propuestaTitulo"));
            if (map.get("propuestaTitulo").isEmpty()) map.put("propuestaTitulo", extractJsonString(obj, "propuesta_titulo"));
            out.add(map);
        }
        return out;
    }

    // extrae objetos {...} de un array JSON simple (no anidado profundamente)
    private static List<String> extractJsonObjects(String jsonArray) {
        List<String> out = new ArrayList<>();
        int idx = 0;
        while (idx < jsonArray.length()) {
            int open = jsonArray.indexOf('{', idx);
            if (open == -1) break;
            int depth = 0;
            int i = open;
            for (; i < jsonArray.length(); i++) {
                char c = jsonArray.charAt(i);
                if (c == '{') depth++;
                else if (c == '}') {
                    depth--;
                    if (depth == 0) {
                        String obj = jsonArray.substring(open, i+1);
                        out.add(obj);
                        idx = i+1;
                        break;
                    }
                }
            }
            if (open != -1 && idx <= open) break;
        }
        return out;
    }

    // extrae el valor string "key": "value" (maneja comillas escapadas mínimamente)
    private static String extractJsonString(String obj, String key) {
        String pattern = "\""+Pattern.quote(key)+"\"\\s*:\\s*\"([^\"]*)\"";
        Matcher m = Pattern.compile(pattern).matcher(obj);
        if (m.find()) return unescapeJsonString(m.group(1));
        // también probar sin comillas (ej: valor null o número)
        String pattern2 = "\""+Pattern.quote(key)+"\"\\s*:\\s*([^,}\\n]+)";
        m = Pattern.compile(pattern2).matcher(obj);
        if (m.find()) {
            String raw = m.group(1).trim();
            raw = raw.replaceAll("^\"|\"$", "");
            return unescapeJsonString(raw);
        }
        return "";
    }

    // extrae números (entero o decimal) como string
    private static String extractJsonNumber(String obj, String key) {
        String pattern = "\""+Pattern.quote(key)+"\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)";
        Matcher m = Pattern.compile(pattern).matcher(obj);
        if (m.find()) return m.group(1);
        // también podría estar entre comillas
        String s = extractJsonString(obj, key);
        return s == null ? "" : s;
    }

    private static String unescapeJsonString(String s) {
        if (s == null) return "";
        return s.replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "\n").replace("\\r", "\r");
    }

    // ----------------- util: parse fecha a yyyy-MM-dd -----------------
    private static String tryParseDateToSql(String in) {
        if (in == null) return null;
        in = in.trim();
        if (in.isEmpty()) return null;
        // si ya viene yyyy-MM-dd
        try {
            LocalDate ld = LocalDate.parse(in, DateTimeFormatter.ISO_LOCAL_DATE);
            return ld.toString();
        } catch (DateTimeParseException ignored) {}

        // intentar patrones como "Tue Nov 11 00:00:00 UYT 2025" (English)
        DateTimeFormatter fmt1 = DateTimeFormatter.ofPattern("EEE MMM d HH:mm:ss z yyyy", Locale.ENGLISH);
        try {
            ZonedDateTime zdt = ZonedDateTime.parse(in, fmt1);
            return zdt.toLocalDate().toString();
        } catch (DateTimeParseException ignored) {}

        // intentar sin zona: "Tue Nov 11 00:00:00 2025"
        DateTimeFormatter fmt2 = DateTimeFormatter.ofPattern("EEE MMM d HH:mm:ss yyyy", Locale.ENGLISH);
        try {
            LocalDateTime ldt = LocalDateTime.parse(in, fmt2);
            return ldt.toLocalDate().toString();
        } catch (DateTimeParseException ignored) {}

        // intentar formato ISO full
        try {
            Instant inst = Instant.parse(in);
            return LocalDateTime.ofInstant(inst, ZoneId.systemDefault()).toLocalDate().toString();
        } catch (DateTimeParseException ignored) {}

        // fallback: intentar extraer yyyy-MM-dd con regex
        Matcher m = Pattern.compile("(\\d{4}-\\d{2}-\\d{2})").matcher(in);
        if (m.find()) return m.group(1);

        return null; // no se pudo parsear
    }

    private static java.sql.Date parseToSqlDate(String in) {
        String sqlDate = tryParseDateToSql(in);
        if (sqlDate == null) return null;
        try { return java.sql.Date.valueOf(sqlDate); } catch (Exception e) { return null; }
    }

    private static Integer parseToInteger(String s) {
        if (s == null) return null;
        s = s.trim();
        if (s.isEmpty()) return null;
        try {
            return (int) Math.round(Double.parseDouble(s));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String safeNumber(String s) {
        if (s == null) return "0";
        s = s.trim();
        if (s.isEmpty()) return "0";
        try {
            Double.parseDouble(s);
            // if it's an integer-looking string like "100.0", return integer form
            if (s.matches("^[0-9]+\\.0+$")) return s.replaceAll("\\.0+$", "");
            return s;
        } catch (NumberFormatException e) {
            return "0";
        }
    }

    private String escapeSql(String s) {
        if (s == null) return "";
        return s.replace("'", "''");
    }

    private static String nullSafe(String s) {
        return (s == null || s.isEmpty()) ? null : s;
    }

    // ----------------- main -----------------
    public static void main(String[] args) {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new AdminProponentesBajadosSwing().setVisible(true));
    }
}
