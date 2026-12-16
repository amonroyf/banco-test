package com.banco.clientes.domain;

import com.banco.clientes.domain.model.Cliente;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClienteTest {

    private Cliente clienteValido() {
        Cliente c = new Cliente();
        c.setIdentificacion(1700000001L);
        c.setClienteId(1L);
        c.setNombre("José Lema");
        c.setContrasena("1234");
        c.setEstado(true);
        return c;
    }

    @Test
    void clienteValido_noLanzaExcepcion() {
        assertDoesNotThrow(() -> clienteValido().validarDatos());
    }

    @Test
    void sinNombre_lanzaExcepcion() {
        Cliente c = clienteValido();
        c.setNombre("  ");
        IllegalArgumentException ex =
                assertThrows(IllegalArgumentException.class, c::validarDatos);
        assertEquals("El nombre es obligatorio", ex.getMessage());
    }

    @Test
    void sinIdentificacion_lanzaExcepcion() {
        Cliente c = clienteValido();
        c.setIdentificacion(null);
        assertThrows(IllegalArgumentException.class, c::validarDatos);
    }

    @Test
    void sinContrasena_lanzaExcepcion() {
        Cliente c = clienteValido();
        c.setContrasena(null);
        assertThrows(IllegalArgumentException.class, c::validarDatos);
    }

    @Test
    void activarYDesactivar_cambiaEstado() {
        Cliente c = clienteValido();
        c.desactivar();
        assertFalse(c.estaActivo());
        c.activar();
        assertTrue(c.estaActivo());
    }
}
