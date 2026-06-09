package controller;

import model.BankException;
import model.Cuenta;
import model.CuentaDAO;
import model.EventLogDAO;
import util.Layer;
import util.LayerDisabledException;
import util.LayerSwitch;
import view.BankView;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.math.BigDecimal;
import java.util.List;

public class BankController {

    private static final int        ORIGEN  = 1;
    private static final int        DESTINO = 2;
    private static final BigDecimal MONTO   = new BigDecimal("500.00");
    private static final int        DELAY_S = 5;

    private final BankView view;
    private final CuentaDAO cuentaDAO = new CuentaDAO();
    private final EventLogDAO logDAO  = new EventLogDAO();
    private final LoginController loginParent;
    private final String sessionUser;

    private SwingWorker<Void, String> currentWorker;

    public BankController(LoginController loginParent, String sessionUser) {
        this.loginParent = loginParent;
        this.sessionUser = sessionUser;
        this.view = new BankView(sessionUser, ORIGEN, DESTINO, MONTO, DELAY_S);

        view.getTransferWithTxButton().addActionListener(e    -> safeRun(() -> transfer(true)));
        view.getTransferWithoutTxButton().addActionListener(e -> safeRun(() -> transfer(false)));
        view.getCancelButton().addActionListener(e            -> safeRun(this::cancel));
        view.getResetButton().addActionListener(e             -> safeRun(this::reset));
        view.getLogoutButton().addActionListener(e            -> safeRun(this::logout));
    }

    public void show() {
        view.setVisible(true);
        safeRun(this::refresh);
    }

    private void safeRun(Runnable action) {
        try {
            LayerSwitch.ensureEnabled(Layer.CONTROLADOR);
            action.run();
        } catch (LayerDisabledException ex) {
            String msg = "Capa " + ex.getLayer() + " deshabilitada";
            System.err.println("    !!! " + msg);
            log("[BLOQUEO] " + msg);
            if (LayerSwitch.isEnabled(Layer.VISTA)) {
                view.showMessage("[" + ex.getLayer() + " deshabilitada]", false);
            }
        }
    }

    private void refresh() {
        try {
            List<Cuenta> cuentas = cuentaDAO.listAll();
            BigDecimal total = cuentaDAO.totalSistema();
            view.renderCuentas(cuentas, total);
            log("[REFRESH] Total sistema = " + total);
        } catch (BankException ex) {
            view.showMessage(ex.getMessage(), false);
            log("[ERROR] " + ex.getMessage());
        }
    }

    private void reset() {
        try {
            cuentaDAO.resetSaldosDemo();
            log("[RESET] Saldos iniciales restaurados (Juan=1000, Maria=200)");
            refresh();
        } catch (BankException ex) {
            view.showMessage(ex.getMessage(), false);
            log("[ERROR] " + ex.getMessage());
        }
    }

    private void transfer(boolean withTransaction) {
        if (currentWorker != null && !currentWorker.isDone()) {
            log("[CONTROLADOR] Ya hay una operacion en curso.");
            return;
        }

        final String modo = withTransaction ? "CON transaccion" : "SIN transaccion";

        log("");
        log("======================================================");
        log("[CONTROLADOR] " + modo + " | " + ORIGEN + " -> " + DESTINO + " monto=" + MONTO + " delay=" + DELAY_S + "s");
        log("======================================================");

        final BigDecimal totalAntes;
        try {
            totalAntes = cuentaDAO.totalSistema();
            log("[BD] Total ANTES = " + totalAntes);
        } catch (BankException ex) {
            view.showMessage(ex.getMessage(), false);
            log("[ERROR] " + ex.getMessage());
            return;
        }

        view.setBusy(true);
        view.showMessage("Operación " + modo + " en curso… pulsa Cancelar.", true);

        currentWorker = new SwingWorker<Void, String>() {
            @Override
            protected Void doInBackground() {
                try {
                    if (withTransaction) {
                        cuentaDAO.transferAtomic(ORIGEN, DESTINO, MONTO, DELAY_S);
                    } else {
                        cuentaDAO.transferUnsafe(ORIGEN, DESTINO, MONTO, DELAY_S);
                    }
                    publish("[OK] Operacion completada");
                    logDAO.log("BANCO", sessionUser,
                        "OK " + modo + " " + ORIGEN + "->" + DESTINO + " " + MONTO);
                } catch (BankException ex) {
                    publish("[FALLO] " + ex.getMessage());
                    try {
                        logDAO.log("BANCO", sessionUser,
                            "FALLO " + modo + " " + ORIGEN + "->" + DESTINO + " " + MONTO + " - " + ex.getMessage());
                    } catch (RuntimeException ignore) {}
                }
                return null;
            }

            @Override
            protected void process(java.util.List<String> chunks) {
                for (String s : chunks) log(s);
            }

            @Override
            protected void done() {
                view.setBusy(false);
                try {
                    BigDecimal totalDespues = cuentaDAO.totalSistema();
                    log("[BD] Total DESPUES = " + totalDespues);
                    BigDecimal diff = totalDespues.subtract(totalAntes);
                    if (diff.compareTo(BigDecimal.ZERO) == 0) {
                        log("[CONSISTENCIA] OK -> el total NO cambio");
                        view.showMessage("BD consistente.", true);
                    } else {
                        log("[CONSISTENCIA] !!! INCONSISTENTE -> diff = " + diff);
                        log("[CONSISTENCIA] !!! Sin transaccion no hay vuelta atras: dinero perdido/duplicado.");
                        view.showMessage("BD INCONSISTENTE (diff=" + diff + ")", false);
                    }
                } catch (BankException ignore) { }
                refresh();
                currentWorker = null;
            }
        };
        currentWorker.execute();
    }

    private void cancel() {
        if (currentWorker == null || currentWorker.isDone()) {
            log("[CONTROLADOR] No hay operacion en curso.");
            return;
        }
        log("[USUARIO] >>> CANCELAR -> Thread.interrupt() enviado al worker");
        currentWorker.cancel(true);
    }

    private void logout() {
        if (currentWorker != null && !currentWorker.isDone()) {
            log("[CONTROLADOR] Cancelando operacion en curso antes de cerrar sesion...");
            currentWorker.cancel(true);
        }
        log("[CONTROLADOR] Cerrando sesion de " + sessionUser);
        view.dispose();
        loginParent.backFromBank();
    }

    private void log(String line) {
        System.out.println(" [BANK] " + line);
        if (LayerSwitch.isEnabled(Layer.VISTA)) {
            if (SwingUtilities.isEventDispatchThread()) view.appendLog(line);
            else SwingUtilities.invokeLater(() -> view.appendLog(line));
        }
    }
}
