Feature: Actualizar Usuario
  Como usuario de la API
  Quiero actualizar un usuario existente
  Para validar que el endpoint PUT funciona correctamente

  Background:
    * url baseUrl
    * header X-API-Key = apiKey

  Scenario: Actualizar un usuario exitosamente
    # Primero guardamos la fecha actual para comparar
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
    
    # Validar que updatedAt está presente
    And match response.updatedAt == '#present'
    
    # Validar que updatedAt tiene formato de fecha ISO
    And match response.updatedAt == '#regex \\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.\\d{3}Z'
    
    # Validar que los datos se actualizaron
    And match response.name == 'Jane Smith'
    And match response.job == 'Senior Developer'
    
    # Validar que updatedAt es una fecha reciente (después del timestamp que guardamos)
    * def updatedAtTime = new Date(response.updatedAt).getTime()
    * def beforeTime = new Date(timestampBefore).getTime()
    * assert updatedAtTime >= beforeTime - 5000
