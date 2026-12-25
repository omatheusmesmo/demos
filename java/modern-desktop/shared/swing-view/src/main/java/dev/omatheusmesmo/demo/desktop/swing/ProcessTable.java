package dev.omatheusmesmo.demo.desktop.swing;

import dev.omatheusmesmo.demo.desktop.JavaProcess;
import java.util.List;
import javax.swing.table.AbstractTableModel;

final class ProcessTable extends AbstractTableModel {

    private static final String[] COLUMNS = {"PID", "Application", "Memory (MB)", "CPU %", "Threads"};

    private List<JavaProcess> rows = List.of();

    void show(List<JavaProcess> processes) {
        boolean sameSize = processes.size() == rows.size();
        rows = processes;
        if (sameSize && !rows.isEmpty()) {
            fireTableRowsUpdated(0, rows.size() - 1);
        } else {
            fireTableDataChanged();
        }
    }

    JavaProcess at(int row) {
        return rows.get(row);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return column == 1 ? String.class : Number.class;
    }

    @Override
    public Object getValueAt(int row, int column) {
        JavaProcess process = rows.get(row);
        return switch (column) {
            case 0 -> process.pid();
            case 1 -> process.name();
            case 2 -> process.memoryMb();
            case 3 -> process.cpuPercent();
            default -> process.threads();
        };
    }
}
