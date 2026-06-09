package model;

import util.Layer;
import util.LayerSwitch;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnection {

    private static final Properties PROPS = loadProperties();

    private DatabaseConnection() {}

    public static Connection get() throws SQLException {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA PERSISTENCIA (conexión JDBC con MySQL)
        LayerSwitch.ensureEnabled(Layer.PERSISTENCIA);
        System.out.println("    [PERSISTENCIA] DatabaseConnection.get() -> abriendo conexion a " + PROPS.getProperty("db.url"));
        Connection conn = DriverManager.getConnection(
            PROPS.getProperty("db.url"),
            PROPS.getProperty("db.user"),
            PROPS.getProperty("db.password")
        );
        System.out.println("    [PERSISTENCIA] Conexion JDBC establecida con MySQL");
        return conn;
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream in = DatabaseConnection.class.getClassLoader()
                .getResourceAsStream("db.properties")) {
            if (in == null) {
                throw new IllegalStateException("No se encontró db.properties en el classpath");
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Error leyendo db.properties", e);
        }
        return props;
    }
}
