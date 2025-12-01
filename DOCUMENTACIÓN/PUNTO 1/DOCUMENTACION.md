# Documentación del Proyecto - Automatización con Selenium

## Escenario Automatizado

Para este proyecto desarrollé la automatización del flujo completo de compra en la página web SauceDemo, siguiendo estos pasos:

### Flujo de Prueba Implementado:

**1. Iniciar sesión con usuario `standard_user`**

```java
// PASO 1: Iniciar sesión con el usuario standard_user
System.out.println("Paso 1: Iniciando sesión...");
Login.withCredentials(driver, USERNAME, PASSWORD).execute();
```

Esto lo hice usando la tarea `Login`:

```java
package com.saucedemo.tasks;

import com.saucedemo.interactions.Click;
import com.saucedemo.interactions.Enter;
import com.saucedemo.ui.LoginPage;
import org.openqa.selenium.WebDriver;

/**
 * Tarea que representa el proceso completo de iniciar sesión.
 * Encapsula todos los pasos necesarios para hacer login.
 */
public class Login {
    
    private WebDriver driver;
    private String username;
    private String password;
    
    private Login(WebDriver driver, String username, String password) {
        this.driver = driver;
        this.username = username;
        this.password = password;
    }
    
    /**
     * Crea una nueva tarea de Login con las credenciales proporcionadas.
     */
    public static Login withCredentials(WebDriver driver, String username, String password) {
        return new Login(driver, username, password);
    }
    
    /**
     * Ejecuta la tarea: ingresa usuario, contraseña y hace clic en el botón de login.
     */
    public void execute() {
        Enter.text(driver, username, LoginPage.USERNAME_INPUT).execute();
        Enter.text(driver, password, LoginPage.PASSWORD_INPUT).execute();
        Click.on(driver, LoginPage.LOGIN_BUTTON).execute();
    }
}
```

Los elementos de la página de login están en `LoginPage`:

```java
package com.saucedemo.ui;

import org.openqa.selenium.By;

/**
 * Aquí definimos todos los elementos (locators) de la página de Login.
 * Esto hace que sea fácil encontrar y actualizar elementos si cambia la página.
 */
public class LoginPage {
    
    public static final By USERNAME_INPUT = By.id("user-name");
    public static final By PASSWORD_INPUT = By.id("password");
    public static final By LOGIN_BUTTON = By.id("login-button");
    public static final By ERROR_MESSAGE = By.cssSelector("[data-test='error']");
}
```

**2. Agregar dos productos al carrito**

```java
// PASO 2: Agregar dos productos al carrito
System.out.println("Paso 2: Agregando productos al carrito...");
AddProductsToCart.withNames(driver, PRODUCTS_TO_ADD).execute();
```

Los productos que agregué son:

```java
// Productos que vamos a agregar al carrito
private static final List<String> PRODUCTS_TO_ADD = Arrays.asList(
        "sauce-labs-backpack",
        "test.allthethings()-t-shirt-(red)"
);
```

Esto lo hice usando la tarea `AddProductsToCart`:

```java
package com.saucedemo.tasks;

import com.saucedemo.interactions.Click;
import com.saucedemo.ui.InventoryPage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;

/**
 * Tarea para agregar productos al carrito de compras.
 */
public class AddProductsToCart {
    
    private WebDriver driver;
    private List<String> productNames;
    
    private AddProductsToCart(WebDriver driver, List<String> productNames) {
        this.driver = driver;
        this.productNames = productNames;
    }
    
    /**
     * Crea una tarea para agregar productos específicos al carrito.
     * Los nombres de productos deben coincidir con los IDs en la página.
     */
    public static AddProductsToCart withNames(WebDriver driver, List<String> productNames) {
        return new AddProductsToCart(driver, productNames);
    }
    
    /**
     * Ejecuta la tarea: hace clic en el botón "Add to cart" de cada producto.
     */
    public void execute() {
        for (String productName : productNames) {
            By addButton = InventoryPage.getAddToCartButton(productName);
            Click.on(driver, addButton).execute();
        }
    }
}
```

Los elementos de la página de inventario están en `InventoryPage`:

