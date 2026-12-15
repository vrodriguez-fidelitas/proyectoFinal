package com.ciclo.service.impl;

import com.ciclo.domain.CitaMantenimiento;
import com.ciclo.repository.CitaMantenimientoRepository;
import com.ciclo.service.CitaMantenimientoService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CitaMantenimientoServiceImpl implements CitaMantenimientoService {

    @Autowired
    private CitaMantenimientoRepository citaRepository;

    @Override
    @Transactional(readOnly = true)
    public List<CitaMantenimiento> getCitas() {
        return citaRepository.findAllByOrderByFechaDescHoraAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public CitaMantenimiento getCita(Long idCita) {
        return citaRepository.findById(idCita).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean horarioDisponible(LocalDate fecha, LocalTime hora) {
        return !citaRepository.existsByFechaAndHoraAndEstadoNot(fecha, hora, "Cancelada");
    }

    @Override
    @Transactional
    public CitaMantenimiento agendarCita(CitaMantenimiento cita) {
        if (!horarioDisponible(cita.getFecha(), cita.getHora())) {
            throw new IllegalStateException("El horario seleccionado (" + cita.getFecha() + " a las " + cita.getHora() + ") ya está ocupado.");
        }
        String codigo = "CITA-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        cita.setCodigoConfirmacion(codigo);
        cita.setEstado("Confirmada");
        return citaRepository.save(cita);
    }

    @Override
    @Transactional
    public void cancelarCita(Long idCita) {
        CitaMantenimiento cita = citaRepository.findById(idCita).orElse(null);
        if (cita != null) {
            cita.setEstado("Cancelada");
            citaRepository.save(cita);
        }
    }
}