package com.uem;

import java.io.IOException;
import java.util.List;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.uem.controller.OrderController;
import com.uem.model.Order;
import com.uem.service.ExchangeRateService;
import com.uem.service.OrderRepository;
import com.uem.view.OrderView;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        // Los pedidos se leen del fichero JSON de la carpeta del usuario
        // (la primera vez se crea a partir del orders.json que viene dentro del JAR)
        OrderRepository repository = new OrderRepository();
        List<Order> orders;
        try {
            orders = repository.load();
        } catch (IOException | RuntimeException e) {
            log.error("No se pudo leer {}", repository.getFile(), e);
            JOptionPane.showMessageDialog(null,
                    "Could not read the orders file:\n" + repository.getFile()
                            + "\n\nIf the file is damaged, delete it and start the app again.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        for (Order order : orders) {
            log.debug("Loaded order: {}", order.getId());
        }

        // Tipo de cambio: se consulta a la API cada vez que se ejecuta la app
        ExchangeRateService rates = new ExchangeRateService();
        rates.refresh();

        // Inicializar MVC
        SwingUtilities.invokeLater(() -> {
            OrderView view = new OrderView();
            new OrderController(view, orders, rates, repository);
        });
    }
}