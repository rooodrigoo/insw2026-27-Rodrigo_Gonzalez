package com.uem.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.net.URL;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

import com.uem.model.Article;
import com.uem.model.Order;

public class OrderView extends JFrame {

    public static final String[] CURRENCIES = {"EUR", "USD", "GBP"};

    private JTextField searchField = new JTextField(10);
    private JButton searchButton = new JButton("Search");
    private JComboBox<String> currencyBox = new JComboBox<>(CURRENCIES);

    private DefaultListModel<String> listModel = new DefaultListModel<>();
    private JList<String> orderList = new JList<>(listModel);

    private JButton newButton = new JButton("New order");
    private JButton editButton = new JButton("Edit");
    private JButton deleteButton = new JButton("Delete");

    private JTextArea resultArea = new JTextArea(12, 40);

    public OrderView() {
        setTitle("Order Management");

        // El icono se carga desde el classpath, para que funcione tambien dentro del JAR
        URL iconUrl = OrderView.class.getResource("/app.png");
        if (iconUrl != null) {
            setIconImage(new ImageIcon(iconUrl).getImage());
        }

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // Arriba: buscador y moneda
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Order ID:"));
        top.add(searchField);
        top.add(searchButton);
        top.add(currencyBox);
        add(top, BorderLayout.NORTH);

        // Izquierda: lista con los IDs de todos los pedidos
        orderList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane listScroll = new JScrollPane(orderList);
        listScroll.setPreferredSize(new Dimension(110, 200));
        JPanel left = new JPanel(new BorderLayout(0, 4));
        left.add(new JLabel("Orders"), BorderLayout.NORTH);
        left.add(listScroll, BorderLayout.CENTER);
        add(left, BorderLayout.WEST);

        // Centro: detalle del pedido
        resultArea.setEditable(false);
        resultArea.setText("Select an order from the list or search by ID.");
        add(new JScrollPane(resultArea), BorderLayout.CENTER);

        // Abajo: acciones
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(newButton);
        bottom.add(editButton);
        bottom.add(deleteButton);
        add(bottom, BorderLayout.SOUTH);

        setOrderActionsEnabled(false);

        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ---------- Buscador y moneda ----------

    public String getSearchId() {
        return searchField.getText();
    }

    public JButton getSearchButton() {
        return searchButton;
    }

    public JComboBox<String> getCurrencyBox() {
        return currencyBox;
    }

    public String getSelectedCurrency() {
        return (String) currencyBox.getSelectedItem();
    }

    // ---------- Lista de pedidos ----------

    public JList<String> getOrderList() {
        return orderList;
    }

    /** Sustituye el contenido de la lista (esto deja la lista sin seleccion). */
    public void setOrderIds(List<String> ids) {
        listModel.clear();
        for (String id : ids) {
            listModel.addElement(id);
        }
    }

    /** ID del pedido seleccionado en la lista, o null si no hay ninguno. */
    public String getSelectedOrderId() {
        return orderList.getSelectedValue();
    }

    public void selectOrderId(String id) {
        orderList.setSelectedValue(id, true);
    }

    public void clearSelection() {
        orderList.clearSelection();
    }

    // ---------- Botones ----------

    public JButton getNewButton() {
        return newButton;
    }

    public JButton getEditButton() {
        return editButton;
    }

    public JButton getDeleteButton() {
        return deleteButton;
    }

    /** Editar y borrar solo tienen sentido si hay un pedido seleccionado. */
    public void setOrderActionsEnabled(boolean enabled) {
        editButton.setEnabled(enabled);
        deleteButton.setEnabled(enabled);
    }

    // ---------- Dialogos ----------

    /**
     * Abre el formulario de pedido. Con existing = null crea uno nuevo; si no, edita ese.
     * El validador devuelve un mensaje de error, o null si el pedido es valido.
     * Devuelve el pedido rellenado, o null si se cancela.
     */
    public Order showOrderForm(Order existing, Function<Order, String> validator) {
        return OrderFormDialog.show(this, existing, validator);
    }

    public boolean confirm(String message) {
        int option = JOptionPane.showConfirmDialog(this, message, "Confirm",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return option == JOptionPane.YES_OPTION;
    }

    public void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // ---------- Detalle del pedido ----------

    private static String symbolOf(String currency) {
        switch (currency) {
            case "USD": return "$";
            case "GBP": return "£";
            default: return "€";
        }
    }

    /** Muestra el pedido con todos los importes convertidos a la moneda elegida. */
    public void displayOrder(Order order, String currency, double rate, String rateInfo) {
        String s = symbolOf(currency);
        StringBuilder sb = new StringBuilder();
        sb.append("Order ").append(order.getId()).append(":\n");
        for (Article a : order.getArticles()) {
            sb.append(a.getNombre())
              .append(" x").append(a.getCantidad())
              .append(" @ ").append(money(a.getPrecio() * rate, s))
              .append(" (discount ").append(a.getDescuento()).append("%)")
              .append(" = ").append(money(a.getDiscountedAmount() * rate, s)).append("\n");
        }
        sb.append("Gross total: ").append(money(order.getGrossTotal() * rate, s)).append("\n");
        sb.append("Discounted total: ").append(money(order.getDiscountedTotal() * rate, s)).append("\n");
        if (rateInfo != null && !rateInfo.isEmpty()) {
            sb.append("\n").append(rateInfo).append("\n");
        }
        resultArea.setText(sb.toString());
    }

    private static String money(double value, String symbol) {
        return String.format(Locale.US, "%.2f%s", value, symbol);
    }

    public void displayMessage(String message) {
        resultArea.setText(message);
    }
}