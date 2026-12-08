package view.admin;

import view.common.Refreshable;
import view.common.Ui;
import controller.AppContext;
import controller.ReportGenerator;
import controller.ReportGenerator.GroupBy;
import controller.ReportGenerator.Row;
import java.awt.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.swing.*;
import util.Formats;

/** Admin analytics: booking reports, revenue and popular movies. */
public final class ReportsView extends JPanel implements Refreshable {
    private final AppContext app;
    private final JTextField from = new JTextField(LocalDate.now().minusDays(30).toString(), 9);
    private final JTextField to = new JTextField(LocalDate.now().toString(), 9);
    private final JComboBox<GroupBy> groupBy = new JComboBox<>(GroupBy.values());
    private final JTable report = Ui.table("Movie / Show / Date", "Tickets sold", "Revenue");
    private final JTable popular = Ui.table("Rank", "Movie", "Tickets sold", "Revenue");
    private final JLabel summary = new JLabel();
    private final BarChart revenueChart = new BarChart("Revenue by movie (EGP)");
    private final BarChart ticketChart = new BarChart("Popular movies (tickets)");
    private List<Row> rows = new ArrayList<>();

    ReportsView(AppContext app) {
        super(new BorderLayout(8, 8));
        this.app = app;
        JPanel top = new JPanel(new BorderLayout());
        top.add(Ui.row(new JLabel("From"), from, new JLabel("To"), to, new JLabel("Group by"), groupBy,
                Ui.button("Generate", () -> Ui.run(this, this::refresh)),
                Ui.button("Export CSV", this::export)), BorderLayout.NORTH);
        summary.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        summary.setFont(summary.getFont().deriveFont(Font.BOLD, 14f));
        top.add(summary, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        JTabbedPane tables = new JTabbedPane();
        tables.addTab("Booking & revenue report", new JScrollPane(report));
        tables.addTab("Popular movies", new JScrollPane(popular));
        add(tables, BorderLayout.CENTER);

        JPanel charts = new JPanel(new GridLayout(1, 2, 8, 0));
        charts.add(revenueChart);
        charts.add(ticketChart);
        add(charts, BorderLayout.SOUTH);
        groupBy.addActionListener(e -> Ui.run(this, this::refresh));
        refresh();
    }

    /** A blank date field means "no limit". */
    private static LocalDate date(JTextField field) {
        return field.getText().trim().isEmpty() ? null : Formats.parseDate(field.getText());
    }

    @Override
    public void refresh() {
        LocalDate start = date(from);
        LocalDate end = date(to);
        rows = app.reports.salesReport((GroupBy) groupBy.getSelectedItem(), start, end);
        Ui.fill(report, rows, r -> new Object[] {r.label, r.tickets, Formats.money(r.revenue)});

        List<Row> ranked = app.reports.popularMovies(start, end);
        Ui.fill(popular, ranked, r -> new Object[] {
                ranked.indexOf(r) + 1, r.label, r.tickets, Formats.money(r.revenue)});

        summary.setText("Revenue: " + Formats.money(app.reports.revenue(start, end))
                + "    Tickets sold: " + ranked.stream().mapToInt(r -> r.tickets).sum()
                + "    Bookings created: " + app.reports.statusCounts(start, end).entrySet().stream()
                        .map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining(", ")));

        Map<String, Double> money = new LinkedHashMap<>();
        Map<String, Double> count = new LinkedHashMap<>();
        ranked.stream().limit(6).forEach(r -> {
            money.put(r.label, r.revenue.doubleValue());
            count.put(r.label, (double) r.tickets);
        });
        revenueChart.setValues(money);
        ticketChart.setValues(count);
    }

    private void export() {
        if (!Ui.run(this, this::refresh)) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("report.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION
                || chooser.getSelectedFile().exists() && !Ui.confirm(this, "Replace the existing file?")) {
            return;
        }
        List<String> lines = new ArrayList<>();
        lines.add("﻿Label,Tickets,Revenue");
        rows.forEach(r -> lines.add(ReportGenerator.csvLine(r)));
        try {
            Files.write(chooser.getSelectedFile().toPath(), lines, StandardCharsets.UTF_8);
            Ui.info(this, "Report saved.");
        } catch (IOException e) {
            Ui.info(this, "Could not save the report: " + e.getMessage());
        }
    }
}
