package com.ciclo.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne
    public Venta venta;

    @ManyToOne
    public OrdenTrabajo orden;

    @ManyToOne
    public Lavado lavado;

    public String metodo;

    @Column(precision = 12, scale = 2)
    public BigDecimal monto;

    public LocalDateTime fecha = LocalDateTime.now();
}