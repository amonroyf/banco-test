package com.banco.cuentas;

import com.banco.cuentas.application.MovimientoService;
import com.banco.cuentas.domain.model.ClienteSnapshot;
import com.banco.cuentas.domain.model.Cuenta;
import com.banco.cuentas.domain.model.TipoMovimiento;
import com.banco.cuentas.domain.port.out.ClienteSnapshotRepositoryPort;
import com.banco.cuentas.domain.port.out.CuentaRepositoryPort;
import com.banco.cuentas.domain.port.out.MovimientoRepositoryPort;
import com.banco.cuentas.infrastructure.messaging.ClienteEvento;
import com.banco.cuentas.infrastructure.messaging.ClienteEventListener;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:cuentasdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.rabbitmq.listener.simple.auto-startup=false"
})
class CuentaMovimientoIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper om;
    @Autowired
    ClienteSnapshotRepositoryPort snapshotRepo;
    @Autowired
    CuentaRepositoryPort cuentaRepo;
    @Autowired
    MovimientoRepositoryPort movRepo;
    @Autowired
    MovimientoService movimientoService;
    @Autowired
    ClienteEventListener listener;

    @BeforeEach
    void sincronizarCliente() {
        if (snapshotRepo.findById(1L).isEmpty()) {
            ClienteSnapshot s = new ClienteSnapshot();
            s.setClienteId(1L);
            s.setIdentificacion(1700000001L);
            s.setNombre("José Lema");
            s.setEstado(true);
            s.setUpdatedAt(LocalDateTime.now());
            snapshotRepo.save(s);
        }
    }

    @Test
    void crearCuentaMovimientosYSaldoNoDisponible() throws Exception {
        // Crear cuenta
        mvc.perform(post("/api/cuentas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numeroCuenta":990001,"tipoCuenta":"AHORRO",
                                 "saldoInicial":500,"estado":true,"clienteId":1}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldoActual").value(500.0));

        // Retiro permitido
        mvc.perform(post("/api/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numeroCuenta":990001,"tipoMovimiento":"RETIRO","valor":100}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldo").value(400.0));

        // Retiro mayor al saldo
        mvc.perform(post("/api/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numeroCuenta":990001,"tipoMovimiento":"RETIRO","valor":1000}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SALDO_NO_DISPONIBLE"))
                .andExpect(jsonPath("$.message").value("Saldo no disponible"));

        // El saldo no cambió
        mvc.perform(get("/api/cuentas/990001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoActual").value(400.0));
    }

    @Test
    void reporteEstadoDeCuenta() throws Exception {
        mvc.perform(post("/api/cuentas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numeroCuenta":990002,"tipoCuenta":"AHORRO",
                                 "saldoInicial":540,"estado":true,"clienteId":1}"""))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numeroCuenta":990002,"tipoMovimiento":"RETIRO","valor":540}"""))
                .andExpect(status().isCreated());

        LocalDate hoy = LocalDate.now();
        MvcResult result = mvc.perform(get("/api/reportes")
                        .param("fechaInicio", hoy.toString())
                        .param("fechaFin", hoy.toString())
                        .param("clienteId", "1"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = om.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(1, body.get("clienteId").asInt());
        assertEquals("José Lema", body.get("cliente").asText());

        JsonNode cuenta = null;
        for (JsonNode c : body.get("cuentas")) {
            if (c.get("numeroCuenta").asLong() == 990002L) cuenta = c;
        }
        assertTrue(cuenta != null, "La cuenta 990002 debe aparecer en el reporte");
        assertEquals(1, cuenta.get("movimientos").size());
        assertEquals(0, cuenta.get("saldoActual").decimalValue().compareTo(java.math.BigDecimal.ZERO));
        assertEquals(-540, cuenta.get("movimientos").get(0).get("valor").asInt());
    }

    @Test
    void reporteClienteNoSincronizado_devuelve404() throws Exception {
        mvc.perform(get("/api/reportes")
                        .param("fechaInicio", "2022-02-01")
                        .param("fechaFin", "2022-02-28")
                        .param("clienteId", "999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CLIENTE_NO_SINCRONIZADO"));
    }

    @Test
    void reporteRangoInvalido_devuelve400() throws Exception {
        mvc.perform(get("/api/reportes")
                        .param("fechaInicio", "2022-03-01")
                        .param("fechaFin", "2022-02-01")
                        .param("clienteId", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ARGUMENTO_INVALIDO"));
    }

    @Test
    void cuentaDuplicada_devuelve400() throws Exception {
        String body = """
                {"numeroCuenta":990003,"tipoCuenta":"AHORRO",
                 "saldoInicial":100,"estado":true,"clienteId":1}""";
        mvc.perform(post("/api/cuentas")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/cuentas")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REGLA_NEGOCIO"));
    }

    @Test
    void eliminarCliente_eliminaCuentasYMovimientosEnCascada() throws Exception {
        ClienteSnapshot s = new ClienteSnapshot();
        s.setClienteId(50L);
        s.setIdentificacion(1700000050L);
        s.setNombre("Cliente Cascade");
        s.setEstado(true);
        s.setUpdatedAt(LocalDateTime.now());
        snapshotRepo.save(s);

        mvc.perform(post("/api/cuentas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numeroCuenta":990006,"tipoCuenta":"AHORRO",
                                 "saldoInicial":100,"estado":true,"clienteId":50}"""))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numeroCuenta":990006,"tipoMovimiento":"RETIRO","valor":30}"""))
                .andExpect(status().isCreated());

        listener.onEvent(new ClienteEvento("eliminado", 50L, null, null, null));

        assertTrue(snapshotRepo.findById(50L).isEmpty());
        assertTrue(cuentaRepo.findByNumero(990006L).isEmpty());
        assertTrue(movRepo.findByNumeroCuenta(990006L).isEmpty());
        mvc.perform(get("/api/cuentas/990006"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CUENTA_NO_ENCONTRADA"));
    }

    @Test
    void idempotencyKey_repetida_noDuplicaElMovimiento() throws Exception {
        mvc.perform(post("/api/cuentas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numeroCuenta":990007,"tipoCuenta":"AHORRO",
                                 "saldoInicial":100,"estado":true,"clienteId":1}"""))
                .andExpect(status().isCreated());

        String retiro = """
                {"numeroCuenta":990007,"tipoMovimiento":"RETIRO","valor":80}""";
        mvc.perform(post("/api/movimientos")
                        .header("Idempotency-Key", "retiro-990007-1")
                        .contentType(MediaType.APPLICATION_JSON).content(retiro))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldo").value(20.0));

        // Reintento con la misma clave: se rechaza y el saldo no cambia.
        mvc.perform(post("/api/movimientos")
                        .header("Idempotency-Key", "retiro-990007-1")
                        .contentType(MediaType.APPLICATION_JSON).content(retiro))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCIA_DUPLICADA"));

        assertEquals(1, movRepo.findByNumeroCuenta(990007L).size());
        assertEquals(0, new BigDecimal("20").compareTo(
                cuentaRepo.findByNumero(990007L).orElseThrow().getSaldoActual()));
    }

    @Test
    void retirosConcurrentes_protegenElSaldo() throws Exception {
        mvc.perform(post("/api/cuentas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numeroCuenta":990005,"tipoCuenta":"AHORRO",
                                 "saldoInicial":100,"estado":true,"clienteId":1}"""))
                .andExpect(status().isCreated());

        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Callable<Boolean> retiro = () -> {
            barrier.await();
            try {
                movimientoService.registrar(990005L, TipoMovimiento.RETIRO, new BigDecimal("80"), null);
                return true;
            } catch (Exception ex) {
                return false;
            }
        };
        Future<Boolean> f1 = pool.submit(retiro);
        Future<Boolean> f2 = pool.submit(retiro);
        boolean ok1 = f1.get(10, TimeUnit.SECONDS);
        boolean ok2 = f2.get(10, TimeUnit.SECONDS);
        pool.shutdown();

        assertTrue(ok1 ^ ok2, "Solo un retiro concurrente debe tener éxito");
        Cuenta cuenta = cuentaRepo.findByNumero(990005L).orElseThrow();
        assertEquals(0, new BigDecimal("20").compareTo(cuenta.getSaldoActual()));
        assertEquals(1, movRepo.findByNumeroCuenta(990005L).size());
    }
}
