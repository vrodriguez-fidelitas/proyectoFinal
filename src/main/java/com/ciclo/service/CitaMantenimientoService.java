package com.ciclo.service;

import com.ciclo.domain.CitaMantenimiento;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface CitaMantenimientoService {

    List<CitaMantenimiento> getCitas();

    CitaMantenimiento getCita(Long idCita);

    boolean horarioDisponible(LocalDate fecha, LocalTime hora);

    CitaMantenimiento agendarCita(CitaMantenimiento cita);

    void cancelarCita(Long idCita);
}