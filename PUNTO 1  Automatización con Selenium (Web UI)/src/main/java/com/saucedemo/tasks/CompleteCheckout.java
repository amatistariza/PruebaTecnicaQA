package com.saucedemo.tasks;

import com.saucedemo.interactions.Click;
import com.saucedemo.interactions.Enter;
import com.saucedemo.ui.CartPage;
import com.saucedemo.ui.CheckoutPage;
import org.openqa.selenium.WebDriver;

/**
 * Tarea para completar el proceso de checkout.
 * Incluye ingresar información personal y continuar.
 */
public class CompleteCheckout {
    
    private WebDriver driver;
    private String firstName;
    private String lastName;
    private String postalCode;
    
    private CompleteCheckout(WebDriver driver, String firstName, String lastName, String postalCode) {
        this.driver = driver;
        this.firstName = firstName;
        this.lastName = lastName;
        this.postalCode = postalCode;
    }
    
    /**
     * Crea una tarea de checkout con los datos personales proporcionados.
     */
    public static CompleteCheckout withPersonalInfo(WebDriver driver, String firstName, 
                                                     String lastName, String postalCode) {
        return new CompleteCheckout(driver, firstName, lastName, postalCode);
    }
    
    /**
     * Ejecuta la tarea: hace clic en checkout, ingresa datos y continúa.
     */
    public void execute() {
        // Hacer clic en el botón de checkout
        Click.on(driver, CartPage.CHECKOUT_BUTTON).execute();
        
        // Ingresar información personal
        Enter.text(driver, firstName, CheckoutPage.FIRST_NAME_INPUT).execute();
        Enter.text(driver, lastName, CheckoutPage.LAST_NAME_INPUT).execute();
        Enter.text(driver, postalCode, CheckoutPage.POSTAL_CODE_INPUT).execute();
        
        // Continuar al siguiente paso
        Click.on(driver, CheckoutPage.CONTINUE_BUTTON).execute();
    }
}
