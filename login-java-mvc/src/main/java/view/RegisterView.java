package view;

import util.Layer;
import util.LayerSwitch;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class RegisterView extends JFrame {

    private final JTextField     usernameField  = new JTextField(20);
    private final JTextField     emailField     = new JTextField(20);
    private final JPasswordField passwordField  = new JPasswordField(20);
    private final JButton        registerButton = new JButton("Crear cuenta");
    private final JButton        backLink       = new JButton("Volver al login");
    private final JLabel         messageLabel   = new JLabel(" ");

    public RegisterView() {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA VISTA (construccion ventana registro)
        System.out.println("[VISTA] RegisterView() -> construyendo ventana de registro");
        setTitle("Registro");
        setSize(400, 340);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        buildUI();
    }

    private void buildUI() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        JLabel title = new JLabel("Crear cuenta");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        panel.add(title, c);

        c.gridwidth = 1;
        c.gridx = 0; c.gridy = 1; panel.add(new JLabel("Usuario:"), c);
        c.gridx = 1;              panel.add(usernameField, c);

        c.gridx = 0; c.gridy = 2; panel.add(new JLabel("Correo:"), c);
        c.gridx = 1;              panel.add(emailField, c);

        c.gridx = 0; c.gridy = 3; panel.add(new JLabel("Contraseña:"), c);
        c.gridx = 1;              panel.add(passwordField, c);

        c.gridx = 0; c.gridy = 4; c.gridwidth = 2;
        panel.add(registerButton, c);

        c.gridy = 5;
        messageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(messageLabel, c);

        c.gridy = 6;
        backLink.setBorderPainted(false);
        backLink.setContentAreaFilled(false);
        backLink.setFocusPainted(false);
        backLink.setForeground(new Color(40, 70, 180));
        backLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        panel.add(backLink, c);

        setContentPane(panel);
        getRootPane().setDefaultButton(registerButton);
    }

    public String getUsername() {
        LayerSwitch.ensureEnabled(Layer.VISTA);
        return usernameField.getText().trim();
    }
    public String getEmail() {
        LayerSwitch.ensureEnabled(Layer.VISTA);
        return emailField.getText().trim();
    }
    public String getPassword() {
        LayerSwitch.ensureEnabled(Layer.VISTA);
        return new String(passwordField.getPassword());
    }
    public JButton getRegisterButton()  { return registerButton; }
    public JButton getBackLink()        { return backLink; }

    public void showMessage(String text, boolean success) {
        // ★ PUNTO DE INTERRUPCIÓN — CAPA VISTA (RegisterController -> vista)
        if (!LayerSwitch.isEnabled(Layer.VISTA)) {
            System.out.println("[VISTA DESHABILITADA] mensaje (registro) suprimido: " + text);
            return;
        }
        System.out.println("[VISTA] RegisterView.showMessage(success=" + success + ") -> pintando mensaje");
        messageLabel.setText(text);
        messageLabel.setForeground(success ? new Color(20, 110, 50) : new Color(160, 30, 30));
    }

    public void clearAll() {
        usernameField.setText("");
        emailField.setText("");
        passwordField.setText("");
    }
}
