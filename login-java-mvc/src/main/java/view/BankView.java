package view;

import model.Cuenta;
import util.Layer;
import util.LayerSwitch;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;

public class BankView extends JFrame {

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"CuentaID", "Titular", "Saldo"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable accountsTable = new JTable(tableModel);
    private final JLabel totalLabel    = new JLabel("Total en el sistema: 0.00");

    private final JButton transferWithTxButton    = new JButton("Transferir CON transacción");
    private final JButton transferWithoutTxButton = new JButton("Transferir SIN transacción");
    private final JButton cancelButton            = new JButton("Cancelar");
    private final JButton resetButton             = new JButton("Reset saldos");
    private final JButton logoutButton            = new JButton("Cerrar sesión");

    private final JTextArea logArea = new JTextArea(12, 50);
    private final JLabel messageLabel = new JLabel(" ");

    public BankView(String sessionUser, int origen, int destino, BigDecimal monto, int delaySeconds) {
        System.out.println("[VISTA] BankView() -> construyendo pantalla de banco para '" + sessionUser + "'");
        setTitle("Banco — CON vs SIN transacción (" + sessionUser + ")");
        setSize(640, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        buildUI(sessionUser, origen, destino, monto, delaySeconds);
        cancelButton.setEnabled(false);
    }

    private void buildUI(String sessionUser, int origen, int destino, BigDecimal monto, int delaySeconds) {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JPanel header = new JPanel(new BorderLayout());
        JLabel title = new JLabel("Demo: misma operación, CON y SIN transacción");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        header.add(title, BorderLayout.WEST);
        JPanel right = new JPanel();
        right.add(new JLabel("Sesión: " + sessionUser));
        right.add(logoutButton);
        header.add(right, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(6, 6));

        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("Estado de las cuentas"));
        JScrollPane tableScroll = new JScrollPane(accountsTable);
        tableScroll.setPreferredSize(new Dimension(600, 110));
        tablePanel.add(tableScroll, BorderLayout.CENTER);

        JPanel tableFooter = new JPanel(new BorderLayout());
        totalLabel.setFont(totalLabel.getFont().deriveFont(Font.BOLD));
        tableFooter.add(totalLabel, BorderLayout.WEST);
        JPanel resetWrap = new JPanel();
        resetWrap.add(resetButton);
        tableFooter.add(resetWrap, BorderLayout.EAST);
        tablePanel.add(tableFooter, BorderLayout.SOUTH);
        center.add(tablePanel, BorderLayout.NORTH);

        JPanel actionPanel = new JPanel(new BorderLayout());
        actionPanel.setBorder(BorderFactory.createTitledBorder("Operación (valores fijos)"));
        JLabel info = new JLabel(
            "<html><center>Restar <b>" + monto + "</b> a la cuenta <b>" + origen + "</b>"
            + " y sumarla a la cuenta <b>" + destino + "</b>"
            + "<br>Delay de <b>" + delaySeconds + " s</b> entre los dos UPDATE"
            + " (ventana para pulsar Cancelar)</center></html>");
        info.setHorizontalAlignment(SwingConstants.CENTER);
        actionPanel.add(info, BorderLayout.NORTH);

        JPanel buttonsGrid = new JPanel(new GridLayout(3, 1, 5, 5));
        buttonsGrid.add(transferWithTxButton);
        buttonsGrid.add(transferWithoutTxButton);
        buttonsGrid.add(cancelButton);
        actionPanel.add(buttonsGrid, BorderLayout.CENTER);

        messageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        actionPanel.add(messageLabel, BorderLayout.SOUTH);

        center.add(actionPanel, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        JPanel logPanel = new JPanel(new BorderLayout());
        logPanel.setBorder(BorderFactory.createTitledBorder("Log"));
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        logPanel.add(new JScrollPane(logArea), BorderLayout.CENTER);
        root.add(logPanel, BorderLayout.SOUTH);

        setContentPane(root);
    }

    public void renderCuentas(List<Cuenta> cuentas, BigDecimal total) {
        if (!LayerSwitch.isEnabled(Layer.VISTA)) {
            System.out.println("[VISTA DESHABILITADA] no se pinta la tabla");
            return;
        }
        tableModel.setRowCount(0);
        for (Cuenta c : cuentas) {
            tableModel.addRow(new Object[]{c.getId(), c.getTitular(), c.getSaldo()});
        }
        totalLabel.setText("Total en el sistema: " + total);
    }

    public JButton getTransferWithTxButton()    { return transferWithTxButton; }
    public JButton getTransferWithoutTxButton() { return transferWithoutTxButton; }
    public JButton getCancelButton()            { return cancelButton; }
    public JButton getResetButton()             { return resetButton; }
    public JButton getLogoutButton()            { return logoutButton; }

    public void setBusy(boolean busy) {
        transferWithTxButton.setEnabled(!busy);
        transferWithoutTxButton.setEnabled(!busy);
        cancelButton.setEnabled(busy);
        resetButton.setEnabled(!busy);
    }

    public void appendLog(String line) {
        logArea.append(line + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    public void showMessage(String text, boolean success) {
        if (!LayerSwitch.isEnabled(Layer.VISTA)) {
            System.out.println("[VISTA DESHABILITADA] mensaje suprimido: " + text);
            return;
        }
        messageLabel.setText(text);
        messageLabel.setForeground(success ? new Color(20, 110, 50) : new Color(160, 30, 30));
    }
}
