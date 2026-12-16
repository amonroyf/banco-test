package com.banco.clientes;

import com.intuit.karate.junit5.Karate;
import org.junit.jupiter.api.Disabled;

class KarateRunnerTest {

    // Requiere el servicio cliente-persona levantado en http://localhost:8081
    // (por ejemplo: docker compose up -d --build). Quitar @Disabled para ejecutarlo.
    @Disabled("Requiere cliente-persona disponible en :8081")
    @Karate.Test
    Karate runClientes() {
        return Karate.run("classpath:karate/clientes.feature")
                .systemProperty("baseUrl", "http://localhost:8081");
    }
}
