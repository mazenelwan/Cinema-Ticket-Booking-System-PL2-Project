package view.common;

import controller.AppContext;
import java.awt.BorderLayout;
import javax.swing.*;
import model.User;

/** Profile management: everything except the ID can be edited. */
public final class ProfilePanel extends JPanel implements Refreshable {
    private final AppContext app;
    private final JLabel id = new JLabel();
    private final JLabel username = new JLabel();
    private final JLabel role = new JLabel();
    private final JTextField name = new JTextField(22);
    private final JTextField email = new JTextField(22);
    private final JPasswordField oldPassword = new JPasswordField(22);
    private final JPasswordField newPassword = new JPasswordField(22);

    public ProfilePanel(AppContext app) {
        super(new BorderLayout());
        this.app = app;
        JPanel box = new JPanel(new BorderLayout(0, 8));
        box.add(Ui.form("User ID", id, "Username", username, "Role", role, "Full name", name, "Email", email,
                "Current password", oldPassword, "New password (optional)", newPassword), BorderLayout.CENTER);
        box.add(Ui.row(Ui.button("Save changes", this::save)), BorderLayout.SOUTH);
        JPanel wrapper = new JPanel();
        wrapper.add(box);
        add(wrapper, BorderLayout.CENTER);
        refresh();
    }

    private void save() {
        if (Ui.run(this, () -> app.auth.updateProfile(name.getText(), email.getText(),
                oldPassword.getPassword(), newPassword.getPassword()))) {
            Ui.info(this, "Profile updated.");
            refresh();
        }
    }

    @Override
    public void refresh() {
        User user = app.auth.requireLogin();
        id.setText(user.getId());
        username.setText(user.getUsername());
        role.setText(user.getRole().name());
        name.setText(user.getName());
        email.setText(user.getEmail());
        oldPassword.setText("");
        newPassword.setText("");
    }
}
