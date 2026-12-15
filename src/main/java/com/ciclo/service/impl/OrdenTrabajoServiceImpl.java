package com.ciclo.service.impl;

import com.ciclo.domain.OrdenTrabajo;
import com.ciclo.repository.OrdenTrabajoRepository;
import com.ciclo.service.OrdenTrabajoService;
import com.ciclo.service.TallerService;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrdenTrabajoServiceImpl implements OrdenTrabajoService {

    @Autowired
    private OrdenTrabajoRepository ordenRepository;

    @Autowired
    private TallerService taller;

    @Override
    @Transactional(readOnly = true)
    public List<OrdenTrabajo> getOrdenes() {

        return ordenRepository
                .findAllByOrderByFechaRegistroDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public OrdenTrabajo getOrden(Long idOrden) {

        return ordenRepository
                .findById(idOrden)
                .orElse(null);
    }

    @Override
    @Transactional
    public OrdenTrabajo crearOrden(OrdenTrabajo orden) {

        long consecutivo = ordenRepository.count() + 1;

        String numeroUnico = String.format(
                "OT-%d-%04d",
                Year.now().getValue(),
                consecutivo
        );

        orden.setNumeroOrden(numeroUnico);
        orden.setEstado("Pendiente");
        orden.setFechaRegistro(LocalDateTime.now());

        return ordenRepository.save(orden);
    }

    @Override
    @Transactional
    public void cambiarEstado(
            Long idOrden,
            String nuevoEstado
    ) {

        taller.estado(idOrden, nuevoEstado);
    }
}