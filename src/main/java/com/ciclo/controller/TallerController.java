package com.ciclo.controller;

import com.ciclo.domain.*;
import com.ciclo.service.TallerService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.ResponseEntity;

@Controller
@RequestMapping("/taller")
public class TallerController {

    private final TallerService s;

    public TallerController(TallerService s) {
        this.s = s;
    }

    // ==========================================
    // PANEL PRINCIPAL DE GESTION DE TALLER
    // ==========================================

    @GetMapping
    public String vista(Model m) {

        List<OrdenTrabajo> ordenes =
                s.lista(OrdenTrabajo.class);

        long pendientes = ordenes.stream()
                .filter(o -> "Pendiente".equals(o.getEstado()))
                .count();

        long enProceso = ordenes.stream()
                .filter(o -> "En Proceso".equals(o.getEstado()))
                .count();

        long finalizadas = ordenes.stream()
                .filter(o -> "Finalizada".equals(o.getEstado())
                        || "Completada".equals(o.getEstado()))
                .count();

        long entregadas = ordenes.stream()
                .filter(o -> "Entregada".equals(o.getEstado()))
                .count();

        long canceladas = ordenes.stream()
                .filter(o -> "Cancelada".equals(o.getEstado()))
                .count();

        long lavadosActivos = s.lista(Lavado.class)
                .stream()
                .filter(l -> "Pendiente".equals(l.estado)
                        || "En Proceso".equals(l.estado))
                .count();

        m.addAttribute("totalOrdenes", ordenes.size());
        m.addAttribute("pendientes", pendientes);
        m.addAttribute("enProceso", enProceso);
        m.addAttribute("finalizadas", finalizadas);
        m.addAttribute("entregadas", entregadas);
        m.addAttribute("canceladas", canceladas);
        m.addAttribute("lavadosActivos", lavadosActivos);

        return "taller";
    }

    // ==========================================
    // REPUESTOS Y MANO DE OBRA - HU-11
    // ==========================================

    @GetMapping("/repuestos")
    public String repuestos(Model m) {

        m.addAttribute(
                "ordenes",
                s.lista(OrdenTrabajo.class)
        );

        m.addAttribute(
                "productos",
                s.lista(ProductoAccesorio.class)
        );

        m.addAttribute(
                "repuestos",
                s.lista(RepuestoOrden.class)
        );

        m.addAttribute(
                "historial",
                s.lista(HistorialOrden.class)
        );

        m.addAttribute(
                "lavados",
                s.lista(Lavado.class)
        );

        return "repuestos";
    }

    // AGREGAR REPUESTO A UNA OT

    @PostMapping("/repuesto")
    public String repuesto(
            @RequestParam Long id,
            @RequestParam Long producto,
            @RequestParam int cantidad,
            RedirectAttributes a
    ) {

        return ejecutar(
                () -> s.repuesto(id, producto, cantidad),
                a,
                "/taller/repuestos#orden-" + id
        );
    }

    // ELIMINAR REPUESTO DE UNA OT

    @PostMapping("/repuesto/eliminar")
    public String eliminarRepuesto(
            @RequestParam Long id,
            RedirectAttributes a
    ) {

        return ejecutar(
                () -> s.eliminarRepuesto(id),
                a,
                "/taller/repuestos"
        );
    }

    // REGISTRAR MANO DE OBRA

    @PostMapping("/mano")
    public String mano(
            @RequestParam Long id,
            @RequestParam BigDecimal monto,
            RedirectAttributes a
    ) {

        return ejecutar(
                () -> s.mano(id, monto),
                a,
                "/taller/repuestos#orden-" + id
        );
    }

    // ==========================================
    // ESTADOS DE ORDENES DE TRABAJO - HU-12
    // ==========================================

    @PostMapping("/estado")
    public String estado(
            @RequestParam Long id,
            @RequestParam String estado,
            RedirectAttributes a
    ) {

        return ejecutar(
                () -> s.estado(id, estado),
                a,
                "/ordenes/listado"
        );
    }

