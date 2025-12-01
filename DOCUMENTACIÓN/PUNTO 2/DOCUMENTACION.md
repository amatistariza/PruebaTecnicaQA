# Documentación - Prueba Técnica PUNTO 2: API Testing con Karate DSL

## Introducción

Para esta prueba técnica desarrollé un proyecto de automatización de pruebas de API utilizando Karate Framework y Java 17. El objetivo fue probar los endpoints de la API demo de reqres.in, cumpliendo con los tres escenarios obligatorios solicitados.

## API Probada

**URL Base:** https://reqres.in/api

Esta API pública permite probar operaciones CRUD sin necesidad de autenticación compleja. Configuré la API key `reqres-free-v1` en el archivo de configuración global.

## Tecnologías Utilizadas

- **Karate Framework 1.4.1**: Framework de testing que combina BDD con pruebas de API
- **Java 17**: Versión LTS de Java configurada como compilación
- **Maven**: Gestor de dependencias y construcción del proyecto
- **JUnit 5**: Motor de ejecución de pruebas integrado con Karate

## Estructura del Proyecto

Organicé el proyecto siguiendo las mejores prácticas de Karate:

```
PUNTO 2  API Testing con Karate DSL/
├── src/test/java/
│   ├── features/              # Archivos .feature con los escenarios
│   │   ├── CreateUser.feature
│   │   ├── GetUsers.feature
│   │   └── UpdateUser.feature
│   ├── runners/               # Runner de JUnit
│   │   └── TestRunner.java
│   └── karate-config.js       # Configuración global
├── pom.xml                    # Dependencias Maven
└── README.md                  # Documentación del proyecto
```

## Implementación de Escenarios

### 1. Crear Usuario (POST /users)

**Archivo:** `CreateUser.feature`

Implementé este escenario para validar la creación de usuarios mediante el endpoint POST. El test envía un JSON con nombre y puesto de trabajo.

**Validaciones realizadas:**
- Código de respuesta 201 (Created)
- Campo `id` presente en la respuesta
- Campo `createdAt` presente en la respuesta
- Formato de `id` como string
- Formato de `createdAt` como fecha ISO 8601

**Ejemplo del código:**

```gherkin
Scenario: Crear un usuario exitosamente
  Given path '/users'
  And request
    """
    {
      "name": "John Doe",
      "job": "QA Engineer"
    }
    """
  When method POST
  Then status 201
  And match response.id == '#present'
  And match response.createdAt == '#present'
  And match response.name == 'John Doe'
  And match response.job == 'QA Engineer'
  And match response.id == '#string'
  And match response.createdAt == '#regex \\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.\\d{3}Z'
```

**Puntos clave:**
- Utilicé `#present` para verificar que los campos existen
- Implementé validación con regex para el formato de fecha ISO
- Verifiqué que el `id` se devuelve como string (comportamiento de la API)

### 2. Obtener Lista de Usuarios (GET /users?page=2)

**Archivo:** `GetUsers.feature`

Este escenario prueba la consulta de usuarios con paginación, específicamente la página 2.

**Validaciones realizadas:**
- Código de respuesta 200 (OK)
- Más de 5 usuarios en la lista
- Formato de email válido usando expresión regular
- Estructura correcta de la respuesta (page, data, total, etc.)

**Ejemplo del código:**

```gherkin
Scenario: Obtener lista de usuarios de la página 2
  Given path '/users'
  And param page = 2
  When method GET
  Then status 200
  And match response.page == 2
  And match response.data == '#present'
  And match response.data == '#array'
  And assert response.data.length > 5
  And match each response.data[*].email == '#regex ^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$'
  And assert response.total > 5
  And match response.per_page == '#number'
  And match response.total_pages == '#number'
```

**Puntos clave:**
- Usé `param page = 2` para agregar el query parameter
- Implementé `match each` para validar todos los emails del array
- La expresión regular valida formato estándar de email
- Agregué validaciones adicionales de la estructura de paginación

### 3. Actualizar Usuario (PUT /users/2)

**Archivo:** `UpdateUser.feature`

Este escenario prueba la actualización de un usuario existente mediante PUT.

**Validaciones realizadas:**
- Código de respuesta 200 (OK)
- Campo `updatedAt` presente
- Formato de `updatedAt` como fecha ISO
- Verificación de que los datos se actualizaron correctamente
- Validación de que `updatedAt` es una fecha reciente

**Ejemplo del código:**

```gherkin
Scenario: Actualizar un usuario exitosamente
  * def timestampBefore = new Date().toISOString()
  
  Given path '/users/2'
  And request
    """
    {
      "name": "Jane Smith",
      "job": "Senior Developer"
    }
    """
  When method PUT
  Then status 200
  And match response.updatedAt == '#present'
  And match response.updatedAt == '#regex \\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.\\d{3}Z'
  And match response.name == 'Jane Smith'
  And match response.job == 'Senior Developer'
  
  * def updatedAtTime = new Date(response.updatedAt).getTime()
  * def beforeTime = new Date(timestampBefore).getTime()
  * assert updatedAtTime >= beforeTime - 5000
```

