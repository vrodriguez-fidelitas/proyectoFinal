package com.ciclo.controller;

import com.ciclo.domain.OrdenTrabajo;
import com.ciclo.service.BicicletaService;
import com.ciclo.service.ClienteService;
import com.ciclo.service.OrdenTrabajoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/ordenes")
public class OrdenTrabajoController {

    @Autowired
    private OrdenTrabajoService ordenService;

    @Autowired
    private ClienteService clienteService;

    @Autowired
    private BicicletaService bicicletaService;

    @GetMapping("/listado")
    public String listado(Model model) {
        if (!model.containsAttribute("orden")) {
            model.addAttribute("orden", new OrdenTrabajo());
        }
        model.addAttribute("ordenes", ordenService.getOrdenes());
        model.addAttribute("clientes", clienteService.getClientes());
        model.addAttribute("bicicletas", bicicletaService.getBicicletas());
        return "ordenes/listado";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("orden") OrdenTrabajo orden,
                          BindingResult result,
                          RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.orden", result);
            redirectAttributes.addFlashAttribute("orden", orden);
            redirectAttributes.addFlashAttribute("error", "Verifique los datos obligatorios de la orden de trabajo.");
            return "redirect:/ordenes/listado";
        }

        OrdenTrabajo creada = ordenService.crearOrden(orden);
        redirectAttributes.addFlashAttribute("exito",
                "Orden de trabajo " + creada.getNumeroOrden() + " registrada correctamente con estado Pendiente.");
        return "redirect:/ordenes/listado";
    }

    @PostMapping("/estado/{idOrden}")
    public String actualizarEstado(@PathVariable("idOrden") Long idOrden,
                                   @RequestParam("estado") String estado,
                                   RedirectAttributes redirectAttributes) {
        ordenService.cambiarEstado(idOrden, estado);
        redirectAttributes.addFlashAttribute("exito", "Estado de la orden actualizado a " + estado + ".");
        return "redirect:/ordenes/listado";
    }
}