package model;

import util.Layer;
import util.LayerSwitch;

import java.math.BigDecimal;

public class Cuenta {

    private final int id;
    private final String titular;
    private final BigDecimal saldo;

    public Cuenta(int id, String titular, BigDecimal saldo) {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA DOMINIO (entidad Cuenta)
        LayerSwitch.ensureEnabled(Layer.DOMINIO);
        System.out.println("  [DOMINIO] Cuenta instanciada -> id=" + id + ", titular='" + titular + "', saldo=" + saldo);
        this.id = id;
        this.titular = titular;
        this.saldo = saldo;
    }

    public int getId()             { return id; }
    public String getTitular()     { return titular; }
    public BigDecimal getSaldo()   { return saldo; }
}
