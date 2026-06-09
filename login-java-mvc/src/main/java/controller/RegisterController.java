package controller;

import model.EventLogDAO;
import model.User;
import model.UserDAO;
import util.EmailValidator;
import util.Layer;
import util.LayerDisabledException;
import util.LayerSwitch;
import view.RegisterView;
import org.mindrot.jbcrypt.BCrypt;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class RegisterController {

    private static final String SIMULATED_IP = "192.168.0.100";
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final RegisterView    view    = new RegisterView();
    private final UserDAO         userDAO = new UserDAO();
    private final EventLogDAO     logDAO  = new EventLogDAO();
    private final LoginController parent;

    public RegisterController(LoginController parent) {
        this.parent = parent;
        view.getRegisterButton().addActionListener(e -> safeRun(this::attemptRegister));
        view.getBackLink().addActionListener(e -> safeRun(this::goBack));
    }

    private void safeRun(Runnable action) {
        try {
            LayerSwitch.ensureEnabled(Layer.CONTROLADOR);
            action.run();
        } catch (LayerDisabledException ex) {
            String msg = "Operacion bloqueada -> capa " + ex.getLayer() + " deshabilitada";
            System.err.println("    !!! " + msg);
            if (LayerSwitch.isEnabled(Layer.VISTA)) {
                view.showMessage("[" + ex.getLayer() + " deshabilitada] " + ex.getMessage(), false);
            }
        }
    }

    public void show() {
        view.setVisible(true);
    }

    private void attemptRegister() {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA CONTROLADOR (registro)
        System.out.println(" [CONTROLADOR] RegisterController.attemptRegister() -> leyendo datos de la VISTA");
        String username = view.getUsername();
        String email    = view.getEmail();
        String password = view.getPassword();

        if (username.isEmpty()) {
            logDAO.log("REGISTRO", "(vacío)", "Fallo — falta nombre de usuario");
            view.showMessage("Indica un nombre de usuario.", false);
            return;
        }

        if (!EmailValidator.isValid(email)) {
            logDAO.log("REGISTRO", username, "Fallo (correo inválido)");
            view.showMessage("El correo debe incluir @ y un punto en el dominio (ej. usuario@correo.com).", false);
            return;
        }

        if (password.length() < 6) {
            logDAO.log("REGISTRO", username, "Fallo (contraseña insuficiente: mínimo 6 caracteres)");
            view.showMessage("La contraseña debe tener al menos 6 caracteres.", false);
            return;
        }

        if (userDAO.exists(username)) {
            logDAO.log("REGISTRO", username, "Fallo (usuario ya existe)");
            view.showMessage("Ese nombre de usuario ya está registrado.", false);
            return;
        }

        System.out.println(" [CONTROLADOR] validaciones OK -> generando hash BCrypt y creando entidad de DOMINIO");
        String hash = BCrypt.hashpw(password, BCrypt.gensalt());
        userDAO.insert(new User(username, email, hash));

        String now = LocalTime.now().format(CLOCK);
        logDAO.log("REGISTRO", username,
            "Exitoso — Usuario '" + username + "' se registró exitosamente desde IP "
            + SIMULATED_IP + " (simulada) a las " + now);

        view.showMessage("Cuenta creada. Ya puedes iniciar sesión con «" + username + "».", true);
        view.clearAll();
    }

    private void goBack() {
        view.dispose();
        parent.backFromRegister();
    }
}