```java
package com.saucedemo.ui;

import org.openqa.selenium.By;

/**
 * Elementos de la página de inventario (donde se muestran los productos).
 */
public class InventoryPage {
    
    public static final By PRODUCT_TITLE = By.className("title");
    public static final By SHOPPING_CART_BADGE = By.className("shopping_cart_badge");
    public static final By SHOPPING_CART_LINK = By.className("shopping_cart_link");
    
    // Para agregar productos específicos al carrito
    public static final By ADD_BACKPACK_BUTTON = By.id("add-to-cart-sauce-labs-backpack");
    public static final By ADD_BIKE_LIGHT_BUTTON = By.id("add-to-cart-sauce-labs-bike-light");
    public static final By ADD_BOLT_TSHIRT_BUTTON = By.id("add-to-cart-sauce-labs-bolt-t-shirt");
    public static final By ADD_FLEECE_JACKET_BUTTON = By.id("add-to-cart-sauce-labs-fleece-jacket");
    public static final By ADD_ONESIE_BUTTON = By.id("add-to-cart-sauce-labs-onesie");
    public static final By ADD_RED_TSHIRT_BUTTON = By.id("add-to-cart-test.allthethings()-t-shirt-(red)");
    
    /**
     * Método para obtener el locator de un producto por su nombre.
     * Esto nos da flexibilidad para agregar cualquier producto.
     */
    public static By getAddToCartButton(String productSlug) {
        return By.id("add-to-cart-" + productSlug.toLowerCase());
    }
}
```

Después navego al carrito:

```java
// Navegar al carrito
System.out.println("Navegando al carrito...");
NavigateToCart.now(driver).execute();
```

Usando la tarea `NavigateToCart`:

```java
package com.saucedemo.tasks;

import com.saucedemo.interactions.Click;
import com.saucedemo.ui.InventoryPage;
import org.openqa.selenium.WebDriver;

/**
 * Tarea para navegar al carrito de compras.
 */
public class NavigateToCart {
    
    private WebDriver driver;
    
    private NavigateToCart(WebDriver driver) {
        this.driver = driver;
    }
    
    public static NavigateToCart now(WebDriver driver) {
        return new NavigateToCart(driver);
    }
    
    /**
     * Hace clic en el ícono del carrito para ir a la página del carrito.
     */
    public void execute() {
        Click.on(driver, InventoryPage.SHOPPING_CART_LINK).execute();
    }
}
```

**3. Validar productos agregados**

```java
// PASO 3: Validar que los productos fueron agregados correctamente
System.out.println("Paso 3: Validando productos en el carrito...");
List<String> productsInCart = CartProducts.displayed(driver, CartPage.CART_ITEM_NAMES).answer();

Assert.assertEquals(productsInCart.size(), 2, 
        "El carrito debe contener 2 productos");

Assert.assertTrue(productsInCart.contains("Sauce Labs Backpack"), 
        "El carrito debe contener 'Sauce Labs Backpack'");

Assert.assertTrue(productsInCart.contains("Test.allTheThings() T-Shirt (Red)"), 
        "El carrito debe contener 'Test.allTheThings() T-Shirt (Red)'");

System.out.println("✓ Productos validados correctamente: " + productsInCart);
```

Usé la pregunta `CartProducts` para obtener los productos:

```java
package com.saucedemo.questions;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Pregunta para obtener los nombres de los productos en el carrito.
 * Las Questions permiten verificar el estado actual de la aplicación.
 */
public class CartProducts {
    
    private WebDriver driver;
    private By locator;
    
    private CartProducts(WebDriver driver, By locator) {
        this.driver = driver;
        this.locator = locator;
    }
    
    /**
     * Crea una pregunta sobre los productos en el carrito.
     */
    public static CartProducts displayed(WebDriver driver, By locator) {
        return new CartProducts(driver, locator);
    }
    
    /**
     * Obtiene la lista de nombres de productos en el carrito.
     */
    public List<String> answer() {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        List<WebElement> elements = wait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(locator));
        
        return elements.stream()
                .map(WebElement::getText)
                .collect(Collectors.toList());
    }
}
```

Los elementos del carrito están en `CartPage`:

```java
package com.saucedemo.ui;

import org.openqa.selenium.By;

/**
 * Elementos de la página del carrito de compras.
 */
public class CartPage {
    
    public static final By CART_TITLE = By.className("title");
    public static final By CART_ITEMS = By.className("cart_item");
    public static final By CHECKOUT_BUTTON = By.id("checkout");
    public static final By CONTINUE_SHOPPING_BUTTON = By.id("continue-shopping");
    
    /**
     * Obtiene el nombre de un producto en el carrito por su posición.
     */
    public static By getCartItemName(int index) {
        return By.xpath("(//div[@class='inventory_item_name'])[" + index + "]");
    }
    
    public static final By CART_ITEM_NAMES = By.className("inventory_item_name");
}
```

