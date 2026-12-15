package com.ciclo.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
public class Lavado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne
    @JoinColumn(name = "id_orden")
    public OrdenTrabajo orden;

    @ManyToOne(optional = false)
    public Cliente cliente;

    @ManyToOne(optional = false)
    public Bicicleta bicicleta;

    public String tipo;

    @Column(precision = 12, scale = 2)
    public BigDecimal precio;

    public String estado = "Pendiente";

    public boolean pagado = false;

    public LocalDateTime fecha = LocalDateTime.now();
}