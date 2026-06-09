package view;

import util.Layer;
import util.LayerSwitch;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

public class LoginView extends JFrame {

    private final JTextField     usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JButton        loginButton   = new JButton("Entrar");
    private final JButton        registerLink  = new JButton("¿No tienes cuenta? Regístrate");
    private final JLabel         messageLabel  = new JLabel(" ");

    public LoginView() {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA VISTA (construccion de la ventana)
        System.out.println("[VISTA] LoginView() -> construyendo ventana de login");
        setTitle("Iniciar sesión");
        setSize(440, 470);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        buildUI();
    }

    private void buildUI() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        JLabel title = new JLabel("Iniciar sesión");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        panel.add(title, c);

        c.gridwidth = 1;
        c.gridx = 0; c.gridy = 1; panel.add(new JLabel("Usuario:"), c);
        c.gridx = 1;              panel.add(usernameField, c);

        c.gridx = 0; c.gridy = 2; panel.add(new JLabel("Contraseña:"), c);
        c.gridx = 1;              panel.add(passwordField, c);

        c.gridx = 0; c.gridy = 3; c.gridwidth = 2;
        panel.add(loginButton, c);

        c.gridy = 4;
        messageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(messageLabel, c);

        c.gridy = 5;
        registerLink.setBorderPainted(false);
        registerLink.setContentAreaFilled(false);
        registerLink.setFocusPainted(false);
        registerLink.setForeground(new Color(40, 70, 180));
        registerLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        panel.add(registerLink, c);

        c.gridy = 6;
        panel.add(new JSeparator(), c);

        c.gridy = 7;
        panel.add(buildLayerSwitchPanel(), c);

        setContentPane(panel);
        getRootPane().setDefaultButton(loginButton);
    }

    private JPanel buildLayerSwitchPanel() {
        JPanel p = new JPanel(new GridLayout(2, 2, 6, 2));
        p.setBorder(BorderFactory.createTitledBorder("Capas activas (desmarca para romper la cadena)"));
        p.add(makeLayerCheckbox(Layer.VISTA));
        p.add(makeLayerCheckbox(Layer.CONTROLADOR));
        p.add(makeLayerCheckbox(Layer.DOMINIO));
        p.add(makeLayerCheckbox(Layer.PERSISTENCIA));
        return p;
    }

    private JCheckBox makeLayerCheckbox(Layer layer) {
        JCheckBox cb = new JCheckBox(layer.name(), LayerSwitch.isEnabled(layer));
        cb.addActionListener(e -> {
            if (cb.isSelected()) LayerSwitch.enable(layer);
            else                 LayerSwitch.disable(layer);
        });
        return cb;
    }

    public String getUsername() {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA VISTA (controlador pide datos a la vista)
        LayerSwitch.ensureEnabled(Layer.VISTA);
        String value = usernameField.getText().trim();
        System.out.println("[VISTA] getUsername() -> entregando '" + value + "' al controlador");
        return value;
    }

    public String getPassword() {
        LayerSwitch.ensureEnabled(Layer.VISTA);
        return new String(passwordField.getPassword());
    }

    public JButton getLoginButton()   { return loginButton; }
    public JButton getRegisterLink()  { return registerLink; }

    public void showMessage(String text, boolean success) {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA VISTA (controlador devuelve resultado a la vista)
        if (!LayerSwitch.isEnabled(Layer.VISTA)) {
            System.out.println("[VISTA DESHABILITADA] mensaje suprimido: " + text);
            return;
        }
        System.out.println("[VISTA] showMessage(success=" + success + ") -> pintando mensaje en pantalla");
        messageLabel.setText(text);
        messageLabel.setForeground(success ? new Color(20, 110, 50) : new Color(160, 30, 30));
    }

    public void clearPassword() { passwordField.setText(""); }
}
