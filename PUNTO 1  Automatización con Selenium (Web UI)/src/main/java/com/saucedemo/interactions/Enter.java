package com.saucedemo.interactions;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Interacción para escribir texto en un campo de entrada.
 * Espera a que el elemento sea visible antes de escribir.
 */
public class Enter {
    
    private By locator;
    private String text;
    private WebDriver driver;
    
    private Enter(WebDriver driver, String text, By locator) {
        this.driver = driver;
        this.text = text;
        this.locator = locator;
    }
    
    public static Enter text(WebDriver driver, String text, By locator) {
        return new Enter(driver, text, locator);
    }
    
    public void execute() {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.visibilityOfElementLocated(locator)).sendKeys(text);
    }

}
