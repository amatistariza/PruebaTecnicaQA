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
