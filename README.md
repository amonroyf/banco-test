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

Espera ~30 s a que los cuatro servicios queden en `healthy` (o usa
`docker compose up --build --wait -d` para que el comando espere solo).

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
| POST   | `/api/movimientos`                   | Registrar depósito o retiro (201). Acepta header opcional `Idempotency-Key` |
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
| `CONFLICTO_CONCURRENCIA`      | 409  | Otra transacción modificó la cuenta primero         |
| `IDEMPOTENCIA_DUPLICADA`      | 409  | Se reenvió una `Idempotency-Key` ya usada            |
| `VALIDACION`                  | 400  | Falla la validación del request                     |
| `ARGUMENTO_INVALIDO`          | 400  | Argumento inválido (p. ej. `fechaInicio > fechaFin`)|

## Ejecutar los tests

Con Maven instalado:

    cd cliente-persona     && mvn test
    cd cuenta-movimiento   && mvn test

Con Docker (sin Maven local):

    docker run --rm -v "$PWD/cliente-persona:/app" -w /app maven:3.9-eclipse-temurin-17 mvn -B test
    docker run --rm -v "$PWD/cuenta-movimiento:/app" -w /app maven:3.9-eclipse-temurin-17 mvn -B test

`ClienteIntegrationTest` y `CuentaMovimientoIntegrationTest` usan MockMvc + H2 en
modo PostgreSQL (no necesitan Docker levantado).

`CuentaMovimientoIntegrationTest` incluye además pruebas de concurrencia (dos
retiros simultáneos), de idempotencia (`Idempotency-Key` repetida), del borrado
en cascada por evento y del rango inválido.

| Módulo              | Tests | Fallos |
|---------------------|-------|--------|
| `cliente-persona`   | 7     | 0      |
| `cuenta-movimiento` | 13    | 0      |
| Total               | 20    | 0      |

Salida real de `mvn -B test`:

