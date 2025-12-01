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
