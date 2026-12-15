package com.ciclo.repository;

import com.ciclo.domain.CitaMantenimiento;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CitaMantenimientoRepository extends JpaRepository<CitaMantenimiento, Long> {

    boolean existsByFechaAndHoraAndEstadoNot(LocalDate fecha, LocalTime hora, String estado);

    List<CitaMantenimiento> findAllByOrderByFechaDescHoraAsc();
}