```
=== cliente-persona ===
Running com.banco.clientes.domain.ClienteTest
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- in com.banco.clientes.domain.ClienteTest
Running com.banco.clientes.ClienteIntegrationTest
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- in com.banco.clientes.ClienteIntegrationTest
Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
=== cuenta-movimiento ===
Running com.banco.cuentas.CuentaMovimientoIntegrationTest
Tests run: 8, Failures: 0, Errors: 0, Skipped: 0 -- in com.banco.cuentas.CuentaMovimientoIntegrationTest
Running com.banco.cuentas.application.MovimientoServiceTest
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in com.banco.cuentas.application.MovimientoServiceTest
Running com.banco.cuentas.infrastructure.messaging.ClienteEventoConverterTest
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in com.banco.cuentas.infrastructure.messaging.ClienteEventoConverterTest
Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

## Importar la colección Postman

    postman/Banco.postman_collection.json  →  Import en Postman

Incluye todos los requests: clientes (CRUD), cuentas (CRUD parcial), movimientos
(depósito, retiro, saldo no disponible, idempotencia) y reporte.

### Demostrar idempotencia con Postman

En la carpeta `movimientos` hay dos requests que usan la misma clave
`Idempotency-Key: postman-retiro-478758-1` sobre la cuenta 478758 (saldo inicial
2000 en los datos semilla):

1. **POST · Retiro con Idempotency-Key (primera vez → 201)**: retira 575.
   Respuesta `201 Created`; el saldo de la cuenta 478758 queda en **1425.00**.
2. **POST · Reintento con la misma Idempotency-Key (→ 409 IDEMPOTENCIA_DUPLICADA)**:
   mismo cuerpo y misma clave. Respuesta `409 Conflict` con
   `code: IDEMPOTENCIA_DUPLICADA`.

Después de los dos requests el saldo de la cuenta 478758 sigue en **1425.00**
(2000 − 575 una sola vez) y existe un solo movimiento `-575.00`. Ejecútalos en
ese orden con los datos semilla limpios (`docker compose down -v` y levantar de
nuevo, o `./demo.sh`).

## Demo automática (ver todo el flujo)

    ./demo.sh

Es una prueba de humo (smoke test) de punta a punta con 9 pasos (0/8 a 8/8):

0. Ejecuta `mvn test` de ambos microservicios en Docker (F5 y F6).
1. Reinicia el stack desde cero con `docker compose up --build --wait -d`; espera
   a que pasen los healthchecks de Postgres, RabbitMQ y los dos servicios.
2. Muestra los datos semilla.
3. Flujo asíncrono: `404 CLIENTE_NO_SINCRONIZADO` → crear cliente → evento →
   snapshot → crear cuenta → cuenta duplicada `400 REGLA_NEGOCIO`.
4. Movimientos: retiro, reintento con la misma `Idempotency-Key` →
   `409 IDEMPOTENCIA_DUPLICADA` (el saldo no cambia), `400 SALDO_NO_DISPONIBLE`
   y depósito.
5. `PUT` cliente y snapshot actualizado por evento.
6. `PATCH /clientes/{id}/estado?estado=false` propagado por evento.
7. Reporte correcto, rango inválido `400` y cliente inexistente `404`.
8. `DELETE` cliente: snapshot, cuentas y movimientos eliminados en cascada;
   movimiento sobre la cuenta borrada da `404 CUENTA_NO_ENCONTRADA`.

Muestra en pantalla cada request, su respuesta HTTP, el estado del snapshot y de
la cola. Al terminar deja el stack levantado para inspeccionarlo en Postman o en
la UI de RabbitMQ.

Resumen real de una ejecución (recortado):

```
━━━ 0/8 · Tests unitarios e integración (F5, F6) ━━━
✓ Tests de cliente-persona OK        (7 tests, 0 fallos)
✓ Tests de cuenta-movimiento OK      (13 tests, 0 fallos)
━━━ 1/8 · Levantar el stack desde cero (down -v + up --build --wait -d) ━━━
... los 4 servicios quedan (healthy)
━━━ 4/8 · Movimientos: retiro, idempotencia, saldo no disponible y depósito ━━━
→ POST /api/movimientos  (Idempotency-Key: demo-retiro-575)  ← HTTP 201
→ POST /api/movimientos  (misma Idempotency-Key)             ← HTTP 409 IDEMPOTENCIA_DUPLICADA
→ GET  /api/cuentas/700100                                   ← HTTP 200 saldoActual 425.00
→ POST /api/movimientos  retiro 5000                         ← HTTP 400 SALDO_NO_DISPONIBLE
→ POST /api/movimientos  depósito 200                        ← HTTP 201 saldo 625.00
...
━━━ 8/8 · Eliminar cliente y ver el borrado en cascada por cliente.eliminado ━━━
→ DELETE /api/clientes/100                                   ← HTTP 204
✓ snapshot, cuentas y movimientos del cliente 100 eliminados
→ POST /api/movimientos  cuenta 700100                       ← HTTP 404 CUENTA_NO_ENCONTRADA
Cola clientes.queue: publicados 4, entregados 4, confirmados 4, pendientes 0, consumidores 1
✓ Demo terminada sin errores.
```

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
- **Concurrencia**: `Cuenta` tiene `@Version` (locking optimista). Si dos
  transacciones leen el mismo saldo y ambas intentan guardar, la segunda falla
  y responde `409 CONFLICTO_CONCURRENCIA`; el saldo no se corrompe. Hay un test
  con dos retiros simultáneos que lo verifica.
- **Política de borrado**: el `DELETE /api/clientes/{id}` está definido como
  *hard-delete* para el alcance de esta prueba. Publica `cliente.eliminado` y el
  consumidor borra en cascada el `cliente_snapshot`, las cuentas del cliente y
  sus movimientos, para no dejar cuentas huérfanas que sigan aceptando
  movimientos. El comportamiento es intencional y está comentado en
  `ClienteEventListener`. En un entorno bancario real se reemplazaría por
  *soft-delete* (`PATCH /api/clientes/{id}/estado?estado=false`, disponible) o
  por retención de movimientos por auditoría. La eliminación ocurre en una sola
  transacción (`@Transactional` en el listener).
- **Idempotencia**: `POST /api/movimientos` acepta el header opcional
  `Idempotency-Key`. La clave se guarda en `movimiento.idempotency_key` (columna
  `UNIQUE`); si se repite, responde `409 IDEMPOTENCIA_DUPLICADA` sin mover el
  saldo. Sin el header el request funciona igual que antes. Dos requests
  simultáneos con la misma clave los resuelve la restricción `UNIQUE`.
- **Consistencia eventual**: tras `POST /api/clientes`, el snapshot tarda
  milisegundos en llegar por RabbitMQ. Si se crea una cuenta justo antes de que
  llegue el evento, responde `404 CLIENTE_NO_SINCRONIZADO`; el cliente debe
  reintentar. El demo espera al snapshot solo para mostrar el orden.
- **Healthchecks**: ambos servicios exponen `/actuator/health` y el
  `docker-compose.yml` los marca `healthy` con ese endpoint.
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
