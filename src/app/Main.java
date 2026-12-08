package app;

import controller.AppContext;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Clock;
import java.time.LocalDateTime;
import javax.swing.*;
import storage.DataStore;
import storage.DemoData;
import view.LoginFrame;

/** Entry point. Optional argument: the data folder (default "data"). */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        Path folder = Paths.get(args.length > 0 ? args[0] : "data");
        SwingUtilities.invokeLater(() -> start(folder));
    }

    private static void start(Path folder) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            UIManager.put("swing.boldMetal", Boolean.FALSE);
            DataStore store = new DataStore(folder);
            if (store.isEmpty()) {
                DemoData.seed(store, LocalDateTime.now());
            }
            new LoginFrame(new AppContext(store, Clock.systemDefaultZone())).setVisible(true);
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "The application could not start:\n" + e.getMessage(),
                    "Startup error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}
