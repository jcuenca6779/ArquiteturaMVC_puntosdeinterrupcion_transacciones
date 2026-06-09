package model;

import util.Layer;
import util.LayerSwitch;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class EventLogDAO {

    public void log(String eventType, String username, String result) {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA PERSISTENCIA (DAO de auditoria/log)
        LayerSwitch.ensureEnabled(Layer.PERSISTENCIA);
        System.out.println("   [PERSISTENCIA/DAO] EventLogDAO.log(type=" + eventType + ", user=" + username + ")");
        String safeUser = (username == null || username.isBlank())
            ? "(vacío)"
            : username.replace("|", "/");
        String safeResult = (result == null) ? "" : result.replace("\n", " ").replace("\r", "");

        String sql = "INSERT INTO event_log (event_type, username, result) VALUES (?, ?, ?)";
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, eventType);
            ps.setString(2, safeUser);
            ps.setString(3, safeResult);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("No se pudo registrar el evento: " + e.getMessage());
        }
    }
}
