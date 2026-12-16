package com.banco.cuentas;

import com.banco.cuentas.domain.model.ClienteSnapshot;
import com.banco.cuentas.domain.port.out.ClienteSnapshotRepositoryPort;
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

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;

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
}
