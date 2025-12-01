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
