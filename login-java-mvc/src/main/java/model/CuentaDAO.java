package model;

import util.Layer;
import util.LayerSwitch;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CuentaDAO {

    public List<Cuenta> listAll() throws BankException {
        LayerSwitch.ensureEnabled(Layer.PERSISTENCIA);
        System.out.println("   [PERSISTENCIA/DAO] CuentaDAO.listAll() -> SELECT * FROM cuentas");
        List<Cuenta> result = new ArrayList<>();
        String sql = "SELECT cuenta_id, titular, saldo FROM cuentas ORDER BY cuenta_id";
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Cuenta(
                    rs.getInt("cuenta_id"),
                    rs.getString("titular"),
                    rs.getBigDecimal("saldo")
                ));
            }
        } catch (SQLException e) {
            throw new BankException("Error listando cuentas: " + e.getMessage(), e);
        }
        return result;
    }

    public BigDecimal totalSistema() throws BankException {
        LayerSwitch.ensureEnabled(Layer.PERSISTENCIA);
        String sql = "SELECT COALESCE(SUM(saldo), 0) AS total FROM cuentas";
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal("total") : BigDecimal.ZERO;
        } catch (SQLException e) {
            throw new BankException("Error calculando total: " + e.getMessage(), e);
        }
    }

    /**
     * Modo ATOMICO — equivalente a:
     *   BEGIN TRY
     *     BEGIN TRANSACTION
     *     UPDATE origen
     *     UPDATE destino
     *     IF @@ROWCOUNT = 0 RAISERROR
     *     COMMIT
     *   BEGIN CATCH
     *     ROLLBACK
     *   END CATCH
     */
    public void transferAtomic(int origen, int destino, BigDecimal monto, int delaySeconds) throws BankException {
        LayerSwitch.ensureEnabled(Layer.PERSISTENCIA);
        System.out.println("   [PERSISTENCIA/DAO] transferAtomic(origen=" + origen + ", destino=" + destino + ", monto=" + monto + ", delay=" + delaySeconds + "s)");

        Connection conn = null;
        try {
            conn = DatabaseConnection.get();
            conn.setAutoCommit(false);
            System.out.println("   [BD] BEGIN TRANSACTION (autoCommit=false)");

            // Paso 1: restar al origen
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE cuentas SET saldo = saldo - ? WHERE cuenta_id = ?")) {
                ps.setBigDecimal(1, monto);
                ps.setInt(2, origen);
                int r1 = ps.executeUpdate();
                System.out.println("   [BD] UPDATE origen -> filas afectadas=" + r1 + " (aun NO confirmado)");
                if (r1 == 0) {
                    throw new BankException("La cuenta origen " + origen + " no existe.");
                }
            }

            // Simulación de procesamiento entre los dos UPDATE (ventana para cancelar)
            sleepInterruptible(delaySeconds, "ATOMICO");

            // Paso 2: sumar al destino
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE cuentas SET saldo = saldo + ? WHERE cuenta_id = ?")) {
                ps.setBigDecimal(1, monto);
                ps.setInt(2, destino);
                int r2 = ps.executeUpdate();
                System.out.println("   [BD] UPDATE destino -> filas afectadas=" + r2 + " (aun NO confirmado)");
                if (r2 == 0) {
                    // Equivalente al RAISERROR del laboratorio
                    throw new BankException("La cuenta destino " + destino + " no existe (RAISERROR).");
                }
            }

            conn.commit();
            System.out.println("   [BD] COMMIT -> los cambios quedan PERSISTIDOS en MySQL");

        } catch (SQLException | BankException ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                    System.out.println("   [BD] ROLLBACK -> base de datos vuelve al estado previo. Saldos intactos.");
                } catch (SQLException ignore) {}
            }
            throw new BankException("Transferencia abortada: " + ex.getMessage(), ex);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignore) {}
            }
        }
    }

    /**
     * Modo INSEGURO — cada UPDATE se auto-commitea por separado.
     * Si el paso 2 falla, el paso 1 ya quedó persistido => ESTADO INCONSISTENTE.
     * (Esto demuestra por qué la atomicidad de la transacción es indispensable.)
     */
    public void transferUnsafe(int origen, int destino, BigDecimal monto, int delaySeconds) throws BankException {
        LayerSwitch.ensureEnabled(Layer.PERSISTENCIA);
        System.out.println("   [PERSISTENCIA/DAO] transferUnsafe(origen=" + origen + ", destino=" + destino + ", monto=" + monto + ", delay=" + delaySeconds + "s)");
        System.out.println("   [BD] SIN BEGIN TRANSACTION — cada UPDATE se auto-commitea por separado");

        try (Connection conn = DatabaseConnection.get()) {
            // Paso 1 (AUTO-COMMIT inmediato)
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE cuentas SET saldo = saldo - ? WHERE cuenta_id = ?")) {
                ps.setBigDecimal(1, monto);
                ps.setInt(2, origen);
                int r1 = ps.executeUpdate();
                System.out.println("   [BD] UPDATE origen -> filas=" + r1 + " *** YA PERSISTIDO (auto-commit) ***");
                if (r1 == 0) throw new BankException("La cuenta origen " + origen + " no existe.");
            }

            // Sleep DESPUES de que el paso 1 ya fue committed (auto). Si cancelan aqui -> INCONSISTENTE.
            try {
                sleepInterruptible(delaySeconds, "INSEGURO");
            } catch (BankException cancelled) {
                System.err.println("   [BD] !!! CANCELADO durante el sleep, pero el UPDATE origen ya estaba CONFIRMADO");
                System.err.println("   [BD] !!! No hay ROLLBACK posible. Saldo de origen DEBITADO y dinero PERDIDO.");
                throw new BankException("Cancelado mientras estaba en curso. El origen ya fue debitado y NO se puede revertir.", cancelled);
            }

            // Paso 2
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE cuentas SET saldo = saldo + ? WHERE cuenta_id = ?")) {
                ps.setBigDecimal(1, monto);
                ps.setInt(2, destino);
                int r2 = ps.executeUpdate();
                System.out.println("   [BD] UPDATE destino -> filas=" + r2);
                if (r2 == 0) {
                    System.err.println("   [BD] !!! ESTADO INCONSISTENTE: el origen ya fue debitado pero el destino NO recibio nada");
                    System.err.println("   [BD] !!! El sistema ha PERDIDO " + monto + " porque no hay ROLLBACK posible");
                    throw new BankException("Cuenta destino no existe. Dinero PERDIDO. Imposible revertir.");
                }
            }

        } catch (SQLException e) {
            throw new BankException("Error JDBC en modo inseguro: " + e.getMessage(), e);
        }
    }

    private static void sleepInterruptible(int seconds, String modo) throws BankException {
        if (seconds <= 0) return;
        System.out.println("   [BD] === Sleep " + seconds + "s entre operaciones (modo " + modo + ") — ventana para CANCELAR ===");
        try {
            Thread.sleep(seconds * 1000L);
            System.out.println("   [BD] === Sleep completado sin cancelacion ===");
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            System.out.println("   [BD] === Thread.interrupt() recibido durante el sleep -> abortando ===");
            throw new BankException("Transferencia CANCELADA por el usuario durante el procesamiento", ie);
        }
    }

    /** Restaura los saldos iniciales (1000 / 200) — útil para repetir la demo. */
    public void resetSaldosDemo() throws BankException {
        LayerSwitch.ensureEnabled(Layer.PERSISTENCIA);
        System.out.println("   [PERSISTENCIA/DAO] resetSaldosDemo()");
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(
                "UPDATE cuentas SET saldo = CASE cuenta_id "
              + "WHEN 1 THEN 1000.00 WHEN 2 THEN 200.00 ELSE saldo END "
              + "WHERE cuenta_id IN (1, 2)")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new BankException("Error reseteando saldos: " + e.getMessage(), e);
        }
    }
}
