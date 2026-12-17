#!/usr/bin/env bash
# Demo automática de punta a punta (smoke / E2E) del stack banco-test.
# Uso: ./demo.sh
# Ejecuta los tests (F5/F6), reinicia el stack desde cero y recorre todo el flujo
# mostrando cada request, cada respuesta y el estado de RabbitMQ.
set -uo pipefail
cd "$(dirname "$0")"

if docker info >/dev/null 2>&1; then
  DK=(docker)
else
  DK=(sudo docker)
fi

step() { printf '\n\033[1;36m━━━ %s ━━━\033[0m\n' "$*"; }
info() { printf '%s\n' "$*"; }
ok()   { printf '\033[1;32m✓ %s\033[0m\n' "$*"; }
fail() { printf '\033[1;31m✗ %s\033[0m\n' "$*"; exit 1; }

HTTP_STATUS=""
HTTP_BODY=""

# Muestra el request, el status HTTP y el JSON de respuesta.
# Uso: http METODO URL [JSON] [HEADER_EXTRA]
http() {
  local method=$1 url=$2 data=${3:-} extra=${4:-}
  local -a args=(-sS --max-time 10 -w $'\n%{http_code}' -X "$method" "$url")
  info "→ $method $url"
  if [ -n "$extra" ]; then
    info "  $extra"
    args+=(-H "$extra")
  fi
  if [ -n "$data" ]; then
    info "  $data"
    args+=(-H 'Content-Type: application/json' -d "$data")
  fi
  local out
  out=$(curl "${args[@]}")
  HTTP_STATUS=$(printf '%s\n' "$out" | tail -n 1)
  HTTP_BODY=$(printf '%s\n' "$out" | sed '$d')
  info "← HTTP $HTTP_STATUS"
  if [ -n "$HTTP_BODY" ]; then
    printf '%s\n' "$HTTP_BODY" | jq . 2>/dev/null || printf '%s\n' "$HTTP_BODY"
  fi
}

expect() {
  [ "$HTTP_STATUS" = "$1" ] || fail "Se esperaba HTTP $1 y llegó HTTP $HTTP_STATUS"
}

# Corre mvn test dentro de la imagen de Maven (no requiere Maven local).
# Usa una copia temporal para no dejar target/ en el proyecto.
run_tests() {
  local module=$1 tmp log rc=0
  tmp=$(mktemp -d)
  cp -r "$module" "$tmp/$module"
  log="$tmp/mvn.log"
  "${DK[@]}" run --rm -v "$tmp/$module:/app" -v banco-m2:/root/.m2 -w /app \
      maven:3.9-eclipse-temurin-17 mvn -B test >"$log" 2>&1 || rc=$?
  if [ "$rc" -eq 0 ]; then
    grep -E 'Running |Tests run:|BUILD' "$log"
  else
    cat "$log"
  fi
  # La copia la crea el contenedor como root; se limpia desde dentro.
  "${DK[@]}" run --rm -v "$tmp:/w" --entrypoint sh \
    maven:3.9-eclipse-temurin-17 -c 'rm -rf /w/*' >/dev/null 2>&1 || true
  rm -rf "$tmp"
  [ "$rc" -eq 0 ] || fail "Fallaron los tests de $module"
  ok "Tests de $module OK"
}

sql_cuentas() {
  "${DK[@]}" compose exec -T postgres \
    psql -U postgres -d cuentas_db -tAc "$1"
}

snapshots() {
  info "Tabla cliente_snapshot en cuentas_db (datos que llegaron por RabbitMQ):"
  "${DK[@]}" compose exec -T postgres psql -U postgres -d cuentas_db \
    -c "SELECT cliente_id, identificacion, nombre, estado FROM cliente_snapshot ORDER BY cliente_id;"
}

wait_snapshot() {
  local query=$1 expected=$2
  for _ in $(seq 1 40); do
    [ "$(sql_cuentas "$query")" = "$expected" ] && return 0
    sleep 0.5
  done
  fail "El snapshot no llegó a tiempo ($query)"
}

queue_state() {
  info "Cola clientes.queue en vivo (rabbitmqctl):"
  "${DK[@]}" compose exec -T rabbitmq \
    rabbitmqctl list_queues -p / name messages_ready messages_unacknowledged consumers 2>/dev/null \
    | grep -E '^(name|clientes)' || true
}

