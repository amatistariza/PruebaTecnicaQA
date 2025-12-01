# Proyecto de Automatización de Pruebas con Karate Framework

Este proyecto implementa pruebas automatizadas de API REST usando **Karate Framework** con **Java 17**. Se prueban los endpoints de la API demo: https://reqres.in/

**Nota**: Este proyecto usa la API key `reqres-free-v1` para acceder a los endpoints de reqres.in.

## 📋 Tabla de Contenidos
- [¿Qué es Karate?](#qué-es-karate)
- [Requisitos Previos](#requisitos-previos)
- [Estructura del Proyecto](#estructura-del-proyecto)
- [Instalación](#instalación)
- [Configuración](#configuración)
- [Escenarios de Prueba](#escenarios-de-prueba)
- [Ejecución de Tests](#ejecución-de-tests)
- [Reportes](#reportes)
- [Explicación de Conceptos](#explicación-de-conceptos)

---

## 🥋 ¿Qué es Karate?

**Karate** es un framework de código abierto que combina pruebas de API, mocks, tests de performance y automatización UI en una sola herramienta. Sus principales ventajas son:

- **Sintaxis simple**: No necesitas ser experto en programación
- **BDD (Behavior Driven Development)**: Escribe tests en lenguaje natural usando Gherkin
- **Todo en uno**: Combina assertions, validaciones JSON/XML, y más
- **Sin dependencias adicionales**: No necesitas RestAssured, Cucumber, etc.
- **Reportes HTML**: Genera reportes detallados automáticamente

---

## ✅ Requisitos Previos

Antes de comenzar, asegúrate de tener instalado:

1. **Java JDK 17 o superior** - [Descargar aquí](https://adoptium.net/)
   ```powershell
   # Verificar instalación
   java -version
   ```
   **Nota**: El proyecto está configurado para Java 17, pero funciona con versiones superiores.

2. **Apache Maven** - [Descargar aquí](https://maven.apache.org/download.cgi)
   ```powershell
   # Verificar instalación
   mvn -version
   ```

3. **IDE** (Opcional pero recomendado):
   - IntelliJ IDEA
   - Visual Studio Code
   - Eclipse

---

## 📁 Estructura del Proyecto

```
Punto2Karate/
├── src/
│   └── test/
│       └── java/
│           ├── features/              # Feature files (escenarios de prueba)
│           │   ├── CreateUser.feature
│           │   ├── GetUsers.feature
│           │   └── UpdateUser.feature
│           ├── runners/               # Test Runners Java
│           │   └── TestRunner.java
│           └── karate-config.js       # Configuración global de Karate
├── pom.xml                            # Dependencias Maven
└── README.md                          # Este archivo
```

---

## 🚀 Instalación

### Paso 1: Clonar o descargar el proyecto

Si tienes el proyecto, navega a la carpeta:
```powershell
cd "c:\Users\bladi\Downloads\Prueba Técnica Ama\Punto2Karate"
```

### Paso 2: Descargar dependencias

Maven descargará automáticamente todas las dependencias necesarias:
```powershell
mvn clean install -DskipTests
```

Este comando:
- `clean`: Limpia compilaciones anteriores
- `install`: Descarga dependencias y compila el proyecto
- `-DskipTests`: No ejecuta tests todavía

---

## ⚙️ Configuración

### `karate-config.js`
Este archivo se ejecuta **una vez antes de todos los tests** y define configuraciones globales:

```javascript
function fn() {
  var config = {
    baseUrl: 'https://reqres.in/api',  // URL base de la API
    apiKey: 'reqres-free-v1'           // API Key para autenticación
  };
  return config;
}
```

Las variables `baseUrl` y `apiKey` estarán disponibles en todos tus feature files.

---

## 🧪 Escenarios de Prueba

### 1️⃣ Crear Usuario (POST /users)
**Archivo**: `CreateUser.feature`

**¿Qué hace?**
- Envía una petición POST para crear un usuario
- Valida que el código de respuesta sea **201 (Created)**
- Verifica que existan los campos `id` y `createdAt`
- Valida que `id` sea un string (la API devuelve el id como string)
- Valida que `createdAt` tenga formato de fecha ISO 8601

**Conceptos clave**:
```gherkin
Given path '/users'           # Define la ruta del endpoint
And header X-API-Key = apiKey # Agrega API Key para autenticación
And request { ... }           # Define el body de la petición
When method POST              # Ejecuta el método HTTP
Then status 201               # Valida el código de respuesta
And match response.id == '#present'    # Valida que el campo exista
And match response.id == '#string'     # Valida el tipo de dato
And match response.createdAt == '#regex ...'  # Valida con regex
```

---

### 2️⃣ Obtener Lista de Usuarios (GET /users?page=2)
**Archivo**: `GetUsers.feature`

**¿Qué hace?**
- Envía una petición GET para obtener usuarios de la página 2
- Valida que el código de respuesta sea **200 (OK)**
- Verifica que existan **más de 5 usuarios**
- Valida que cada email tenga un **formato válido** usando regex

**Conceptos clave**:
```gherkin
And param page = 2            # Agrega query parameter ?page=2
And match response.data == '#array'    # Valida que sea un array
And assert response.data.length > 5    # Assertion personalizada
And match each response.data[*].email == '#regex ^[a-zA-Z0-9._%+-]+@...'
                                      # Valida cada elemento del array
```

**Regex explicado**:
- `^[a-zA-Z0-9._%+-]+`: Caracteres permitidos antes del @
- `@`: Símbolo arroba obligatorio
- `[a-zA-Z0-9.-]+`: Dominio
- `\\.`: Punto literal
- `[a-zA-Z]{2,}$`: Extensión de 2+ letras

---

### 3️⃣ Actualizar Usuario (PUT /users/2)
**Archivo**: `UpdateUser.feature`

**¿Qué hace?**
- Guarda el timestamp actual antes de la petición
- Envía una petición PUT para actualizar el usuario con ID 2
- Valida que el código de respuesta sea **200 (OK)**
- Verifica que el campo `updatedAt` esté presente y cambie
- Valida que `updatedAt` sea una fecha reciente

**Conceptos clave**:
```gherkin
* def timestampBefore = new Date().toISOString()
                                      # Define una variable JavaScript
Given path '/users/2'                 # Path con ID del usuario
When method PUT                       # Método HTTP PUT
* def updatedAtTime = new Date(response.updatedAt).getTime()
                                      # Convierte fecha a timestamp
* assert updatedAtTime >= beforeTime - 5000
                                      # Assertion con lógica JavaScript
```

---

## ▶️ Ejecución de Tests

### Opción 1: Ejecutar TODOS los tests
```powershell
mvn test
```

### Opción 2: Ejecutar features específicos
```powershell
# Solo CreateUser
mvn test -Dkarate.options="classpath:features/CreateUser.feature"

# Solo GetUsers
mvn test -Dkarate.options="classpath:features/GetUsers.feature"

# Solo UpdateUser
mvn test -Dkarate.options="classpath:features/UpdateUser.feature"
```

### Opción 3: Ejecutar con diferentes ambientes
```powershell
mvn test -Dkarate.env=dev
```

---

## 📊 Reportes

Después de ejecutar los tests, Karate genera reportes HTML automáticamente:

**Ubicación**: `target/karate-reports/karate-summary.html`

Para ver el reporte:
```powershell
# Abrir en el navegador predeterminado
start target/karate-reports/karate-summary.html
```

El reporte incluye:
- ✅ Tests pasados/fallidos
- 📝 Detalles de cada escenario
- 🕐 Tiempo de ejecución
- 📋 Request/Response completos
- 📸 Screenshots (si hay UI tests)

---

## 📚 Explicación de Conceptos

### 🔹 Feature File
Archivo con extensión `.feature` que contiene los escenarios de prueba escritos en Gherkin (lenguaje BDD).

**Estructura básica**:
```gherkin
Feature: Título descriptivo
  Descripción de la funcionalidad

  Background:
    # Se ejecuta antes de cada Scenario
    * url baseUrl

  Scenario: Nombre del escenario
    Given [preparación]
    When [acción]
    Then [validación]
```

### 🔹 Palabras Clave de Karate

| Palabra | Uso | Ejemplo |
|---------|-----|---------|
| `url` | Define la URL base | `* url 'https://api.com'` |
| `path` | Agrega el path al URL | `Given path '/users'` |
| `param` | Agrega query parameter | `And param page = 2` |
| `request` | Define el body de la petición | `And request { "name": "John" }` |
| `method` | Ejecuta el método HTTP | `When method GET` |
| `status` | Valida el código HTTP | `Then status 200` |
| `match` | Valida contenido de la respuesta | `And match response.id == '#present'` |
| `assert` | Assertion personalizada | `And assert value > 5` |
| `def` | Define una variable | `* def name = 'John'` |

### 🔹 Matchers Especiales de Karate

| Matcher | Significado | Ejemplo |
|---------|-------------|---------|
| `#present` | El campo existe | `match response.id == '#present'` |
| `#notpresent` | El campo NO existe | `match response.error == '#notpresent'` |
| `#null` | El valor es null | `match response.data == '#null'` |
| `#notnull` | El valor NO es null | `match response.id == '#notnull'` |
| `#number` | Es un número | `match response.age == '#number'` |
| `#string` | Es un string | `match response.name == '#string'` |
| `#boolean` | Es un booleano | `match response.active == '#boolean'` |
| `#array` | Es un array | `match response.data == '#array'` |
| `#object` | Es un objeto | `match response == '#object'` |
| `#regex` | Coincide con regex | `match email == '#regex .+@.+'` |

### 🔹 Background vs Scenario
- **Background**: Se ejecuta **antes de cada Scenario** en el feature file. Ideal para configuración común.
- **Scenario**: Un caso de prueba individual.

### 🔹 Test Runner (Java)
Clase Java que ejecuta los feature files usando JUnit 5. Karate necesita esta clase para integrarse con Maven/Gradle.

```java
@Karate.Test
Karate testAll() {
    return Karate.run("classpath:features").relativeTo(getClass());
}
```

---

## 🎯 Casos de Uso Adicionales

### Validar arrays complejos
```gherkin
# Validar que TODOS los usuarios tengan id
And match each response.data[*].id == '#number'

# Validar primer elemento
And match response.data[0].email == 'user@example.com'

# Validar tamaño del array
And match response.data == '#[6]'  # Exactamente 6 elementos
And match response.data == '#[_ > 3]'  # Más de 3 elementos
```

### Usar variables
```gherkin
* def userId = 123
* def userName = 'John Doe'
Given path '/users', userId
And request { name: '#(userName)' }
```

### Reutilizar respuestas
```gherkin
# Guardar respuesta
* def createdUser = response

# Usar en otro request
Given path '/posts'
And request { userId: '#(createdUser.id)' }
```

---

## 🐛 Solución de Problemas

### Error: "Java version not compatible"
```powershell
# Verificar versión de Java
java -version

# Asegúrate de que sea Java 21
```

### Error: "mvn: command not found"
- Instala Maven y agrégalo al PATH del sistema

### Tests fallan
- Verifica tu conexión a internet (se conecta a https://reqres.in)
- Revisa los logs en `target/karate.log`

---

## 📖 Recursos Adicionales

- 📚 [Documentación oficial de Karate](https://github.com/karatelabs/karate)
- 🎥 [Tutorial en video](https://www.youtube.com/results?search_query=karate+framework+tutorial)
- 💬 [Stack Overflow - Karate](https://stackoverflow.com/questions/tagged/karate)

---

## ✅ Checklist de Verificación

- [x] Java 17 instalado
- [x] Maven instalado
- [x] Dependencias descargadas (`mvn clean install -DskipTests`)
- [x] Tests ejecutados exitosamente (`mvn test`)
- [x] Reporte HTML generado y revisado
- [x] API Key configurada en `karate-config.js`

---

## 👨‍💻 Autor

Proyecto de prueba técnica para automatización de API con Karate Framework.

---

## 📄 Licencia

Este proyecto es de uso educativo y de prueba.

---

**¡Felicidades! 🎉 Ahora tienes un proyecto completo de automatización con Karate.**

Si tienes dudas, revisa los comentarios en los archivos `.feature` o consulta la documentación oficial.
