package com.saucedemo.tasks;

import com.saucedemo.interactions.Click;
import com.saucedemo.interactions.Enter;
import com.saucedemo.ui.LoginPage;
import org.openqa.selenium.WebDriver;

/**
 * Tarea que representa el proceso completo de iniciar sesión.
 * Encapsula todos los pasos necesarios para hacer login.
 */
public class Login {
    
    private WebDriver driver;
    private String username;
    private String password;
    
    private Login(WebDriver driver, String username, String password) {
        this.driver = driver;
        this.username = username;
        this.password = password;
    }
    
    /**
     * Crea una nueva tarea de Login con las credenciales proporcionadas.
     */
    public static Login withCredentials(WebDriver driver, String username, String password) {
        return new Login(driver, username, password);
    }
    
    /**
     * Ejecuta la tarea: ingresa usuario, contraseña y hace clic en el botón de login.
     */
    public void execute() {
        Enter.text(driver, username, LoginPage.USERNAME_INPUT).execute();
        Enter.text(driver, password, LoginPage.PASSWORD_INPUT).execute();
        Click.on(driver, LoginPage.LOGIN_BUTTON).execute();
    }
}
