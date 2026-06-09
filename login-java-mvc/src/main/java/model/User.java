package model;

import util.Layer;
import util.LayerSwitch;

public class User {
    private final String username;
    private final String email;
    private final String passwordHash;

    public User(String username, String email, String passwordHash) {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA DOMINIO (creacion de entidad User)
        LayerSwitch.ensureEnabled(Layer.DOMINIO);
        System.out.println("  [DOMINIO] User instanciado -> username='" + username + "', email='" + email + "'");
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public String getUsername()      { return username; }
    public String getEmail()         { return email; }
    public String getPasswordHash()  { return passwordHash; }
}
