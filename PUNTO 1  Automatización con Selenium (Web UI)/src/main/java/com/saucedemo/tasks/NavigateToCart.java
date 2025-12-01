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
