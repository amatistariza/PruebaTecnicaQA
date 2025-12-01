package com.saucedemo.tasks;

import com.saucedemo.interactions.Click;
import com.saucedemo.ui.CheckoutPage;
import org.openqa.selenium.WebDriver;

/**
 * Tarea para finalizar la compra.
 */
public class FinishPurchase {
    
    private WebDriver driver;
    
    private FinishPurchase(WebDriver driver) {
        this.driver = driver;
    }
    
    public static FinishPurchase now(WebDriver driver) {
        return new FinishPurchase(driver);
    }
    
    /**
     * Hace clic en el botón "Finish" para completar la compra.
     */
    public void execute() {
        Click.on(driver, CheckoutPage.FINISH_BUTTON).execute();
    }
}
