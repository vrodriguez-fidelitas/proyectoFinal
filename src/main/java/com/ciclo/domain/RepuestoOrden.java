package com.ciclo.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class RepuestoOrden {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false)
    public OrdenTrabajo orden;

    @ManyToOne(optional = false)
    public ProductoAccesorio repuesto;

    public int cantidad;

    @Column(precision = 12, scale = 2)
    public BigDecimal precio;
}