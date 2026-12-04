# Proyecto Java Maven - [Nombre del Proyecto]

Este proyecto es una plantilla base para comenzar a trabajar con aplicaciones Java utilizando Maven. Asegúrate de seguir las instrucciones para configurar tu entorno correctamente y entender cómo contribuir al proyecto.

## Tabla de Contenidos

- [Introducción](#introducción)
- [Requisitos](#requisitos)
- [Configuración del Entorno](#configuración-del-entorno)
- [Estructura del Proyecto](#estructura-del-proyecto)
- [Compilación y Ejecución](#compilación-y-ejecución)
- [Contribución](#contribución)
- [Licencia](#licencia)

---

## Introducción

Este es un proyecto base para aprender sobre el uso de **Java** y **Maven**. El objetivo familiarizarse con las buenas prácticas de desarrollo y gestionar dependencias utilizando Maven.

## Requisitos

Antes de comenzar, asegúrate de tener instalado lo siguiente en tu sistema:

- **Java 8+** (JDK) - Puedes descargarlo desde [Oracle](https://www.oracle.com/java/technologies/javase-jdk11-downloads.html) o [OpenJDK](https://openjdk.java.net/)
- **Maven** - Puedes instalar Maven siguiendo las instrucciones en su sitio oficial: [https://maven.apache.org/install.html](https://maven.apache.org/install.html)
- **IDE recomendada:** Visual Studio Code o cualquier editor de tu preferencia con soporte para Java.

## Configuración del Entorno

### 1. Instalar Java
Asegúrate de que tienes **Java 8** o una versión superior instalada. Puedes verificarlo con el siguiente comando:

```bash
java -version
```

### 2. Instalar Maven
Una vez que tengas Java instalado, puedes proceder con la instalación de Maven. Para verificar que Maven esté instalado correctamente, ejecuta el siguiente comando:

mvn -version

### 3. Configurar el IDE
Para trabajar con este proyecto, puedes usar cualquier IDE que soporte Java, como Visual Studio Code, IntelliJ IDEA, Eclipse, etc. Si estás usando Visual Studio Code, asegúrate de instalar las siguientes extensiones:

Java Extension Pack (de Microsoft)
Maven for Java

## Estructura del proyecto

```plaintext
[NombreDelProyecto]/
├── src/
│   └── main/
│       └── java/
│           └── com/
│               └── ejemplo/
│                   └── App.java
├── pom.xml
├── target/
└── README.md
```

## Compilación y ejecución

Para compilar y ejecutar el proyecto, sigue estos pasos:

Abre una terminal en la raíz del proyecto.

Ejecuta el siguiente comando para compilar el proyecto:
```bash
mvn clean install
```
Para ejecutar la aplicación, usa el siguiente comando:
```bash
mvn exec:java
```

## Contribución

Si deseas contribuir a este proyecto, por favor sigue estos pasos:
- Haz un fork del repositorio.
- Crea una nueva rama (git checkout -b feature-nueva-funcionalidad).
- Realiza tus cambios y haz commit (git commit -am 'Agregué nueva funcionalidad').
- Empuja los cambios a tu fork (git push origin feature-nueva-funcionalidad).
- Crea un pull request.

## Licencia

Este proyecto está bajo la Licencia MIT - consulta el archivo LICENSE para más detalles.
---

## Tipo de cambio (EUR / USD / GBP)

La aplicación muestra los pedidos en euros, dólares o libras, según lo que se elija en el desplegable junto al botón **Search**. Al cambiar de moneda, el pedido mostrado se actualiza automáticamente.

### Cómo se obtiene el tipo de cambio

- Clase: `com.uem.service.ExchangeRateService`.
- **Servicio externo:** API gratuita y sin clave de [Frankfurter](https://frankfurter.dev): `https://api.frankfurter.dev/v1/latest?base=EUR&symbols=USD,GBP`.
- **Cuándo:** cada vez que se ejecuta la aplicación (`Main` llama a `refresh()` antes de abrir la ventana).
- **Cómo:** `HttpClient` de Java 17 (sin dependencias extra) y Gson para leer la respuesta JSON. Timeout de 5 s.
- **Tipo de cambio no constante:** no se guarda en el código; solo hay unos valores por defecto como último recurso.

### Qué pasa si falla la API o no hay internet

1. Si la consulta funciona, los valores se guardan en `~/.orders-app/rates.properties` (carpeta del usuario).
2. Si falla, se usa **el último valor conocido** guardado en ese fichero.
3. Si nunca se ha podido consultar, se usan los valores por defecto del código (USD 1.162976, GBP 0.87).

Debajo de cada pedido, en USD o GBP, se indica el tipo usado y su origen (`live rate`, `last known rate` o `default value`).

### Otros detalles

- El icono de la ventana (`src/main/resources/app.png`) y `orders.json` se cargan desde el classpath, para que funcionen dentro del JAR de la release.
- Ejecución: `java -jar swing-app-<version>.jar` o doble clic sobre el JAR descargado de la release.
---

## Manual de uso

### Pantalla principal

- **Lista de pedidos (izquierda):** muestra los IDs de todos los pedidos. Al pulsar uno, se ve su detalle a la derecha.
- **Buscador (arriba):** escribe un ID y pulsa **Search**. No distingue mayúsculas ni espacios (`o001` encuentra `O001`). Si existe, se selecciona en la lista y se muestra; si no, aparece "Order not found.".
- **Desplegable de moneda:** EUR, USD o GBP. Al cambiarlo, el pedido mostrado se actualiza solo (ver la sección *Tipo de cambio*).

### Crear un pedido

1. Pulsa **New order**.
2. Escribe el **ID** (tiene que ser único; si ya existe, la app avisa y no deja guardar).
3. Rellena los artículos: nombre, cantidad (entero mayor que 0), precio unitario y descuento (de 0 a 100). Usa **Add article** y **Remove article** para añadir o quitar filas.
4. Pulsa **Save**. El pedido se guarda en el fichero JSON y queda seleccionado en la lista.

### Editar un pedido

1. Selecciona el pedido y pulsa **Edit**.
2. Solo se pueden cambiar la **cantidad** y el **descuento** de cada artículo (el ID, el nombre y el precio están bloqueados).
3. Pulsa **Save**. Si quieres cambiar algo más, borra el pedido y créalo de nuevo.

### Borrar un pedido

Selecciona el pedido, pulsa **Delete** y confirma. El pedido desaparece de la lista y del fichero JSON. **Edit** y **Delete** solo están activos cuando hay un pedido seleccionado.

### Dónde se guardan los pedidos

El `orders.json` que viene dentro del JAR es de solo lectura, así que la app trabaja con una copia en la carpeta del usuario:

- Windows: `C:\Users\<usuario>\.orders-app\orders.json`
- Linux / macOS: `~/.orders-app/orders.json`

La primera vez que se ejecuta se crea esa copia a partir del fichero original. Cada vez que se crea, edita o borra un pedido se sobrescribe el fichero completo, y al volver a abrir la app se cargan los pedidos guardados. Para volver a los pedidos originales, cierra la app y borra ese fichero.

### Estructura del código (MVC)

- `model`: `Order`, `Article`, `Calculator`.
- `view`: `OrderView` (ventana principal) y `OrderFormDialog` (formulario de crear/editar).
- `controller`: `OrderController` (búsqueda, selección, crear, editar y borrar).
- `service`: `OrderRepository` (lee y guarda el JSON) y `ExchangeRateService` (tipo de cambio).