**4. Realizar checkout e ingresar datos personales**

```java
// PASO 4: Realizar checkout e ingresar datos personales
System.out.println("Paso 4: Completando información de checkout...");
CompleteCheckout.withPersonalInfo(driver, "Juan", "Pérez", "12345").execute();
```

Usé la tarea `CompleteCheckout`:

```java
package com.saucedemo.tasks;

import com.saucedemo.interactions.Click;
import com.saucedemo.interactions.Enter;
import com.saucedemo.ui.CartPage;
import com.saucedemo.ui.CheckoutPage;
import org.openqa.selenium.WebDriver;

/**
 * Tarea para completar el proceso de checkout.
 * Incluye ingresar información personal y continuar.
 */
public class CompleteCheckout {
    
    private WebDriver driver;
    private String firstName;
    private String lastName;
    private String postalCode;
    
    private CompleteCheckout(WebDriver driver, String firstName, String lastName, String postalCode) {
        this.driver = driver;
        this.firstName = firstName;
        this.lastName = lastName;
        this.postalCode = postalCode;
    }
    
    /**
     * Crea una tarea de checkout con los datos personales proporcionados.
     */
    public static CompleteCheckout withPersonalInfo(WebDriver driver, String firstName, 
                                                     String lastName, String postalCode) {
        return new CompleteCheckout(driver, firstName, lastName, postalCode);
    }
    
    /**
     * Ejecuta la tarea: hace clic en checkout, ingresa datos y continúa.
     */
    public void execute() {
        // Hacer clic en el botón de checkout
        Click.on(driver, CartPage.CHECKOUT_BUTTON).execute();
        
        // Ingresar información personal
        Enter.text(driver, firstName, CheckoutPage.FIRST_NAME_INPUT).execute();
        Enter.text(driver, lastName, CheckoutPage.LAST_NAME_INPUT).execute();
        Enter.text(driver, postalCode, CheckoutPage.POSTAL_CODE_INPUT).execute();
        
        // Continuar al siguiente paso
        Click.on(driver, CheckoutPage.CONTINUE_BUTTON).execute();
    }
}
```

Los elementos del checkout están en `CheckoutPage`:

```java
package com.saucedemo.ui;

import org.openqa.selenium.By;

/**
 * Elementos de la página de checkout (información personal y resumen).
 */
public class CheckoutPage {
    
    // Step One: Información personal
    public static final By FIRST_NAME_INPUT = By.id("first-name");
    public static final By LAST_NAME_INPUT = By.id("last-name");
    public static final By POSTAL_CODE_INPUT = By.id("postal-code");
    public static final By CONTINUE_BUTTON = By.id("continue");
    
    // Step Two: Resumen de la compra
    public static final By SUMMARY_TITLE = By.className("title");
    public static final By SUBTOTAL_LABEL = By.className("summary_subtotal_label");
    public static final By TAX_LABEL = By.className("summary_tax_label");
    public static final By TOTAL_LABEL = By.className("summary_total_label");
    public static final By FINISH_BUTTON = By.id("finish");
    
    // Página de confirmación
    public static final By COMPLETE_HEADER = By.className("complete-header");
    public static final By COMPLETE_TEXT = By.className("complete-text");
    public static final By BACK_HOME_BUTTON = By.id("back-to-products");
}
```

**5. Validar el precio total**

```java
// PASO 5: Validar el precio total
System.out.println("Paso 5: Validando precio total...");
Double totalPrice = TotalPrice.displayed(driver, CheckoutPage.TOTAL_LABEL).answer();

// El total debe ser mayor a 0
Assert.assertTrue(totalPrice > 0, 
        "El precio total debe ser mayor a 0");

System.out.println("✓ Precio total validado: $" + totalPrice);
```

Usé la pregunta `TotalPrice`:

```java
package com.saucedemo.questions;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Pregunta para obtener el precio total del pedido.
 * Extrae solo el número del texto del precio.
 */
public class TotalPrice {
    
    private WebDriver driver;
    private By locator;
    
    private TotalPrice(WebDriver driver, By locator) {
        this.driver = driver;
        this.locator = locator;
    }
    
    public static TotalPrice displayed(WebDriver driver, By locator) {
        return new TotalPrice(driver, locator);
    }
    
    /**
     * Obtiene el precio total como un número double.
     * Ejemplo: "Total: $32.39" -> 32.39
     */
    public Double answer() {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        String totalText = wait.until(ExpectedConditions.visibilityOfElementLocated(locator)).getText();
        
        // Extraer solo el número del texto (ejemplo: "Total: $32.39" -> "32.39")
        String priceString = totalText.replace("Total: $", "").trim();
        return Double.parseDouble(priceString);
    }
}
```

