Feature: Clientes API

  Background:
    * url baseUrl = 'http://localhost:8081'

  Scenario: Crear y obtener cliente
    Given path 'api/clientes'
    And request { identificacion: 1700000001, clienteId: 1, nombre: 'José Lema',
                  genero: 'M', edad: 30, direccion: 'Otavalo',
                  telefono: '098254185', contrasena: '1234', estado: true }
    When method post
    Then status 201
    And match response.nombre == 'José Lema'

    Given path 'api/clientes/1'
    When method get
    Then status 200
    And match response.clienteId == 1
