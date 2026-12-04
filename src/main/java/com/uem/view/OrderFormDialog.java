package com.uem.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.Dimension;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import com.uem.model.Article;
import com.uem.model.Order;

/**
 * Formulario para crear un pedido o editarlo.
 *  - Crear: se escribe el ID y se pueden anadir/quitar articulos.
 *  - Editar: el ID, el nombre y el precio no se pueden cambiar; solo cantidad y descuento.
 */
public class OrderFormDialog extends JDialog {

    private static final int COL_NAME = 0;
    private static final int COL_QUANTITY = 1;
    private static final int COL_PRICE = 2;
    private static final int COL_DISCOUNT = 3;

    private final boolean editMode;
    private final Function<Order, String> validator;

    private final JTextField idField = new JTextField(12);
    private final DefaultTableModel tableModel;
    private final JTable table;

    private Order result;

    private OrderFormDialog(Frame owner, Order existing, Function<Order, String> validator) {
        super(owner, existing == null ? "New order" : "Edit order " + existing.getId(), true);
        this.editMode = existing != null;
        this.validator = validator;

        tableModel = new DefaultTableModel(
                new String[] {"Name", "Quantity", "Unit price", "Discount (%)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                // Al editar un pedido solo se pueden cambiar la cantidad y el descuento
                return !editMode || column == COL_QUANTITY || column == COL_DISCOUNT;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(24);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);

        if (editMode) {
            idField.setText(existing.getId());
            idField.setEditable(false);
            for (Article a : existing.getArticles()) {
                tableModel.addRow(new Object[] {
                        a.getNombre(), a.getCantidad(), a.getPrecio(), a.getDescuento()});
            }
        } else {
            addEmptyRow();
        }

        buildLayout();
        pack();
        setLocationRelativeTo(owner);
    }

    /** Muestra el formulario. Devuelve el pedido guardado, o null si se cancela. */
    public static Order show(Frame owner, Order existing, Function<Order, String> validator) {
        OrderFormDialog dialog = new OrderFormDialog(owner, existing, validator);
        dialog.setVisible(true);
        return dialog.result;
    }

    private void buildLayout() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Order ID:"));
        top.add(idField);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(480, 170));

        JPanel articleButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (!editMode) {
            JButton add = new JButton("Add article");
            add.addActionListener(e -> addEmptyRow());
            JButton remove = new JButton("Remove article");
            remove.addActionListener(e -> removeSelectedRow());
            articleButtons.add(add);
            articleButtons.add(remove);
        }

        JPanel mainButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton save = new JButton("Save");
        save.addActionListener(e -> onSave());
        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(e -> dispose());
        mainButtons.add(save);
        mainButtons.add(cancel);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(articleButtons, BorderLayout.WEST);
        bottom.add(mainButtons, BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout(0, 6));
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        content.add(top, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(save);
    }

    private void addEmptyRow() {
        tableModel.addRow(new Object[] {"", 1, 0.0, 0.0});
    }

    private void removeSelectedRow() {
        if (table.isEditing()) {
            table.getCellEditor().cancelCellEditing();
        }
        int row = table.getSelectedRow();
        if (row >= 0) {
            tableModel.removeRow(row);
        }
    }

    private void onSave() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
        try {
            Order order = buildOrder();
            String error = validator.apply(order);
            if (error != null) {
                showError(error);
                return;
            }
            result = order;
            dispose();
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    /** Construye el pedido a partir del formulario; lanza IllegalArgumentException si hay errores. */
    private Order buildOrder() {
        String id = idField.getText().trim();
        if (id.isEmpty()) {
            throw new IllegalArgumentException("The order ID cannot be empty.");
        }
        if (tableModel.getRowCount() == 0) {
            throw new IllegalArgumentException("The order needs at least one article.");
        }

        Order order = new Order(id);
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            int n = row + 1;
            String name = cell(row, COL_NAME);
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Row " + n + ": the name cannot be empty.");
            }
            int quantity = parseQuantity(cell(row, COL_QUANTITY), n);
            double price = parseNumber(cell(row, COL_PRICE), "unit price", n);
            double discount = parseNumber(cell(row, COL_DISCOUNT), "discount", n);
            if (price < 0) {
                throw new IllegalArgumentException("Row " + n + ": the unit price cannot be negative.");
            }
            if (discount < 0 || discount > 100) {
                throw new IllegalArgumentException("Row " + n + ": the discount must be between 0 and 100.");
            }
            order.addArticle(new Article(name, quantity, price, discount));
        }
        return order;
    }

    private String cell(int row, int col) {
        Object value = tableModel.getValueAt(row, col);
        return value == null ? "" : value.toString().trim();
    }

    private int parseQuantity(String text, int row) {
        try {
            int q = Integer.parseInt(text);
            if (q <= 0) {
                throw new IllegalArgumentException("Row " + row + ": the quantity must be greater than 0.");
            }
            return q;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Row " + row + ": the quantity must be a whole number.");
        }
    }

    private double parseNumber(String text, String field, int row) {
        try {
            return Double.parseDouble(text.replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Row " + row + ": the " + field + " must be a number.");
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Invalid data", JOptionPane.ERROR_MESSAGE);
    }
}
