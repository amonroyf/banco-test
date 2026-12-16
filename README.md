# Prueba Técnica — Banco (microservicios)

Solución con dos microservicios Spring Boot 3 (Java 17), PostgreSQL, RabbitMQ,
arquitectura hexagonal (Ports & Adapters) y comunicación asíncrona por eventos.

```
cliente-persona (:8081) ──► clientes_db
        │ publica cliente.creado / cliente.actualizado / cliente.eliminado
        ▼
   RabbitMQ (clientes.exchange) ──► clientes.queue
        │ consume
        ▼
cuenta-movimiento (:8082) ──► cuentas_db  (guarda un snapshot local del cliente)
```

## Requisitos

- Docker ≥ 24 y Docker Compose v2
- (Opcional) Java 17 + Maven 3.9 para correr tests localmente

## Levantar el stack

    docker compose up --build -d

Espera ~30 s a que los healthchecks de `postgres` y `rabbitmq` queden en `healthy`.

Servicios expuestos:

| Servicio            | URL                                  |
|---------------------|--------------------------------------|
| cliente-persona     | http://localhost:8081/api            |
| cuenta-movimiento   | http://localhost:8082/api            |
| RabbitMQ admin UI   | http://localhost:15672 (guest/guest) |

PostgreSQL se publica en el host en el puerto **5433** (`5433:5432`) para no
chocar con otro Postgres local en 5432. Los servicios se conectan por la red de
Docker a `postgres:5432`.

El script `base_datos.sql` se ejecuta la primera vez que arranca el contenedor de
Postgres (`docker-entrypoint-initdb.d`). Si reinicias limpiando volúmenes
(`docker compose down -v`), se vuelve a aplicar.

## Endpoints

### cliente-persona (:8081)

| Verbo  | Ruta                                | Descripción                          |
|--------|-------------------------------------|--------------------------------------|
| POST   | `/api/clientes`                     | Crear cliente (201)                  |
| GET    | `/api/clientes`                     | Listar clientes                      |
| GET    | `/api/clientes/{clienteId}`         | Obtener cliente por `clienteId`      |
| PUT    | `/api/clientes/{clienteId}`         | Actualizar cliente                   |
| PATCH  | `/api/clientes/{clienteId}/estado`  | Cambiar estado (`?estado=true/false`)|
| DELETE | `/api/clientes/{clienteId}`         | Eliminar cliente (204)               |

### cuenta-movimiento (:8082)

| Verbo  | Ruta                                 | Descripción                              |
|--------|--------------------------------------|------------------------------------------|
| POST   | `/api/cuentas`                       | Crear cuenta (201)                       |
| GET    | `/api/cuentas`                       | Listar cuentas (`?clienteId=` opcional)  |
| GET    | `/api/cuentas/{numeroCuenta}`        | Obtener cuenta                           |
| PUT    | `/api/cuentas/{numeroCuenta}`        | Actualizar cuenta                        |
| PATCH  | `/api/cuentas/{numeroCuenta}/estado` | Cambiar estado (`?estado=true/false`)    |
| POST   | `/api/movimientos`                   | Registrar depósito o retiro (201)        |
| GET    | `/api/movimientos`                   | Listar movimientos (`?numeroCuenta=`)    |
| GET    | `/api/movimientos/{id}`              | Obtener movimiento                       |
| PUT    | `/api/movimientos/{id}`              | Actualizar movimiento                    |
| GET    | `/api/reportes`                      | Reporte de estado de cuenta (ver abajo)  |

Reporte:

    GET /api/reportes?fechaInicio=2022-02-01&fechaFin=2022-02-28&clienteId=2

Respuesta JSON:

```json
{
  "clienteId": 2,
  "cliente": "Marianela Montalvo",
  "fechaInicio": "2022-02-01",
  "fechaFin": "2022-02-28",
  "cuentas": [
    {
      "numeroCuenta": 496825,
      "tipoCuenta": "AHORRO",
      "saldoInicial": 540.00,
      "saldoActual": 0.00,
      "estado": true,
      "movimientos": [
        {
          "fecha": "2022-02-10T10:15:30",
          "tipoMovimiento": "RETIRO",
          "valor": -540.00,
          "saldo": 0.00
        }
      ]
    }
  ]
}
```

## Formato de errores

```json
{
  "code": "SALDO_NO_DISPONIBLE",
  "message": "Saldo no disponible",
  "timestamp": "2026-12-16T10:15:30"
}
```

