package com.uem.controller;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.uem.model.Article;
import com.uem.model.Order;
import com.uem.service.ExchangeRateService;
import com.uem.service.OrderRepository;
import com.uem.view.OrderView;

public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    // Atributo de clase OrderView
    OrderView view;
    // Lista de orders (en memoria; se guarda en el JSON con cada cambio)
    List<Order> orders;
    // Servicio que da el tipo de cambio
    ExchangeRateService rates;
    // Guarda los pedidos en el fichero JSON
    OrderRepository repository;
    // Pedido que se esta mostrando ahora (null si no hay ninguno)
    private Order currentOrder;

    public OrderController(OrderView view, List<Order> orders,
                           ExchangeRateService rates, OrderRepository repository) {
        this.view = view;
        this.orders = orders;
        this.rates = rates;
        this.repository = repository;

        view.getSearchButton().addActionListener(e -> searchOrder());
        // Al cambiar la moneda en el desplegable, se actualiza el pedido mostrado
        view.getCurrencyBox().addActionListener(e -> showCurrentOrder());
        // Al pulsar un ID de la lista, se muestra su detalle
        view.getOrderList().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onSelectionChanged();
            }
        });
        view.getNewButton().addActionListener(e -> createOrder());
        view.getEditButton().addActionListener(e -> editOrder());
        view.getDeleteButton().addActionListener(e -> deleteOrder());

        refreshList();
    }

    // ---------- Lista y busqueda ----------

    private void refreshList() {
        view.setOrderIds(orders.stream().map(Order::getId).collect(Collectors.toList()));
    }

    private Order findById(String id) {
        if (id == null) {
            return null;
        }
        String wanted = id.trim();
        return orders.stream()
                .filter(o -> o.getId() != null && o.getId().trim().equalsIgnoreCase(wanted))
                .findFirst()
                .orElse(null);
    }

    private void onSelectionChanged() {
        String id = view.getSelectedOrderId();
        if (id == null) {
            currentOrder = null;
            view.setOrderActionsEnabled(false);
            return;
        }
        currentOrder = findById(id);
        view.setOrderActionsEnabled(currentOrder != null);
        showCurrentOrder();
    }

    private void searchOrder() {
        String id = view.getSearchId().trim();
        log.debug("Searching order: {}", id);

        Order found = findById(id);
        if (found != null) {
            view.selectOrderId(found.getId());
            currentOrder = found;
            view.setOrderActionsEnabled(true);
            showCurrentOrder();
        } else {
            log.debug("Order not found: {}", id);
            currentOrder = null;
            view.clearSelection();
            view.displayMessage("Order not found.");
        }
    }

    private void showCurrentOrder() {
        if (currentOrder == null) {
            return;
        }
        String currency = view.getSelectedCurrency();
        double rate = rates.getRate(currency);
        String info = currency.equals("EUR") ? "" : String.format(Locale.US,
                "Exchange rate: 1 EUR = %.4f %s (%s)", rate, currency, rates.getSource());
        view.displayOrder(currentOrder, currency, rate, info);
    }

    // ---------- Crear, editar y borrar ----------

    private void createOrder() {
        Order created = view.showOrderForm(null, this::validateNewOrder);
        if (created == null) {
            return; // cancelado
        }
        orders.add(created);
        if (!persist()) {
            orders.remove(created);
            return;
        }
        log.debug("Order created: {}", created.getId());
        refreshList();
        view.selectOrderId(created.getId());
    }

    /** El ID del pedido nuevo tiene que ser unico. */
    private String validateNewOrder(Order order) {
        if (findById(order.getId()) != null) {
            return "An order with ID '" + order.getId() + "' already exists.";
        }
        return null;
    }

    private void editOrder() {
        if (currentOrder == null) {
            return;
        }
        Order edited = view.showOrderForm(currentOrder, o -> null);
        if (edited == null) {
            return; // cancelado
        }
        List<Article> previous = currentOrder.getArticles();
        currentOrder.setArticles(edited.getArticles());
        if (!persist()) {
            currentOrder.setArticles(previous);
            return;
        }
        log.debug("Order edited: {}", currentOrder.getId());
        showCurrentOrder();
    }

    private void deleteOrder() {
        if (currentOrder == null) {
            return;
        }
        Order toDelete = currentOrder;
        String id = toDelete.getId();
        if (!view.confirm("Delete order " + id + "?")) {
            return;
        }
        int position = orders.indexOf(toDelete);
        orders.remove(toDelete);
        if (!persist()) {
            orders.add(position, toDelete);
            return;
        }
        log.debug("Order deleted: {}", id);
        refreshList();
        view.displayMessage("Order " + id + " deleted.");
    }

    /** Sobrescribe el JSON con la lista actual. Devuelve false (y avisa) si falla. */
    private boolean persist() {
        try {
            repository.save(orders);
            return true;
        } catch (IOException e) {
            log.error("No se pudo guardar el fichero de pedidos", e);
            view.showError("Could not save the orders file:\n" + e.getMessage());
            return false;
        }
    }
}