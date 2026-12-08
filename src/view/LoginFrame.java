package view;

import view.admin.AdminDashboard;
import view.common.Ui;
import view.customer.CustomerDashboard;
import controller.AppContext;
import java.awt.*;
import java.util.Arrays;
import javax.swing.*;
import model.Role;
import model.User;

/** Entry screen; routes each role to its own dashboard. */
public final class LoginFrame extends JFrame {
    private final AppContext app;
    private final JTextField username = new JTextField(18);
    private final JPasswordField password = new JPasswordField(18);

    public LoginFrame(AppContext app) {
        super("Cinema Ticket Booking - Login");
        this.app = app;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        add(Ui.header("Cinema Ticket Booking System"), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setBorder(BorderFactory.createEmptyBorder(24, 40, 24, 40));
        center.add(Ui.form("Username", username, "Password", password), BorderLayout.CENTER);
        JButton login = Ui.button("Login", this::login);
        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.add(login);
        buttons.add(Ui.button("Register", () -> new RegistrationDialog(this, app).setVisible(true)));
        center.add(buttons, BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        getRootPane().setDefaultButton(login);
        pack();
        setMinimumSize(new Dimension(440, getHeight()));
        setLocationRelativeTo(null);
    }

    private void login() {
        char[] secret = password.getPassword();
        Ui.run(this, () -> {
            User user = app.auth.login(username.getText(), secret);
            JFrame next = user.getRole() == Role.ADMIN ? new AdminDashboard(app) : new CustomerDashboard(app);
            dispose();
            next.setVisible(true);
        });
        Arrays.fill(secret, '\0');
        password.setText("");
    }
}