| `code`                        | HTTP | Cuándo                                              |
|-------------------------------|------|-----------------------------------------------------|
| `CLIENTE_NO_ENCONTRADO`       | 404  | El `clienteId` no existe                            |
| `CUENTA_NO_ENCONTRADA`        | 404  | El `numeroCuenta` no existe                         |
| `MOVIMIENTO_NO_ENCONTRADO`    | 404  | El movimiento no existe                             |
| `CLIENTE_NO_SINCRONIZADO`     | 404  | No hay snapshot local del cliente                   |
| `SALDO_NO_DISPONIBLE`         | 400  | Retiro mayor al saldo actual                        |
| `REGLA_NEGOCIO`               | 400  | Cliente o cuenta duplicada                          |
| `VALIDACION`                  | 400  | Falla la validación del request                     |
| `ARGUMENTO_INVALIDO`          | 400  | Argumento de dominio inválido                       |

## Ejecutar los tests

Con Maven instalado:

    cd cliente-persona     && mvn test
    cd cuenta-movimiento   && mvn test

Con Docker (sin Maven local):

    docker run --rm -v "$PWD/cliente-persona:/app" -w /app maven:3.9-eclipse-temurin-17 mvn -B test
    docker run --rm -v "$PWD/cuenta-movimiento:/app" -w /app maven:3.9-eclipse-temurin-17 mvn -B test

`ClienteIntegrationTest` y `CuentaMovimientoIntegrationTest` usan MockMvc + H2 en
modo PostgreSQL (no necesitan Docker levantado). `KarateRunnerTest` está
`@Disabled` por defecto porque llama al servicio en `:8081`; quítale el
`@Disabled` con el stack arriba para ejecutarlo.

## Importar la colección Postman

    postman/Banco.postman_collection.json  →  Import en Postman

Incluye todos los requests: clientes (CRUD), cuentas (CRUD parcial), movimientos
(depósito, retiro, saldo no disponible) y reporte.

## Prueba manual rápida (curl)

    # Retiro 575 de la cuenta 478758 (saldo 2000 → 1425)
    curl -X POST http://localhost:8082/api/movimientos \
      -H 'Content-Type: application/json' \
      -d '{"numeroCuenta":478758,"tipoMovimiento":"RETIRO","valor":575}'

    # Retiro 10 de la cuenta 495878 (saldo 0 → 400 SALDO_NO_DISPONIBLE)
    curl -X POST http://localhost:8082/api/movimientos \
      -H 'Content-Type: application/json' \
      -d '{"numeroCuenta":495878,"tipoMovimiento":"RETIRO","valor":10}'

    # Reporte
    curl 'http://localhost:8082/api/reportes?fechaInicio=2022-02-01&fechaFin=2022-02-28&clienteId=2'

## Arquitectura y decisiones

- **Hexagonal / Ports & Adapters**: `domain` (modelos, excepciones, puertos),
  `application` (casos de uso), `infrastructure` (web, persistencia, mensajería).
- **Herencia JPA**: `Cliente extends Persona` con `@Inheritance(JOINED)`.
  La columna `dtype` discrimina al cliente en la tabla `persona` (valor por
  defecto `'Cliente'` para los datos semilla).
- **RabbitMQ y no Kafka**: dos servicios y eventos de dominio simples; RabbitMQ
  tiene menor huella operativa y no necesita ZooKeeper/KRaft.
- **Comunicación asíncrona**: `cliente-persona` publica al exchange
  `clientes.exchange`; `cuenta-movimiento` consume `clientes.queue` y mantiene un
  `cliente_snapshot` local (read-model, CQRS-light). El reporte no depende de la
  disponibilidad de `cliente-persona`.
- **Saga coreografiada**: la creación del cliente se publica como evento y el
  snapshot se actualiza eventualmente. Hay una ventana corta de inconsistencia.
- **F3 (saldo no disponible)**: excepción de dominio
  `SaldoNoDisponibleException` → HTTP 400 `SALDO_NO_DISPONIBLE`. Es una
  precondición del cliente; 409 sería para conflictos de estado del recurso.
- **Resiliencia**: si el broker no está disponible, el publicador registra el
  error y no rompe el CRUD. El consumidor usa retry configurable
  (`spring.rabbitmq.listener.simple.retry.*`).
- **Motivo de `dtype`**: Hibernate 6 agrega la columna discriminadora en
  herencia `JOINED`; el script la crea con default `'Cliente'` para que los
  registros semilla se lean correctamente.

## Estructura del repositorio

```
banco-test/
├── base_datos.sql
├── docker-compose.yml
├── README.md
├── postman/Banco.postman_collection.json
├── cliente-persona/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/com/banco/clientes/...
│   └── src/test/java/com/banco/clientes/...
└── cuenta-movimiento/
    ├── Dockerfile
    ├── pom.xml
    └── src/main/java/com/banco/cuentas/...
    └── src/test/java/com/banco/cuentas/...
```
