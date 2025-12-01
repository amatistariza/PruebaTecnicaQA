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
