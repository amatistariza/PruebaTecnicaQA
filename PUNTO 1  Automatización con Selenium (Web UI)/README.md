# Automatización de SauceDemo con Selenium y Screenplay

Este proyecto automatiza el flujo de compra completo en [SauceDemo](https://www.saucedemo.com/) utilizando Selenium WebDriver con el patrón **Screenplay** en Java.

## 🎯 Escenario Automatizado

1. **Login**: Iniciar sesión con usuario `standard_user`
2. **Agregar Productos**: Agregar dos productos al carrito
3. **Validar Carrito**: Verificar que los productos están en el carrito
4. **Checkout**: Ingresar datos personales para el checkout
5. **Validar Precio**: Verificar que el precio total sea correcto
6. **Finalizar Compra**: Completar el proceso de compra
7. **Validar Confirmación**: Verificar el mensaje "Thank you for your order!"

## 🏗️ Arquitectura del Proyecto

### Patrón Screenplay

El proyecto utiliza el patrón **Screenplay**, que es una evolución del Page Object Model que hace el código más legible y mantenible:

```
src/
├── main/java/com/saucedemo/
│   ├── driver/
│   │   └── DriverManager.java          # Gestión centralizada del WebDriver
│   ├── ui/                              # Page Objects (localizadores)
│   │   ├── LoginPage.java
│   │   ├── InventoryPage.java
│   │   ├── CartPage.java
│   │   └── CheckoutPage.java
│   ├── interactions/                    # Acciones básicas
│   │   ├── Click.java
│   │   └── Enter.java
│   ├── tasks/                           # Tareas de negocio
│   │   ├── Login.java
│   │   ├── AddProductsToCart.java
│   │   ├── NavigateToCart.java
│   │   ├── CompleteCheckout.java
│   │   └── FinishPurchase.java
│   └── questions/                       # Validaciones
│       ├── CartProducts.java
│       ├── TheText.java
│       └── TotalPrice.java
└── test/java/com/saucedemo/tests/
    └── SauceDemoTest.java              # Clase de test principal
```

### Componentes Principales

#### 1. **Driver Manager**
Gestiona la creación y cierre del WebDriver de forma centralizada.

#### 2. **UI (Page Objects)**
Contienen los localizadores (By) de los elementos de cada página.

#### 3. **Interactions**
Acciones básicas como Click y Enter que utilizan WebDriverWait para asegurar que los elementos estén listos.

#### 4. **Tasks**
Representan tareas de negocio completas (ej: Login, AgregarProductos).

#### 5. **Questions**
Permiten obtener información del estado actual de la aplicación para hacer validaciones.

## 🔧 Tecnologías Utilizadas

- **Java 11**
- **Selenium WebDriver 4.15.0**
- **TestNG 7.8.0** (framework de testing)
- **WebDriverManager 5.6.2** (gestión automática de drivers)
- **Maven** (gestión de dependencias)

## 📋 Requisitos

- Java JDK 11 o superior
- Maven 3.6+
- Google Chrome instalado

## 🚀 Cómo Ejecutar

### 1. Clonar o descargar el proyecto

### 2. Instalar dependencias
```bash
mvn clean install
```

### 3. Ejecutar los tests
```bash
mvn test
```

O ejecutar desde tu IDE (Eclipse, IntelliJ, VS Code) la clase `SauceDemoTest.java`

## ✅ Validaciones Implementadas

El test incluye las siguientes validaciones con **asserts claros**:

1. **Cantidad de productos en el carrito**: Verifica que sean exactamente 2
2. **Nombres de productos**: Valida que estén los productos correctos
3. **Precio total**: Confirma que el precio sea mayor a 0
4. **Mensaje de confirmación**: Verifica el texto exacto "Thank you for your order!"

## 🎨 Ventajas del Patrón Screenplay

1. **Legibilidad**: El código se lee como lenguaje natural
2. **Reutilización**: Las Tasks y Questions son reutilizables
3. **Mantenibilidad**: Los cambios en la UI solo afectan los Page Objects
4. **Escalabilidad**: Fácil agregar nuevas funcionalidades
5. **Separación de responsabilidades**: Cada clase tiene una única responsabilidad

## 🔍 WebDriverWait

Todas las interacciones utilizan **WebDriverWait** con esperas explícitas:

- `elementToBeClickable()` antes de hacer clic
- `visibilityOfElementLocated()` antes de leer o escribir
- `presenceOfAllElementsLocatedBy()` para listas de elementos

Esto asegura que la automatización sea robusta y no falle por problemas de sincronización.

## 🧹 Limpieza del Driver

El método `@AfterMethod tearDown()` garantiza que el navegador se cierre correctamente después de cada test, liberando recursos del sistema.

## 📝 Notas Adicionales

- La contraseña para todos los usuarios en SauceDemo es: `secret_sauce`
- Los productos se identifican por su nombre en kebab-case (ej: `sauce-labs-backpack`)
- El proyecto usa ChromeDriver pero puede adaptarse fácilmente a otros navegadores

## 👨‍💻 Autor

Proyecto desarrollado como prueba técnica de automatización con Selenium.
