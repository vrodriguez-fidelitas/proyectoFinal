package com.ciclo.repository;

import com.ciclo.domain.OrdenTrabajo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrdenTrabajoRepository extends JpaRepository<OrdenTrabajo, Long> {

    List<OrdenTrabajo> findAllByOrderByFechaRegistroDesc();
}