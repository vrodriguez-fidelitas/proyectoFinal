package com.ciclo.service;

import com.ciclo.domain.OrdenTrabajo;
import java.util.List;

public interface OrdenTrabajoService {

    List<OrdenTrabajo> getOrdenes();

    OrdenTrabajo getOrden(Long idOrden);

    OrdenTrabajo crearOrden(OrdenTrabajo orden);

    void cambiarEstado(Long idOrden, String nuevoEstado);
}