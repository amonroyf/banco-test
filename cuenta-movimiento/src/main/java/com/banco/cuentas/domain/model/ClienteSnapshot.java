package com.banco.cuentas.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "cliente_snapshot")
@Getter
@Setter
@NoArgsConstructor
public class ClienteSnapshot {

    @Id
    @Column(name = "cliente_id")
    private Long clienteId;

    private Long identificacion;
    private String nombre;
    private Boolean estado;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
