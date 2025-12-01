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
