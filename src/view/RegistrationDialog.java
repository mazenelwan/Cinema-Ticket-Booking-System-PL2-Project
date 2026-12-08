package view;

import view.common.Ui;
import controller.AppContext;
import java.awt.*;
import javax.swing.*;

/** Creates a new customer account. */
public final class RegistrationDialog extends JDialog {
    RegistrationDialog(JFrame owner, AppContext app) {
        super(owner, "Register", true);
        JTextField username = new JTextField(18);
        JTextField name = new JTextField(18);
        JTextField email = new JTextField(18);
        JPasswordField password = new JPasswordField(18);
        add(Ui.form("Username", username, "Full name", name, "Email", email, "Password", password),
                BorderLayout.CENTER);
        JButton create = Ui.button("Create account", () -> {
            if (Ui.run(this, () -> app.auth.register(
                    username.getText(), name.getText(), email.getText(), password.getPassword()))) {
                Ui.info(this, "Account created. You can log in now.");
                dispose();
            }
        });
        add(Ui.row(create, Ui.button("Cancel", this::dispose)), BorderLayout.SOUTH);
        getRootPane().setDefaultButton(create);
        pack();
        setLocationRelativeTo(owner);
    }
}
