package com.ciclo.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class HistorialOrden {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false)
    public OrdenTrabajo orden;

    public String anterior;
    public String nuevo;

    public LocalDateTime fecha = LocalDateTime.now();
}