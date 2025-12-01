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