**6. Finalizar compra**

```java
// PASO 6: Finalizar la compra
System.out.println("Paso 6: Finalizando compra...");
FinishPurchase.now(driver).execute();
```

Usé la tarea `FinishPurchase`:

```java
package com.saucedemo.tasks;

import com.saucedemo.interactions.Click;
import com.saucedemo.ui.CheckoutPage;
import org.openqa.selenium.WebDriver;

/**
 * Tarea para finalizar la compra.
 */
public class FinishPurchase {
    
    private WebDriver driver;
    
    private FinishPurchase(WebDriver driver) {
        this.driver = driver;
    }
    
    public static FinishPurchase now(WebDriver driver) {
        return new FinishPurchase(driver);
    }
    
    /**
     * Hace clic en el botón "Finish" para completar la compra.
     */
    public void execute() {
        Click.on(driver, CheckoutPage.FINISH_BUTTON).execute();
    }
}
```

**7. Validar el mensaje final: 'THANK YOU FOR YOUR ORDER'**

```java
// PASO 7: Validar el mensaje de confirmación
System.out.println("Paso 7: Validando mensaje de confirmación...");
String confirmationMessage = TheText.of(driver, CheckoutPage.COMPLETE_HEADER).answer();

Assert.assertEquals(confirmationMessage, "Thank you for your order!", 
        "El mensaje de confirmación debe ser 'Thank you for your order!'");

// También podemos validar que contenga las palabras clave
Assert.assertTrue(confirmationMessage.toUpperCase().contains("THANK YOU"),
        "El mensaje debe contener 'THANK YOU'");

Assert.assertTrue(confirmationMessage.toUpperCase().contains("ORDER"), 
        "El mensaje debe contener 'ORDER'");

System.out.println("✓ Mensaje de confirmación validado: " + confirmationMessage);
System.out.println("\n¡Test completado exitosamente! ✓");
```

Usé la pregunta `TheText`:

```java
package com.saucedemo.questions;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Pregunta para obtener el texto de un elemento.
 * Útil para validar mensajes, precios, etc.
 */
public class TheText {
    
    private WebDriver driver;
    private By locator;
    
    private TheText(WebDriver driver, By locator) {
        this.driver = driver;
        this.locator = locator;
    }
    
    /**
     * Crea una pregunta sobre el texto de un elemento específico.
     */
    public static TheText of(WebDriver driver, By locator) {
        return new TheText(driver, locator);
    }
    
    /**
     * Obtiene el texto del elemento esperando a que sea visible.
     */
    public String answer() {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator)).getText();
    }
}
```

## Requisitos Técnicos Implementados

### Page Object Model (POM)

**Dónde lo apliqué:**

Creé clases separadas para cada página, donde definí todos los localizadores. Estas clases están en el paquete `com.saucedemo.ui`:

- `LoginPage.java` - Elementos de la página de login
- `InventoryPage.java` - Elementos de la página de productos
- `CartPage.java` - Elementos del carrito de compras  
- `CheckoutPage.java` - Elementos de checkout, resumen y confirmación

Cada clase contiene solo los localizadores usando `By`, sin lógica de negocio. Esto separa la ubicación de elementos de las acciones.

### Uso Correcto de WebDriverWait

**Dónde lo apliqué:**

Usé `WebDriverWait` en todas las interacciones básicas para esperar que los elementos estén listos antes de interactuar. Esto lo hice en las clases del paquete `com.saucedemo.interactions`:

**Interacción Click:**

```java
package com.saucedemo.interactions;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Interacción para hacer clic en un elemento.
 * Espera a que el elemento sea clickeable antes de hacer clic (WebDriverWait).
 */
public class Click {
    
    private By locator;
    private WebDriver driver;
    
    private Click(WebDriver driver, By locator) {
        this.driver = driver;
        this.locator = locator;
    }
    
    public static Click on(WebDriver driver, By locator) {
        return new Click(driver, locator);
    }
    
    public void execute() {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.elementToBeClickable(locator)).click();
    }
}
```

**Interacción Enter:**

