package com.tcgmanager.presentation;

import com.tcgmanager.application.AuthService;
import com.tcgmanager.application.Session;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.WindowConstants;

/** FR-1 / FR-4: the first screen: log in (optionally remembering this device) or create a collector account. */
public class LoginScreen extends JFrame {
    private final AuthService auth;
    private final Consumer<Session> onLogin;
    private final JTextField username = new JTextField(18);
    private final JPasswordField password = new JPasswordField(18);
    private final JCheckBox remember = new JCheckBox("Remember me on this device");
    private final JLabel status = new JLabel(" ");

    public LoginScreen(AuthService auth, Consumer<Session> onLogin) {
        super("Trading Card Collection Manager");
        this.auth = auth;
        this.onLogin = onLogin;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;

        JLabel title = new JLabel("Log in");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        form.add(title, c);
        c.gridwidth = 1;
        c.gridy = 1; form.add(new JLabel("Username"), c);
        c.gridx = 1; form.add(username, c);
        c.gridx = 0; c.gridy = 2; form.add(new JLabel("Password"), c);
        c.gridx = 1; form.add(password, c);
        c.gridx = 1; c.gridy = 3; form.add(remember, c);

        JButton login = new JButton("Log in");
        JButton register = new JButton("Create account…");
        JPanel buttons = new JPanel();
        buttons.add(login);
        buttons.add(register);
        c.gridx = 0; c.gridy = 4; c.gridwidth = 2; c.anchor = GridBagConstraints.CENTER;
        form.add(buttons, c);
        status.setForeground(new Color(0xB0, 0x20, 0x20));
        c.gridy = 5;
        form.add(status, c);

        login.addActionListener(e -> doLogin());
        password.addActionListener(e -> doLogin());
        register.addActionListener(e -> doRegister());
        getRootPane().setDefaultButton(login);

        add(form, BorderLayout.CENTER);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void doLogin() {
        try {
            Session s = auth.login(username.getText(), new String(password.getPassword()), remember.isSelected());
            password.setText("");
            dispose();
            onLogin.accept(s);
        } catch (SecurityException | IllegalArgumentException ex) {
            status.setText(ex.getMessage());
            password.setText("");
        }
    }

    private void doRegister() {
        JTextField name = new JTextField(username.getText(), 18);
        JPasswordField pw = new JPasswordField(18);
        JPasswordField confirm = new JPasswordField(18);
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 3, 3, 3);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0; p.add(new JLabel("Username"), c);
        c.gridx = 1; p.add(name, c);
        c.gridx = 0; c.gridy = 1; p.add(new JLabel("Password (8+ characters)"), c);
        c.gridx = 1; p.add(pw, c);
        c.gridx = 0; c.gridy = 2; p.add(new JLabel("Confirm password"), c);
        c.gridx = 1; p.add(confirm, c);
        while (true) {
            int r = JOptionPane.showConfirmDialog(this, p, "Create a collector account",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (r != JOptionPane.OK_OPTION) return;
            String a = new String(pw.getPassword());
            if (!a.equals(new String(confirm.getPassword()))) {
                JOptionPane.showMessageDialog(this, "The passwords do not match.", "Create account", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            try {
                auth.register(name.getText(), a);
                username.setText(name.getText().trim());
                password.setText("");
                status.setForeground(new Color(0x2E, 0x7D, 0x32));
                status.setText("Account created. Log in to start your collection.");
                password.requestFocusInWindow();
                return;
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Create account", JOptionPane.WARNING_MESSAGE);
            }
        }
    }
}