**Puntos clave:**
- Capturé el timestamp antes de la petición para validar que `updatedAt` cambió
- Convertí las fechas a milisegundos para comparación numérica
- Agregué un margen de 5 segundos para diferencias de sincronización
- Validé tanto el formato como el valor lógico del campo

## Configuración Global

**Archivo:** `karate-config.js`

Configuré las variables globales que se utilizan en todos los features:

```javascript
function fn() {
  var config = {
    baseUrl: 'https://reqres.in/api',
    apiKey: 'reqres-free-v1'
  };
  
  return config;
}
```

Este archivo se ejecuta una vez antes de todos los tests y permite:
- Centralizar la URL base
- Definir variables de entorno
- Configurar headers globales

En cada feature, accedo a estas variables mediante:
```gherkin
Background:
  * url baseUrl
  * header X-API-Key = apiKey
```

## Test Runner

**Archivo:** `TestRunner.java`

Creé un runner de JUnit 5 que ejecuta todos los features:

```java
public class TestRunner {
    @Karate.Test
    Karate testAll() {
        return Karate.run("classpath:features").relativeTo(getClass());
    }
}
```

Este runner permite:
- Ejecutar todos los features con un solo comando
- Generar reportes consolidados
- Integrar con sistemas de CI/CD

## Configuración Maven

**Archivo:** `pom.xml`

Configuré las dependencias y plugins necesarios:

```xml
<properties>
    <java.version>17</java.version>
    <karate.version>1.4.1</karate.version>
</properties>

<dependencies>
    <dependency>
        <groupId>com.intuit.karate</groupId>
        <artifactId>karate-junit5</artifactId>
        <version>${karate.version}</version>
        <scope>test</scope>
    </dependency>
</dependencies>
```

## Ejecución de las Pruebas

Para ejecutar el proyecto, utilicé los siguientes comandos:

```powershell
# 1. Compilar el proyecto y descargar dependencias
mvn clean install -DskipTests

# 2. Ejecutar todos los tests
mvn test

# 3. Ejecutar un feature específico (opcional)
mvn test -Dkarate.options="classpath:features/CreateUser.feature"
```

## Resultados y Reportes

Después de cada ejecución, Karate genera reportes HTML automáticamente en:
```
target/karate-reports/karate-summary.html
```

Los reportes incluyen:
- Resumen de escenarios ejecutados (passed/failed)
- Detalles de cada request y response
- Tiempos de ejecución
- Screenshots de errores (si los hay)
- Timeline de la ejecución

Puedo abrir el reporte con:
```powershell
start target\karate-reports\karate-summary.html
```

## Validaciones Implementadas

### Códigos de Estado HTTP
- 201 para creación exitosa (POST)
- 200 para consulta y actualización exitosa (GET, PUT)

### Validaciones de Datos
- **Presencia de campos:** Usando `#present`
- **Tipos de datos:** Usando `#string`, `#number`, `#array`
- **Formato de fechas:** Regex para ISO 8601
- **Formato de emails:** Regex estándar
- **Cantidad de elementos:** Usando `assert` para comparaciones numéricas

### Validaciones Avanzadas
- Comparación de timestamps para verificar cambios
- Validación de cada elemento en arrays usando `match each`
- Verificación de estructura completa de respuestas

## Decisiones Técnicas

1. **Java 17:** Elegí la versión LTS más reciente para mejor soporte y rendimiento

2. **Karate 1.4.1:** Versión estable con todas las características necesarias

3. **Background en cada feature:** Decidí incluir la configuración de URL y headers en cada feature para mayor claridad

4. **Validaciones exhaustivas:** Además de los requisitos mínimos, agregué validaciones adicionales para mayor cobertura

5. **Expresiones regulares:** Usé regex para validaciones de formato más robustas que simples comparaciones de strings

## Mejoras Implementadas

Más allá de los requisitos, agregué:

- Validación de formato de fecha ISO 8601 en todos los timestamps
- Verificación de tipos de datos en las respuestas
- Validación de estructura completa de las respuestas de paginación
- Comparación temporal en el test de actualización
- Comentarios descriptivos en el código
- README completo con instrucciones de instalación y ejecución

## Requisitos Previos

Para ejecutar este proyecto se necesita:

1. **Java JDK 17 o superior**
   ```powershell
   java -version
   ```

2. **Apache Maven**
   ```powershell
   mvn -version
   ```

3. **Conexión a internet** para descargar dependencias y acceder a la API

## Conclusiones

Completé exitosamente los tres escenarios obligatorios:

1. **POST /users:** Validación de código 201, campos `id` y `createdAt`
2. **GET /users?page=2:** Validación de código 200, más de 5 usuarios, formato de email con regex
3. **PUT /users/2:** Validación de código 200, cambio en `updatedAt`

El proyecto está completamente funcional, documentado y listo para ejecutarse. Implementé todas las validaciones solicitadas y agregué pruebas adicionales para asegurar la robustez de los tests.

La sintaxis de Karate me permitió escribir pruebas legibles y mantenibles sin necesidad de código complejo, utilizando el enfoque BDD que facilita la comprensión de los casos de prueba por parte de todo el equipo.
