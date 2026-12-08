package view.admin;

import view.common.Ui;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JPanel;

/** Small horizontal bar chart drawn with Java2D (no chart library needed). */
public final class BarChart extends JPanel {
    private final String title;
    private final Map<String, Double> values = new LinkedHashMap<>();

    BarChart(String title) {
        this.title = title;
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(450, 220));
    }

    void setValues(Map<String, Double> data) {
        values.clear();
        values.putAll(data);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Ui.NAVY);
        g.setFont(getFont().deriveFont(Font.BOLD, 14f));
        g.drawString(title, 12, 20);
        g.setFont(getFont().deriveFont(12f));
        if (values.isEmpty()) {
            g.drawString("No sales in this period.", 12, 50);
        }
        double max = values.values().stream().mapToDouble(Double::doubleValue).max().orElse(1);
        int y = 36;
        for (Map.Entry<String, Double> entry : values.entrySet()) {
            String label = entry.getKey().length() > 20 ? entry.getKey().substring(0, 19) + "..." : entry.getKey();
            g.setColor(Color.DARK_GRAY);
            g.drawString(label, 12, y + 15);
            int width = (int) Math.max(2, (getWidth() - 230) * entry.getValue() / max);
            g.setColor(Ui.BLUE);
            g.fillRect(150, y + 2, width, 18);
            g.setColor(Color.DARK_GRAY);
            g.drawString(String.format("%,.0f", entry.getValue()), 156 + width, y + 15);
            y += 26;
        }
        g.dispose();
    }
}
