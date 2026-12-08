package view.admin;

import view.common.Ui;
import java.awt.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import javax.swing.*;

/** Month view showing how many shows each day has. */
public final class CalendarPanel extends JPanel {
    private final ToIntFunction<LocalDate> showCount;
    private final Consumer<LocalDate> onSelect;
    private YearMonth month = YearMonth.now();
    private LocalDate selected;

    CalendarPanel(ToIntFunction<LocalDate> showCount, Consumer<LocalDate> onSelect) {
        super(new BorderLayout());
        this.showCount = showCount;
        this.onSelect = onSelect;
        setPreferredSize(new Dimension(340, 300));
    }

    void clearSelection() {
        selected = null;
        redraw();
    }

    void redraw() {
        removeAll();
        JPanel top = new JPanel(new BorderLayout());
        top.add(Ui.button("<", () -> { month = month.minusMonths(1); redraw(); }), BorderLayout.WEST);
        top.add(new JLabel(month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + month.getYear(),
                SwingConstants.CENTER), BorderLayout.CENTER);
        top.add(Ui.button(">", () -> { month = month.plusMonths(1); redraw(); }), BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JPanel days = new JPanel(new GridLayout(0, 7, 2, 2));
        for (String day : new String[] {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"}) {
            days.add(new JLabel(day, SwingConstants.CENTER));
        }
        int offset = month.atDay(1).getDayOfWeek().getValue() % 7;
        for (int i = 0; i < offset; i++) {
            days.add(new JLabel());
        }
        for (int d = 1; d <= month.lengthOfMonth(); d++) {
            LocalDate date = month.atDay(d);
            int count = showCount.applyAsInt(date);
            JButton cell = new JButton("<html><center>" + d + (count > 0 ? "<br>(" + count + ")" : "") + "</center></html>");
            Ui.paintSeat(cell, date.equals(selected) ? Ui.NAVY : count > 0 ? Ui.BLUE : Ui.GREY);
            cell.addActionListener(e -> {
                selected = date;
                redraw();
                onSelect.accept(date);
            });
            days.add(cell);
        }
        add(days, BorderLayout.CENTER);
        revalidate();
        repaint();
    }
}
