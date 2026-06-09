package controller;

import model.EventLogDAO;
import model.User;
import model.UserDAO;
import util.Layer;
import util.LayerDisabledException;
import util.LayerSwitch;
import view.LoginView;
import org.mindrot.jbcrypt.BCrypt;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class LoginController {

    private static final String SIMULATED_IP = "192.168.0.100";
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final LoginView   view    = new LoginView();
    private final UserDAO     userDAO = new UserDAO();
    private final EventLogDAO logDAO  = new EventLogDAO();

    public LoginController() {
        view.getLoginButton().addActionListener(e -> safeRun(this::attemptLogin));
        view.getRegisterLink().addActionListener(e -> safeRun(this::openRegister));
    }

    private void safeRun(Runnable action) {
        try {
            LayerSwitch.ensureEnabled(Layer.CONTROLADOR);
            action.run();
        } catch (LayerDisabledException ex) {
            handleDisabled(ex);
        }
    }

    private void handleDisabled(LayerDisabledException ex) {
        String msg = "Operacion bloqueada -> capa " + ex.getLayer() + " deshabilitada";
        System.err.println("    !!! " + msg);
        if (LayerSwitch.isEnabled(Layer.VISTA)) {
            view.showMessage("[" + ex.getLayer() + " deshabilitada] " + ex.getMessage(), false);
        }
    }

    public void show() {
        view.setVisible(true);
    }

    private void attemptLogin() {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA CONTROLADOR (orquesta vista <-> modelo)
        System.out.println(" [CONTROLADOR] LoginController.attemptLogin() -> pidiendo datos a la VISTA");
        String username = view.getUsername();
        String password = view.getPassword();

        System.out.println(" [CONTROLADOR] solicitando al MODELO/DAO: userDAO.findByUsername('" + username + "')");
        Optional<User> maybe = userDAO.findByUsername(username);
        if (maybe.isEmpty()) {
            String shown = username.isEmpty() ? "(vacío)" : username;
            logDAO.log("LOGIN", shown,
                "Fallo — Intento de acceso a usuario inexistente '" + shown + "'");
            view.showMessage("Ese usuario no está registrado.", false);
            view.clearPassword();
            return;
        }

        User user = maybe.get();
        System.out.println(" [CONTROLADOR] entidad de DOMINIO recibida -> verificando hash BCrypt");
        if (!BCrypt.checkpw(password, user.getPasswordHash())) {
            logDAO.log("LOGIN", username,
                "Fallo — Intento fallido para usuario '" + username + "' desde IP "
                + SIMULATED_IP + " (simulada) - contraseña incorrecta");
            view.showMessage("Contraseña incorrecta.", false);
            view.clearPassword();
            return;
        }

        String now = LocalTime.now().format(CLOCK);
        System.out.println(" [CONTROLADOR] credenciales OK -> notificando a PERSISTENCIA (log) y VISTA (mensaje)");
        logDAO.log("LOGIN", username,
            "Exitoso — Acceso exitoso de '" + username + "' a las " + now);
        view.showMessage("Bienvenido, " + username + ". Abriendo banco...", true);
        openBank(username);
    }

    private void openBank(String username) {
        System.out.println(" [CONTROLADOR] Login OK -> instanciando BankController para '" + username + "'");
        view.setVisible(false);
        new BankController(this, username).show();
    }

    void backFromBank() {
        view.setVisible(true);
    }

    private void openRegister() {
        new RegisterController(this).show();
        view.setVisible(false);
    }

    void backFromRegister() {
        view.setVisible(true);
    }
}
