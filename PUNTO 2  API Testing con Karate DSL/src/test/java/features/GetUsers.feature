Feature: Obtener Lista de Usuarios
  Como usuario de la API
  Quiero obtener la lista de usuarios
  Para validar que el endpoint GET funciona correctamente

  Background:
    * url baseUrl
    * header X-API-Key = apiKey

  Scenario: Obtener lista de usuarios de la página 2
    Given path '/users'
    And param page = 2
    When method GET
    Then status 200
    # Validar que la respuesta tiene la estructura esperada
    And match response.page == 2
    And match response.data == '#present'
    And match response.data == '#array'
    # Validar que existen más de 5 usuarios
    And assert response.data.length > 5
    # Validar formato de email para cada usuario usando regex
    And match each response.data[*].email == '#regex ^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$'
    # Validaciones adicionales
    And assert response.total > 5
    And match response.per_page == '#number'
    And match response.total_pages == '#number'
