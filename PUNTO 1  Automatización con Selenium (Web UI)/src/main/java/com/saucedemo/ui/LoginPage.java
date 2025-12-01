package com.saucedemo.ui;

import org.openqa.selenium.By;

/**
 * Aquí definimos todos los elementos (locators) de la página de Login.
 * Esto hace que sea fácil encontrar y actualizar elementos si cambia la página.
 */
public class LoginPage {
    
    public static final By USERNAME_INPUT = By.id("user-name");
    public static final By PASSWORD_INPUT = By.id("password");
    public static final By LOGIN_BUTTON = By.id("login-button");
    public static final By ERROR_MESSAGE = By.cssSelector("[data-test='error']");
}
