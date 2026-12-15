package com.ciclo.controller;

import com.ciclo.domain.CitaMantenimiento;
import com.ciclo.service.BicicletaService;
import com.ciclo.service.CitaMantenimientoService;
import com.ciclo.service.ClienteService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/citas")
public class CitaController {

    @Autowired
    private CitaMantenimientoService citaService;

    @Autowired
    private ClienteService clienteService;

    @Autowired
    private BicicletaService bicicletaService;

    private List<LocalTime> getHorariosTaller() {
        return Arrays.asList(
                LocalTime.of(8, 0),
                LocalTime.of(9, 30),
                LocalTime.of(11, 0),
                LocalTime.of(13, 30),
                LocalTime.of(15, 0),
                LocalTime.of(16, 30)
        );
    }

    @GetMapping("/listado")
    public String listado(Model model) {
        if (!model.containsAttribute("cita")) {
            CitaMantenimiento nueva = new CitaMantenimiento();
            nueva.setFecha(LocalDate.now().plusDays(1));
            model.addAttribute("cita", nueva);
        }
        model.addAttribute("citas", citaService.getCitas());
        model.addAttribute("clientes", clienteService.getClientes());
        model.addAttribute("bicicletas", bicicletaService.getBicicletas());
        model.addAttribute("horarios", getHorariosTaller());
        return "citas/listado";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("cita") CitaMantenimiento cita,
                          BindingResult result,
                          RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.cita", result);
            redirectAttributes.addFlashAttribute("cita", cita);
            redirectAttributes.addFlashAttribute("error", "Por favor complete todos los campos obligatorios.");
            return "redirect:/citas/listado";
        }

        try {
            CitaMantenimiento guardada = citaService.agendarCita(cita);
            redirectAttributes.addFlashAttribute("citaConfirmada", guardada);
            return "redirect:/citas/confirmacion/" + guardada.getIdCita();
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("cita", cita);
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/citas/listado";
        }
    }

    @GetMapping("/confirmacion/{idCita}")
    public String confirmacion(@PathVariable("idCita") Long idCita, Model model) {
        CitaMantenimiento cita = citaService.getCita(idCita);
        if (cita == null) {
            return "redirect:/citas/listado";
        }
        model.addAttribute("cita", cita);
        return "citas/confirmacion";
    }

    @GetMapping("/cancelar/{idCita}")
    public String cancelar(@PathVariable("idCita") Long idCita, RedirectAttributes redirectAttributes) {
        citaService.cancelarCita(idCita);
        redirectAttributes.addFlashAttribute("exito", "La cita fue cancelada y el horario quedó liberado.");
        return "redirect:/citas/listado";
    }
}