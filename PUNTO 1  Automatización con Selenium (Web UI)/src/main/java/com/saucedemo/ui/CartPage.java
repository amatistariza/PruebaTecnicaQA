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
