package model;

import util.Layer;
import util.LayerSwitch;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class UserDAO {

    public Optional<User> findByUsername(String username) {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA PERSISTENCIA (DAO consulta usuarios)
        LayerSwitch.ensureEnabled(Layer.PERSISTENCIA);
        System.out.println("   [PERSISTENCIA/DAO] UserDAO.findByUsername('" + username + "') -> solicitando conexion...");
        String sql = "SELECT username, email, password_hash FROM users WHERE username = ?";
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    System.out.println("   [PERSISTENCIA/DAO] usuario ENCONTRADO -> construyendo entidad de DOMINIO");
                    return Optional.of(new User(
                        rs.getString("username"),
                        rs.getString("email"),
                        rs.getString("password_hash")
                    ));
                }
                System.out.println("   [PERSISTENCIA/DAO] usuario NO encontrado -> devolviendo Optional.empty()");
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error consultando usuario", e);
        }
    }

    public boolean exists(String username) {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA PERSISTENCIA (verificacion previa al INSERT)
        LayerSwitch.ensureEnabled(Layer.PERSISTENCIA);
        System.out.println("   [PERSISTENCIA/DAO] UserDAO.exists('" + username + "')");
        return findByUsername(username).isPresent();
    }

    public void insert(User user) {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA PERSISTENCIA (INSERT de nuevo usuario)
        LayerSwitch.ensureEnabled(Layer.PERSISTENCIA);
        System.out.println("   [PERSISTENCIA/DAO] UserDAO.insert(User='" + user.getUsername() + "') -> guardando en MySQL");
        String sql = "INSERT INTO users (username, email, password_hash) VALUES (?, ?, ?)";
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.executeUpdate();
            System.out.println("   [PERSISTENCIA/DAO] INSERT ejecutado correctamente");
        } catch (SQLException e) {
            throw new RuntimeException("Error guardando usuario", e);
        }
    }
}
