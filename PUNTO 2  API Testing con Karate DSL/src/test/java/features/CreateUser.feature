Feature: Crear Usuario
  Como usuario de la API
  Quiero crear un nuevo usuario
  Para validar que el endpoint POST funciona correctamente

  Background:
    * url baseUrl
    * header X-API-Key = apiKey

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
    # Validar que id es un string (la API devuelve el id como string)
    And match response.id == '#string'
    # Validar que createdAt tiene formato de fecha ISO
    And match response.createdAt == '#regex \\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.\\d{3}Z'
