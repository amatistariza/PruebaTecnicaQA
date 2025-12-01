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
