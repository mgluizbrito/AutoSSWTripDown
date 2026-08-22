package io.github.mgluizbrito.view;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

public class StatusTableCellRenderer extends DefaultTableCellRenderer {

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {
        Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

        if (value != null) {
            String statusStr = value.toString();

            if (statusStr.startsWith("Baixado")) {
                c.setForeground(new Color(16, 185, 129)); // Green
                c.setFont(c.getFont().deriveFont(Font.BOLD));
            } else if (statusStr.startsWith("Processando")) {
                c.setForeground(new Color(37, 99, 235)); // Blue
                c.setFont(c.getFont().deriveFont(Font.BOLD));
            } else if (statusStr.startsWith("Erro")) {
                c.setForeground(new Color(225, 29, 72)); // Red
                c.setFont(c.getFont().deriveFont(Font.BOLD));
            } else if (statusStr.startsWith("Cancelado")) {
                c.setForeground(new Color(217, 119, 6)); // Orange
                c.setFont(c.getFont().deriveFont(Font.BOLD));
            } else {
                c.setForeground(new Color(100, 116, 139)); // Slate gray for Pendente
                c.setFont(c.getFont().deriveFont(Font.PLAIN));
            }
        }

        if (isSelected) {
            c.setBackground(table.getSelectionBackground());
        } else {
            c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
        }

        setHorizontalAlignment(SwingConstants.CENTER);
        return c;
    }
}