# Contadores acumulados de la cola (RabbitMQ los publica cada ~5 s).
rabbit_counters() {
  local min=$1 json
  for _ in $(seq 1 15); do
    json=$(curl -s -u guest:guest http://localhost:15672/api/queues/%2F/clientes.queue)
    [ "$(printf '%s' "$json" | jq -r '.message_stats.publish // 0')" -ge "$min" ] && break
    sleep 1
  done
  printf '%s' "$json" | jq '{
    publicados: (.message_stats.publish // 0),
    entregados: (.message_stats.deliver_get // 0),
    confirmados: (.message_stats.ack // 0),
    pendientes: (.messages_ready // 0),
    consumidores: (.consumers // 0)
  }'
}

BASE_CLI=http://localhost:8081
BASE_CUE=http://localhost:8082

step "0/8 · Tests unitarios e integración (F5, F6)"
info "cliente-persona (ClienteTest + ClienteIntegrationTest):"
run_tests cliente-persona
info "cuenta-movimiento (MovimientoServiceTest, ClienteEventoConverterTest, CuentaMovimientoIntegrationTest):"
run_tests cuenta-movimiento

step "1/8 · Levantar el stack desde cero (down -v + up --build --wait -d)"
info "Esto borra los datos de la demo anterior y reconstruye las imágenes."
"${DK[@]}" compose down -v --remove-orphans >/dev/null 2>&1 || true
# --wait espera a que postgres, rabbitmq y ambos servicios pasen su healthcheck.
"${DK[@]}" compose up --build --wait -d
"${DK[@]}" compose ps

step "2/8 · Datos semilla"
http GET "$BASE_CLI/api/clientes"
expect 200
http GET "$BASE_CUE/api/cuentas"
expect 200

step "3/8 · Flujo asíncrono: cliente-persona → RabbitMQ → cuenta-movimiento"
info "Estado inicial de la cola clientes.queue:"
queue_state

info "Un cliente que no existe en el snapshot de cuentas no puede tener cuenta:"
http POST "$BASE_CUE/api/cuentas" \
  '{"numeroCuenta":700100,"tipoCuenta":"AHORRO","saldoInicial":1000,"estado":true,"clienteId":999}'
expect 404
printf '%s\n' "$HTTP_BODY" | jq -r '"  code = " + .code'

info "Ahora creamos el cliente 100 en cliente-persona (publica cliente.creado):"
http POST "$BASE_CLI/api/clientes" \
  '{"identificacion":1700000100,"clienteId":100,"nombre":"Cliente Demo","genero":"M","edad":30,"direccion":"Quito","telefono":"0999999999","contrasena":"1234","estado":true}'
expect 201

wait_snapshot "SELECT count(*) FROM cliente_snapshot WHERE cliente_id = 100" "1"
ok "El evento llegó y se guardó el snapshot en cuentas_db."
info "Cola después de consumir el evento (publicados = entregados = confirmados):"
queue_state
rabbit_counters 1
snapshots

info "Con el snapshot sincronizado, ahora sí se puede crear la cuenta del cliente 100:"
http POST "$BASE_CUE/api/cuentas" \
  '{"numeroCuenta":700100,"tipoCuenta":"AHORRO","saldoInicial":1000,"estado":true,"clienteId":100}'
expect 201

info "Crear la misma cuenta otra vez debe fallar con 400 REGLA_NEGOCIO:"
http POST "$BASE_CUE/api/cuentas" \
  '{"numeroCuenta":700100,"tipoCuenta":"AHORRO","saldoInicial":1000,"estado":true,"clienteId":100}'
expect 400
printf '%s\n' "$HTTP_BODY" | jq -r '"  code = " + .code'

step "4/8 · Movimientos: retiro, idempotencia, saldo no disponible y depósito"
info "Retiro de 575 con Idempotency-Key (saldo 1000 → 425):"
http POST "$BASE_CUE/api/movimientos" \
  '{"numeroCuenta":700100,"tipoMovimiento":"RETIRO","valor":575}' \
  'Idempotency-Key: demo-retiro-575'
expect 201

info "Reintento del mismo retiro con la misma Idempotency-Key (debe fallar con 409):"
http POST "$BASE_CUE/api/movimientos" \
  '{"numeroCuenta":700100,"tipoMovimiento":"RETIRO","valor":575}' \
  'Idempotency-Key: demo-retiro-575'
expect 409
printf '%s\n' "$HTTP_BODY" | jq -r '"  code = " + .code'
info "El saldo no se duplicó; sigue en 425:"
http GET "$BASE_CUE/api/cuentas/700100"
expect 200

info "Retiro de 5000 sobre saldo 425 (debe fallar con 400 SALDO_NO_DISPONIBLE):"
http POST "$BASE_CUE/api/movimientos" \
  '{"numeroCuenta":700100,"tipoMovimiento":"RETIRO","valor":5000}'
expect 400
printf '%s\n' "$HTTP_BODY" | jq -r '"  code = " + .code'

info "Depósito de 200 (saldo 425 → 625):"
http POST "$BASE_CUE/api/movimientos" \
  '{"numeroCuenta":700100,"tipoMovimiento":"DEPOSITO","valor":200}'
expect 201

info "Movimientos de la cuenta 700100:"
http GET "$BASE_CUE/api/movimientos?numeroCuenta=700100"
expect 200
info "Saldo actual de la cuenta 700100:"
http GET "$BASE_CUE/api/cuentas/700100"
expect 200

step "5/8 · Actualizar cliente y ver el evento cliente.actualizado"
http PUT "$BASE_CLI/api/clientes/100" \
  '{"identificacion":1700000100,"clienteId":100,"nombre":"Cliente Demo Actualizado","genero":"M","edad":31,"direccion":"Quito","telefono":"0999999999","contrasena":"1234","estado":true}'
expect 200
wait_snapshot "SELECT nombre FROM cliente_snapshot WHERE cliente_id = 100" "Cliente Demo Actualizado"
ok "El snapshot de cuentas_db se actualizó solo con el evento."
snapshots

step "6/8 · PATCH: cambiar estado del cliente a false"
http PATCH "$BASE_CLI/api/clientes/100/estado?estado=false"
expect 200
wait_snapshot "SELECT estado FROM cliente_snapshot WHERE cliente_id = 100" "f"
ok "El cambio de estado también se propagó por evento (estado = false)."
snapshots

step "7/8 · Reporte de estado de cuenta del cliente 100"
http GET "$BASE_CUE/api/reportes?fechaInicio=2020-01-01&fechaFin=2099-12-31&clienteId=100"
expect 200

info "Rango inválido (fechaInicio > fechaFin) debe fallar con 400:"
http GET "$BASE_CUE/api/reportes?fechaInicio=2099-12-31&fechaFin=2020-01-01&clienteId=100"
expect 400
printf '%s\n' "$HTTP_BODY" | jq -r '"  code = " + .code'

info "Reporte de un cliente inexistente debe fallar con 404 CLIENTE_NO_SINCRONIZADO:"
http GET "$BASE_CUE/api/reportes?fechaInicio=2020-01-01&fechaFin=2099-12-31&clienteId=999"
expect 404
printf '%s\n' "$HTTP_BODY" | jq -r '"  code = " + .code'

step "8/8 · Eliminar cliente y ver el borrado en cascada por cliente.eliminado"
http DELETE "$BASE_CLI/api/clientes/100"
expect 204
wait_snapshot "SELECT count(*) FROM cliente_snapshot WHERE cliente_id = 100" "0"
ok "El snapshot del cliente 100 se eliminó por el evento."
wait_snapshot "SELECT count(*) FROM cuenta WHERE cliente_id = 100" "0"
ok "Las cuentas del cliente 100 se eliminaron en cascada (sin huérfanas)."
info "Movimiento sobre la cuenta 700100 ya eliminada (debe dar 404 CUENTA_NO_ENCONTRADA):"
http POST "$BASE_CUE/api/movimientos" \
  '{"numeroCuenta":700100,"tipoMovimiento":"RETIRO","valor":100}'
expect 404
printf '%s\n' "$HTTP_BODY" | jq -r '"  code = " + .code'
snapshots
info "Cuentas restantes del cliente 100 en cuentas_db: $(sql_cuentas "SELECT count(*) FROM cuenta WHERE cliente_id = 100")"
info "Cola al final del recorrido (4 eventos publicados y consumidos):"
queue_state
rabbit_counters 4

step "Listo · Flujo completo verificado"
info "Servicios siguen arriba:"
info "  cliente-persona   http://localhost:8081/api/clientes"
info "  cuenta-movimiento http://localhost:8082/api/cuentas"
info "  RabbitMQ UI       http://localhost:15672  (guest / guest)"
info "Para apagar y limpiar todo:  ${DK[*]} compose down -v"
ok "Demo terminada sin errores."
