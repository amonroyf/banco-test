package com.banco.clientes.infrastructure.web;

import com.banco.clientes.domain.model.Cliente;
import com.banco.clientes.domain.port.in.ClienteUseCase;
import com.banco.clientes.infrastructure.web.dto.ClienteRequest;
import com.banco.clientes.infrastructure.web.dto.ClienteResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteUseCase useCase;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteResponse crear(@Valid @RequestBody ClienteRequest r) {
        return ClienteResponse.from(useCase.crear(toDomain(r)));
    }

    @GetMapping("/{clienteId}")
    public ClienteResponse obtener(@PathVariable Long clienteId) {
        return ClienteResponse.from(useCase.obtener(clienteId));
    }

    @GetMapping
    public List<ClienteResponse> listar() {
        return useCase.listar().stream().map(ClienteResponse::from).toList();
    }

    @PutMapping("/{clienteId}")
    public ClienteResponse actualizar(@PathVariable Long clienteId,
                                      @Valid @RequestBody ClienteRequest r) {
        return ClienteResponse.from(useCase.actualizar(clienteId, toDomain(r)));
    }

    @PatchMapping("/{clienteId}/estado")
    public ClienteResponse cambiarEstado(@PathVariable Long clienteId,
                                         @RequestParam boolean estado) {
        return ClienteResponse.from(useCase.cambiarEstado(clienteId, estado));
    }

    @DeleteMapping("/{clienteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long clienteId) {
        useCase.eliminar(clienteId);
    }

    private Cliente toDomain(ClienteRequest r) {
        Cliente c = new Cliente();
        c.setIdentificacion(r.identificacion());
        c.setClienteId(r.clienteId());
        c.setNombre(r.nombre());
        c.setGenero(r.genero());
        c.setEdad(r.edad());
        c.setDireccion(r.direccion());
        c.setTelefono(r.telefono());
        c.setContrasena(r.contrasena());
        c.setEstado(r.estado());
        return c;
    }
}
