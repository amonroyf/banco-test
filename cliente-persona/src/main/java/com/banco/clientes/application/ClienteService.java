package com.banco.clientes.application;

import com.banco.clientes.domain.exception.BusinessException;
import com.banco.clientes.domain.exception.ClienteNotFoundException;
import com.banco.clientes.domain.model.Cliente;
import com.banco.clientes.domain.port.in.ClienteUseCase;
import com.banco.clientes.domain.port.out.ClienteRepositoryPort;
import com.banco.clientes.domain.port.out.EventPublisherPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ClienteService implements ClienteUseCase {

    private final ClienteRepositoryPort repository;
    private final EventPublisherPort publisher;

    @Override
    @Transactional
    public Cliente crear(Cliente c) {
        c.validarDatos();
        if (repository.existsById(c.getClienteId()))
            throw new BusinessException("El cliente ya existe");
        Cliente saved = repository.save(c);
        publisher.publicarClienteCreado(saved);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Cliente obtener(Long clienteId) {
        return repository.findById(clienteId)
                .orElseThrow(() -> new ClienteNotFoundException(clienteId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Cliente> listar() {
        return repository.findAll();
    }

    @Override
    @Transactional
    public Cliente actualizar(Long clienteId, Cliente cambios) {
        Cliente actual = obtener(clienteId);
        actual.setNombre(cambios.getNombre());
        actual.setGenero(cambios.getGenero());
        actual.setEdad(cambios.getEdad());
        actual.setDireccion(cambios.getDireccion());
        actual.setTelefono(cambios.getTelefono());
        actual.setContrasena(cambios.getContrasena());
        actual.setEstado(cambios.getEstado());
        actual.validarDatos();
        Cliente saved = repository.save(actual);
        publisher.publicarClienteActualizado(saved);
        return saved;
    }

    @Override
    @Transactional
    public void eliminar(Long clienteId) {
        obtener(clienteId);          // throws si no existe
        repository.deleteById(clienteId);
        publisher.publicarClienteEliminado(clienteId);
    }

    @Override
    @Transactional
    public Cliente cambiarEstado(Long clienteId, boolean estado) {
        Cliente c = obtener(clienteId);
        if (estado) c.activar();
        else c.desactivar();
        Cliente saved = repository.save(c);
        publisher.publicarClienteActualizado(saved);
        return saved;
    }
}