```java
package com.saucedemo.interactions;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Interacción para escribir texto en un campo de entrada.
 * Espera a que el elemento sea visible antes de escribir.
 */
public class Enter {
    
    private By locator;
    private String text;
    private WebDriver driver;
    
    private Enter(WebDriver driver, String text, By locator) {
        this.driver = driver;
        this.text = text;
        this.locator = locator;
    }
    
    public static Enter text(WebDriver driver, String text, By locator) {
        return new Enter(driver, text, locator);
    }
    
    public void execute() {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.visibilityOfElementLocated(locator)).sendKeys(text);
    }

}
```

También usé `WebDriverWait` en todas las preguntas (Questions) para esperar que los elementos estén disponibles antes de obtener su información.

### Código Legible, Limpio y Estructurado

**Dónde lo apliqué:**

Organicé el proyecto en paquetes con responsabilidades claras:

```
src/main/java/com/saucedemo/
├── driver/              (Manejo del WebDriver)
├── interactions/        (Acciones básicas: Click, Enter)
├── questions/           (Consultas sobre el estado: CartProducts, TotalPrice, TheText)
├── tasks/               (Tareas de negocio: Login, AddProductsToCart, etc.)
└── ui/                  (Localizadores de páginas: LoginPage, CartPage, etc.)

src/test/java/com/saucedemo/
└── tests/               (Casos de prueba)
```

Usé nombres descriptivos en todo el código y agregué comentarios JavaDoc en cada clase para explicar su propósito.

### Asserts Claros y Validaciones Correctas

**Dónde lo apliqué:**

En la clase de test usé `Assert` de TestNG con mensajes descriptivos en cada validación:

```java
Assert.assertEquals(productsInCart.size(), 2, 
        "El carrito debe contener 2 productos");

Assert.assertTrue(productsInCart.contains("Sauce Labs Backpack"), 
        "El carrito debe contener 'Sauce Labs Backpack'");

Assert.assertTrue(productsInCart.contains("Test.allTheThings() T-Shirt (Red)"), 
        "El carrito debe contener 'Test.allTheThings() T-Shirt (Red)'");

Assert.assertTrue(totalPrice > 0, 
        "El precio total debe ser mayor a 0");

Assert.assertEquals(confirmationMessage, "Thank you for your order!", 
        "El mensaje de confirmación debe ser 'Thank you for your order!'");

Assert.assertTrue(confirmationMessage.toUpperCase().contains("THANK YOU"),
        "El mensaje debe contener 'THANK YOU'");

Assert.assertTrue(confirmationMessage.toUpperCase().contains("ORDER"), 
        "El mensaje debe contener 'ORDER'");
```

Cada assert incluye un mensaje que explica qué se está validando y por qué debería pasar.

### Limpieza del Driver en Teardown

**Dónde lo apliqué:**

En el test usé `@AfterMethod` de TestNG que se ejecuta después de cada test:

```java
/**
 * Se ejecuta después de cada test.
 * Cierra el navegador y limpia los recursos.
 */
@AfterMethod
public void tearDown() {
    DriverManager.quitDriver();
}
```

Esto llama al método `quitDriver()` del `DriverManager`:

```java
/**
 * Cierra el navegador y limpia la instancia del driver.
 * Esto es importante para liberar recursos.
 */
public static void quitDriver() {
    if (driver != null) {
        driver.quit();
        driver = null;
    }
}
```

Este método cierra el navegador y libera los recursos, incluso si el test falla.

### Screenplay

**Dónde lo apliqué:**

Implementé el patrón Screenplay organizando el código en:

**Tasks (Tareas)** - Representan acciones de negocio completas:
- `Login` - Inicia sesión
- `AddProductsToCart` - Agrega productos al carrito
- `NavigateToCart` - Va al carrito
- `CompleteCheckout` - Completa el formulario de checkout
- `FinishPurchase` - Finaliza la compra

**Interactions (Interacciones)** - Acciones atómicas reutilizables:
- `Click` - Hace clic en un elemento
- `Enter` - Escribe texto en un campo

**Questions (Preguntas)** - Consultas sobre el estado de la aplicación:
- `CartProducts` - Obtiene los productos del carrito
- `TotalPrice` - Obtiene el precio total
- `TheText` - Obtiene el texto de un elemento

Cada tarea usa las interacciones básicas y los localizadores de las páginas POM. Las preguntas permiten validar el estado sin exponer detalles de implementación.
