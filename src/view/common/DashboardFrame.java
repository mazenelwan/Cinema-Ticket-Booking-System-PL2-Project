package view.common;

import view.LoginFrame;
import controller.AppContext;
import java.awt.BorderLayout;
import javax.swing.*;

/** Common frame of both dashboards: header, tabs and logout. */
@SuppressWarnings("this-escape")   // standard Swing constructor setup
public abstract class DashboardFrame extends JFrame {
    protected final AppContext app;
    protected final JTabbedPane tabs = new JTabbedPane();

    protected DashboardFrame(AppContext app, String title) {
        super("Cinema Ticket Booking - " + title);
        this.app = app;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        add(Ui.header(title + "  |  " + app.auth.getCurrentUser().getName(),
                Ui.button("Logout", this::logout)), BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        tabs.addChangeListener(e -> refreshCurrentTab());
        setSize(1050, 700);
        setLocationRelativeTo(null);
    }

    protected void refreshCurrentTab() {
        if (tabs.getSelectedComponent() instanceof Refreshable) {
            Ui.run(this, ((Refreshable) tabs.getSelectedComponent())::refresh);
        }
    }

    private void logout() {
        app.auth.logout();
        dispose();
        new LoginFrame(app).setVisible(true);
    }
}
