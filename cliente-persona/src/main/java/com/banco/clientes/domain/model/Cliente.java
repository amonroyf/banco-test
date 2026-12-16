package com.banco.clientes.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cliente")
@PrimaryKeyJoinColumn(name = "identificacion")
@DiscriminatorValue("Cliente")
@Getter
@Setter
@NoArgsConstructor
public class Cliente extends Persona {

    @Column(name = "cliente_id", unique = true, nullable = false)
    private Long clienteId;

    @Column(nullable = false)
    private String contrasena;

    @Column(nullable = false)
    private Boolean estado = Boolean.TRUE;

    // -------- Lógica de dominio (testeada en F5) --------
    public void validarDatos() {
        if (getNombre() == null || getNombre().isBlank())
            throw new IllegalArgumentException("El nombre es obligatorio");
        if (getIdentificacion() == null)
            throw new IllegalArgumentException("La identificación es obligatoria");
        if (clienteId == null)
            throw new IllegalArgumentException("El clienteId es obligatorio");
        if (contrasena == null || contrasena.isBlank())
            throw new IllegalArgumentException("La contraseña es obligatoria");
    }

    public void actualizarDatos(Cliente cambios) {
        setNombre(cambios.getNombre());
        setGenero(cambios.getGenero());
        setEdad(cambios.getEdad());
        setDireccion(cambios.getDireccion());
        setTelefono(cambios.getTelefono());
        this.contrasena = cambios.getContrasena();
        this.estado = cambios.getEstado();
    }

    public void activar() {
        this.estado = Boolean.TRUE;
    }

    public void desactivar() {
        this.estado = Boolean.FALSE;
    }
}