    // CANCELAR ORDEN DE TRABAJO

    @PostMapping("/cancelar")
    public String cancelar(
            @RequestParam Long id,
            RedirectAttributes a
    ) {

        return ejecutar(
                () -> s.cancelarOrden(id),
                a,
                "/ordenes/listado"
        );
    }

    // ==========================================
    // SERVICIOS DE LAVADO - HU-13
    // ==========================================

    @GetMapping("/lavados")
    public String lavados(Model m) {

        List<OrdenTrabajo> ordenes =
                s.lista(OrdenTrabajo.class);

        List<OrdenTrabajo> ordenesDisponibles =
                ordenes.stream()
                        .filter(o ->
                                "Pendiente".equals(o.getEstado())
                                || "En Proceso".equals(o.getEstado()))
                        .filter(o -> !o.isPagado())
                        .toList();

        m.addAttribute(
                "ordenes",
                ordenesDisponibles
        );

        m.addAttribute(
                "lavados",
                s.lista(Lavado.class)
        );

        m.addAttribute(
                "clientes",
                s.lista(Cliente.class)
        );

        m.addAttribute(
                "bicis",
                s.lista(Bicicleta.class)
        );

        return "lavados";
    }

    // REGISTRAR LAVADO ASOCIADO A UNA OT

    @PostMapping("/lavado")
    public String lavado(
            @RequestParam Long orden,
            @RequestParam String tipo,
            RedirectAttributes a
    ) {

        return ejecutar(
                () -> s.lavado(orden, tipo),
                a,
                "/taller/lavados"
        );
    }

    // ACTUALIZAR ESTADO DEL LAVADO

    @PostMapping("/estadoLavado")
    public String estadoLavado(
            @RequestParam Long id,
            @RequestParam String estado,
            RedirectAttributes a
    ) {

        return ejecutar(
                () -> s.estadoLavado(id, estado),
                a,
                "/taller/lavados"
        );
    }

    // ==========================================
    // REGISTRO DE PAGOS - HU-14
    // ==========================================

    @GetMapping("/pagos")
    public String pagos(Model m) {

        List<OrdenTrabajo> ordenes =
                s.lista(OrdenTrabajo.class);

        List<OrdenTrabajo> ordenesPendientes =
                ordenes.stream()
                        .filter(o -> !o.isPagado())
                        .filter(o ->
                                !"Cancelada".equals(o.getEstado()))
                        .filter(o ->
                                o.total != null
                                && o.total.compareTo(
                                        BigDecimal.ZERO) > 0)
                        .toList();

        List<Venta> ventasPendientes =
                s.lista(Venta.class)
                        .stream()
                        .filter(v -> !v.isPagado())
                        .toList();

        m.addAttribute(
                "ordenes",
                ordenesPendientes
        );

        m.addAttribute(
                "ventas",
                ventasPendientes
        );

        m.addAttribute(
                "pagos",
                s.lista(Pago.class)
        );

        return "pagos";
    }

    // REGISTRAR PAGO

    @PostMapping("/pago")
    public String pago(
            @RequestParam String tipo,
            @RequestParam Long id,
            @RequestParam String metodo,
            @RequestParam BigDecimal monto,
            RedirectAttributes a
    ) {

        return ejecutar(
                () -> {

                    if (monto == null
                            || monto.compareTo(
                                    BigDecimal.ZERO) <= 0) {

                        throw new IllegalArgumentException(
                                "El monto debe ser mayor a cero."
                        );
                    }

                    if ("Lavado".equalsIgnoreCase(tipo)) {

                        throw new IllegalArgumentException(
                                "El lavado debe pagarse mediante "
                                + "su orden de trabajo."
                        );
                    }

                    s.pago(tipo, id, metodo, monto);

                },
                a,
                "/taller/pagos"
        );
    }

