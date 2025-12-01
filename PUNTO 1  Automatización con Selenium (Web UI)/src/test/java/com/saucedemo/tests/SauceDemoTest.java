package com.saucedemo.tests;

import com.saucedemo.driver.DriverManager;
import com.saucedemo.interactions.Enter;
import com.saucedemo.questions.CartProducts;
import com.saucedemo.questions.TheText;
import com.saucedemo.questions.TotalPrice;
import com.saucedemo.tasks.*;
import com.saucedemo.ui.CartPage;
import com.saucedemo.ui.CheckoutPage;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.List;

/**
 * Clase de test principal que automatiza el flujo completo de compra en SauceDemo.
 * 
 * Este test simula el comportamiento de un usuario que:
 * 1. Inicia sesión
 * 2. Agrega productos al carrito
 * 3. Verifica los productos
 * 4. Completa el checkout
 * 5. Valida el precio total
 * 6. Finaliza la compra
 * 7. Verifica el mensaje de confirmación
 */
public class SauceDemoTest {
    
    private WebDriver driver;
    
    // Credenciales de acceso
    private static final String USERNAME = "standard_user";
    private static final String PASSWORD = "secret_sauce";
    
    // URL de la aplicación
    private static final String BASE_URL = "https://www.saucedemo.com/";
    
    // Productos que vamos a agregar al carrito
    private static final List<String> PRODUCTS_TO_ADD = Arrays.asList(
            "sauce-labs-backpack",
            "test.allthethings()-t-shirt-(red)"
    );
    
    /**
     * Se ejecuta antes de cada test.
     * Inicializa el navegador y navega a la página principal.
     */
    @BeforeMethod
    public void setUp() {
        driver = DriverManager.getDriver();
        DriverManager.navigateTo(BASE_URL);
    }
    
    /**
     * Se ejecuta después de cada test.
     * Cierra el navegador y limpia los recursos.
     */
    @AfterMethod
    public void tearDown() {
        DriverManager.quitDriver();
    }
    
    /**
     * Test completo del flujo de compra en SauceDemo.
     */
    @Test
    public void completePurchaseFlow() {
        // PASO 1: Iniciar sesión con el usuario standard_user
        System.out.println("Paso 1: Iniciando sesión...");
        Login.withCredentials(driver, USERNAME, PASSWORD).execute();
        
        // PASO 2: Agregar dos productos al carrito
        System.out.println("Paso 2: Agregando productos al carrito...");
        AddProductsToCart.withNames(driver, PRODUCTS_TO_ADD).execute();
        
        // Navegar al carrito
        System.out.println("Navegando al carrito...");
        NavigateToCart.now(driver).execute();
        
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
        
        // PASO 4: Realizar checkout e ingresar datos personales
        System.out.println("Paso 4: Completando información de checkout...");
        CompleteCheckout.withPersonalInfo(driver, "Juan", "Pérez", "12345").execute();
        
        // PASO 5: Validar el precio total
        System.out.println("Paso 5: Validando precio total...");
        Double totalPrice = TotalPrice.displayed(driver, CheckoutPage.TOTAL_LABEL).answer();
        
        // El total debe ser mayor a 0
        Assert.assertTrue(totalPrice > 0, 
                "El precio total debe ser mayor a 0");
        
        System.out.println("✓ Precio total validado: $" + totalPrice);
        
        // PASO 6: Finalizar la compra
        System.out.println("Paso 6: Finalizando compra...");
        FinishPurchase.now(driver).execute();
        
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

    }
}
