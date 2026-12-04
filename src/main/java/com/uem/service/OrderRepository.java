package com.uem.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.uem.model.Order;

/**
 * Guarda y lee los pedidos (la "base de datos" de la app) en un fichero JSON.
 *
 * El orders.json que viene dentro del JAR es de solo lectura, asi que la app trabaja
 * con una copia en la carpeta del usuario: ~/.orders-app/orders.json.
 * La primera vez que se ejecuta, se copia alli el fichero original del JAR.
 */
public class OrderRepository {

    private static final Logger log = LoggerFactory.getLogger(OrderRepository.class);

    private static final String DEFAULT_RESOURCE = "/orders.json";
    private static final Path FILE =
            Path.of(System.getProperty("user.home"), ".orders-app", "orders.json");
    private static final Type LIST_TYPE = new TypeToken<List<Order>>() {}.getType();

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /** Ruta del fichero donde se guardan los pedidos. */
    public Path getFile() {
        return FILE;
    }

    /** Lee los pedidos. Si el fichero no existe todavia, lo crea copiando el del JAR. */
    public List<Order> load() throws IOException {
        if (!Files.exists(FILE)) {
            copyDefaultFile();
        }
        try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            List<Order> orders = gson.fromJson(reader, LIST_TYPE);
            return orders != null ? new ArrayList<>(orders) : new ArrayList<>();
        }
    }

    /** Sobrescribe el fichero con la lista completa de pedidos. */
    public void save(List<Order> orders) throws IOException {
        Files.createDirectories(FILE.getParent());
        // Se escribe primero en un fichero temporal para no dejar el JSON a medias si algo falla
        Path tmp = FILE.resolveSibling("orders.json.tmp");
        try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            gson.toJson(orders, LIST_TYPE, writer);
        }
        Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
        log.debug("Guardados {} pedidos en {}", orders.size(), FILE);
    }

    private void copyDefaultFile() throws IOException {
        Files.createDirectories(FILE.getParent());
        try (InputStream in = OrderRepository.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (in == null) {
                Files.writeString(FILE, "[]", StandardCharsets.UTF_8);
            } else {
                Files.copy(in, FILE);
            }
        }
        log.debug("Creado {} a partir del fichero original", FILE);
    }
}