    // ==========================================
    // HISTORIAL DE PAGOS - HU-14
    // ==========================================

    @GetMapping("/pagos/historial")
    public String historialPagos(Model m) {

        List<Pago> pagos = s.lista(Pago.class);

        m.addAttribute("pagos", pagos);

        m.addAttribute(
                "totalPagos",
                pagos.size()
        );

        BigDecimal totalRecaudado = pagos.stream()
                .map(p -> p.monto == null
                        ? BigDecimal.ZERO
                        : p.monto)
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );

        m.addAttribute(
                "totalRecaudado",
                totalRecaudado
        );

        return "historial-pagos";
    }

    // ==========================================
    // REPORTES ADMINISTRATIVOS - HU-15
    // ==========================================

    @GetMapping("/reportes")
    public String reportes(
            @RequestParam(required = false)
            LocalDate desde,

            @RequestParam(required = false)
            LocalDate hasta,

            Model m
    ) {

        m.addAttribute("desde", desde);
        m.addAttribute("hasta", hasta);

        if (desde != null
                && hasta != null
                && desde.isAfter(hasta)) {

            m.addAttribute(
                    "error",
                    "La fecha inicial no puede ser "
                    + "mayor a la fecha final."
            );

            m.addAttribute(
                    "filas",
                    new ArrayList<>()
            );

            return "reportes";
        }

        m.addAttribute(
                "filas",
                filas(desde, hasta)
        );

        return "reportes";
    }

    // VALIDAR RANGO DE FECHAS

    private boolean rango(
            LocalDateTime fecha,
            LocalDate desde,
            LocalDate hasta
    ) {

        return fecha != null

                && (desde == null
                || !fecha.toLocalDate().isBefore(desde))

                && (hasta == null
                || !fecha.toLocalDate().isAfter(hasta));
    }

    // GENERAR INFORMACION DEL REPORTE

    private List<List<String>> filas(
            LocalDate desde,
            LocalDate hasta
    ) {

        List<List<String>> resultado =
                new ArrayList<>();

        BigDecimal totalVentas =
                BigDecimal.ZERO;

        BigDecimal totalServicios =
                BigDecimal.ZERO;

        int cantidadServicios = 0;

        int stock = 0;

        // ======================================
        // REPORTE DE VENTAS
        // ======================================

        for (Venta v : s.lista(Venta.class)) {

            if (rango(v.getFecha(), desde, hasta)) {

                BigDecimal total =
                        v.getTotal() == null
                        ? BigDecimal.ZERO
                        : v.getTotal();

                totalVentas =
                        totalVentas.add(total);

                resultado.add(List.of(

                        "Venta",

                        v.getId().toString(),

                        v.getFecha().toString(),

                        total.toString()
                ));
            }
        }

        // ======================================
        // REPORTE DE ORDENES DE TRABAJO
        // ======================================

        for (OrdenTrabajo o
                : s.lista(OrdenTrabajo.class)) {

            boolean estadoValido =
                    "Finalizada".equals(o.getEstado())
                    || "Completada".equals(o.getEstado())
                    || "Entregada".equals(o.getEstado());

            if (rango(
                    o.getFechaRegistro(),
                    desde,
                    hasta
            ) && estadoValido) {

                cantidadServicios++;

                BigDecimal total =
                        o.total == null
                        ? BigDecimal.ZERO
                        : o.total;

                totalServicios =
                        totalServicios.add(total);

                resultado.add(List.of(

                        "Orden de trabajo",

                        o.getNumeroOrden(),

                        o.getFechaRegistro().toString(),

                        total.toString()
                ));
            }
        }

        // ======================================
        // REPORTE DE SERVICIOS DE LAVADO
        // ======================================

        for (Lavado l : s.lista(Lavado.class)) {

            boolean finalizado =
                    "Finalizado".equals(l.estado)
                    || "Finalizada".equals(l.estado)
                    || "Entregado".equals(l.estado);

            if (rango(l.fecha, desde, hasta)
                    && finalizado) {

                BigDecimal precio =
                        l.precio == null
                        ? BigDecimal.ZERO
                        : l.precio;

                resultado.add(List.of(

                        "Lavado incluido en OT",

                        l.id.toString(),

                        l.fecha.toString(),

                        precio.toString()
                ));

                /*
                 * Los lavados asociados a una OT
                 * ya forman parte del total de la orden.
                 *
                 * No se suman nuevamente al total
                 * de servicios para evitar duplicidad.
                 */
            }
        }

        // ======================================
        // REPORTE DE INVENTARIO
        // ======================================

        for (ProductoAccesorio p
                : s.lista(ProductoAccesorio.class)) {

            int cantidad =
                    p.getCantidad() == null
                    ? 0
                    : p.getCantidad();

            stock += cantidad;

            resultado.add(List.of(

                    "Existencia actual",

                    p.getDescripcion(),

                    "Actual",

                    String.valueOf(cantidad)
            ));
        }

        // BICICLETAS DISPONIBLES

        for (Bicicleta b
                : s.lista(Bicicleta.class)) {

            if (Boolean.TRUE.equals(
                    b.getDisponible())) {

                stock++;

                resultado.add(List.of(

                        "Bicicleta disponible",

                        b.getNumeroSerie(),

                        "Actual",

                        "1"
                ));
            }
        }

        // ======================================
        // TOTALES GENERALES
        // ======================================

        resultado.add(List.of(

                "Total ventas",

                "",

                "",

                totalVentas.toString()
        ));

        resultado.add(List.of(

                "Total servicios ("
                + cantidadServicios + " OT)",

                "",

                "",

                totalServicios.toString()
        ));

        resultado.add(List.of(

                "Total ventas y servicios",

                "",

                "",

                totalVentas.add(
                        totalServicios).toString()
        ));

        resultado.add(List.of(

                "Total existencias actuales",

                "",

                "",

                String.valueOf(stock)
        ));

        return resultado;
    }

    // ==========================================
    // EXPORTAR REPORTE A CSV
    // ==========================================

    @GetMapping("/csv")
    @ResponseBody
    public ResponseEntity<String> csv(

            @RequestParam(required = false)
            LocalDate desde,

            @RequestParam(required = false)
            LocalDate hasta
    ) {

        if (desde != null
                && hasta != null
                && desde.isAfter(hasta)) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            "El rango de fechas no es válido."
                    );
        }

        StringBuilder archivo =
                new StringBuilder(
                        "\uFEFFTipo;Referencia;Fecha;Valor\n"
                );

        for (List<String> fila
                : filas(desde, hasta)) {

            archivo.append(

                    fila.stream()

                            .map(x -> "\""
                                    + x.replace(
                                            "\"", "\"\"")
                                    + "\"")

                            .collect(
                                    Collectors.joining(";")
                            )

            ).append("\n");
        }

        return ResponseEntity.ok()

                .header(
                        "Content-Disposition",
                        "attachment; filename=reportes.csv"
                )

                .header(
                        "Content-Type",
                        "text/csv; charset=UTF-8"
                )

                .body(archivo.toString());
    }

    // ==========================================
    // EJECUCION Y CONTROL DE ERRORES
    // ==========================================

    private String ejecutar(
            Runnable accion,
            RedirectAttributes a
    ) {

        return ejecutar(
                accion,
                a,
                "/taller"
        );
    }

    private String ejecutar(
            Runnable accion,
            RedirectAttributes a,
            String destino
    ) {

        try {

            accion.run();

            a.addFlashAttribute(
                    "mensaje",
                    "Registro actualizado correctamente."
            );

            a.addFlashAttribute(
                    "exito",
                    "Registro actualizado correctamente."
            );

        } catch (IllegalArgumentException
                | IllegalStateException e) {

            a.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:" + destino;
    }
}