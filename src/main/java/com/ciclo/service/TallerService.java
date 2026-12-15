package com.ciclo.service;

import com.ciclo.domain.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TallerService {

    @PersistenceContext
    private EntityManager em;

    public <T> T lock(Class<T> clase, Long id) {

        T registro = em.find(
                clase,
                id,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (registro == null) {
            throw new IllegalArgumentException(
                    "Registro inexistente"
            );
        }

        return registro;
    }

    public <T> List<T> lista(Class<T> clase) {

        return em.createQuery(
                "select x from " + clase.getSimpleName() + " x",
                clase
        ).getResultList();
    }

    private BigDecimal dinero(BigDecimal monto) {

        if (monto == null
                || monto.signum() < 0
                || monto.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException("Monto inválido");
        }

        return monto;
    }

    private boolean cerrada(OrdenTrabajo orden) {

        return List.of("Entregada", "Cancelada")
                .contains(orden.getEstado());
    }

    private BigDecimal pagosOrden(OrdenTrabajo orden) {

        BigDecimal total = em.createQuery(
                "select sum(p.monto) from Pago p where p.orden = :o",
                BigDecimal.class
        ).setParameter("o", orden)
                .getSingleResult();

        return total == null ? BigDecimal.ZERO : total;
    }

    private void editable(OrdenTrabajo orden) {

        if (cerrada(orden)
                || orden.pagado
                || pagosOrden(orden).signum() > 0) {

            throw new IllegalArgumentException(
                    "La orden está cerrada o tiene pagos registrados"
            );
        }
    }

    private List<RepuestoOrden> repuestosOrden(
            OrdenTrabajo orden
    ) {

        return em.createQuery(
                "select r from RepuestoOrden r where r.orden = :o",
                RepuestoOrden.class
        ).setParameter("o", orden)
                .getResultList();
    }

    private List<Lavado> lavadosOrden(OrdenTrabajo orden) {

        return em.createQuery(
                "select l from Lavado l where l.orden = :o",
                Lavado.class
        ).setParameter("o", orden)
                .getResultList();
    }

    // HU-11: AGREGAR REPUESTOS

    public void repuesto(Long id, Long producto, int cantidad) {

        OrdenTrabajo orden = lock(OrdenTrabajo.class, id);

        editable(orden);

        ProductoAccesorio repuesto = lock(
                ProductoAccesorio.class,
                producto
        );

        if (cantidad <= 0
                || repuesto.getCantidad() < cantidad) {

            throw new IllegalArgumentException(
                    "Existencias insuficientes o cantidad inválida"
            );
        }

        RepuestoOrden detalle = new RepuestoOrden();

        detalle.orden = orden;
        detalle.repuesto = repuesto;
        detalle.cantidad = cantidad;
        detalle.precio = repuesto.getPrecio();

        em.persist(detalle);

        repuesto.setCantidad(
                repuesto.getCantidad() - cantidad
        );

        calcular(orden);
    }

    // ELIMINAR REPUESTO Y DEVOLVER INVENTARIO

    public void eliminarRepuesto(Long id) {

        RepuestoOrden encontrado = em.find(
                RepuestoOrden.class,
                id
        );

        if (encontrado == null) {
            throw new IllegalArgumentException(
                    "El repuesto no existe"
            );
        }

        OrdenTrabajo orden = lock(
                OrdenTrabajo.class,
                encontrado.orden.getIdOrden()
        );

        editable(orden);

        RepuestoOrden detalle = lock(
                RepuestoOrden.class,
                id
        );

        ProductoAccesorio producto = lock(
                ProductoAccesorio.class,
                detalle.repuesto.getIdAccesorio()
        );

        producto.setCantidad(
                producto.getCantidad() + detalle.cantidad
        );

        em.remove(detalle);
        em.flush();

        calcular(orden);
    }

    // CALCULAR TOTAL DE LA OT

    private void calcular(OrdenTrabajo orden) {

        if ("Cancelada".equals(orden.getEstado())) {
            orden.total = BigDecimal.ZERO;
            return;
        }

        BigDecimal total = orden.manoObra == null
                ? BigDecimal.ZERO
                : orden.manoObra;

        for (RepuestoOrden r : repuestosOrden(orden)) {

            total = total.add(
                    r.precio.multiply(
                            BigDecimal.valueOf(r.cantidad)
                    )
            );
        }

        for (Lavado l : lavadosOrden(orden)) {

            if (!"Cancelado".equals(l.estado)) {
                total = total.add(l.precio);
            }
        }

        orden.total = total;
    }

    // REGISTRAR MANO DE OBRA

    public void mano(Long id, BigDecimal monto) {

        OrdenTrabajo orden = lock(
                OrdenTrabajo.class,
                id
        );

        editable(orden);

        orden.manoObra = dinero(monto);

        calcular(orden);
    }

    // HISTORIAL DE ESTADOS

    private void registrarEstado(
            OrdenTrabajo orden,
            String estado
    ) {

        HistorialOrden historial = new HistorialOrden();

        historial.orden = orden;
        historial.anterior = orden.getEstado();
        historial.nuevo = estado;

        em.persist(historial);

        orden.setEstado(estado);
    }

    // HU-12: ACTUALIZAR ESTADOS

    public void estado(Long id, String estado) {

        OrdenTrabajo orden = lock(
                OrdenTrabajo.class,
                id
        );

        if (!List.of(
                "Pendiente",
                "En Proceso",
                "Finalizada",
                "Entregada",
                "Cancelada"
        ).contains(estado)) {

            throw new IllegalArgumentException(
                    "Estado inválido"
            );
        }

        if (estado.equals(orden.getEstado())) {
            return;
        }

        if (cerrada(orden)) {

            throw new IllegalArgumentException(
                    "Una orden cerrada no puede modificarse"
            );
        }

        if ("Cancelada".equals(estado)) {

            cancelarOrden(id);
            return;
        }

        if (List.of("Finalizada", "Entregada")
                .contains(estado)) {

            for (Lavado l : lavadosOrden(orden)) {

                if (List.of("Pendiente", "En Proceso")
                        .contains(l.estado)) {

                    throw new IllegalArgumentException(
                            "La orden tiene lavados pendientes"
                    );
                }
            }
        }

        registrarEstado(orden, estado);
    }

    // CANCELAR ORDEN DE TRABAJO

    public void cancelarOrden(Long id) {

        OrdenTrabajo orden = lock(
                OrdenTrabajo.class,
                id
        );

        editable(orden);

        if (List.of("Finalizada", "Completada")
                .contains(orden.getEstado())) {

            throw new IllegalArgumentException(
                    "No se puede cancelar una orden finalizada"
            );
        }

        for (Lavado l : lavadosOrden(orden)) {

            if ("Finalizado".equals(l.estado)) {

                throw new IllegalArgumentException(
                        "La orden tiene servicios ya realizados"
                );
            }
        }

        for (RepuestoOrden r : repuestosOrden(orden)) {

            ProductoAccesorio producto = lock(
                    ProductoAccesorio.class,
                    r.repuesto.getIdAccesorio()
            );

            producto.setCantidad(
                    producto.getCantidad() + r.cantidad
            );
        }

        for (Lavado l : lavadosOrden(orden)) {
            l.estado = "Cancelado";
        }

        registrarEstado(orden, "Cancelada");

        orden.total = BigDecimal.ZERO;
        orden.pagado = false;
    }

    // HU-13: REGISTRAR LAVADO ASOCIADO A OT

    public void lavado(Long idOrden, String tipo) {

        OrdenTrabajo orden = lock(
                OrdenTrabajo.class,
                idOrden
        );

        editable(orden);

        if (List.of("Finalizada", "Completada")
                .contains(orden.getEstado())) {

            throw new IllegalArgumentException(
                    "La orden ya está finalizada"
            );
        }

        Lavado lavado = new Lavado();

        lavado.orden = orden;
        lavado.cliente = orden.getCliente();
        lavado.bicicleta = orden.getBicicleta();
        lavado.tipo = tipo;

        lavado.precio = switch (tipo) {

            case "Básico" ->
                new BigDecimal("3000");

            case "Completo" ->
                new BigDecimal("6000");

            default ->
                throw new IllegalArgumentException(
                        "Tipo de lavado inválido"
                );
        };

        lavado.estado = "Pendiente";

        em.persist(lavado);

        calcular(orden);
    }

    // ACTUALIZAR ESTADO DEL LAVADO

    public void estadoLavado(Long id, String estado) {

        if (!List.of(
                "Pendiente",
                "En Proceso",
                "Finalizado",
                "Cancelado"
        ).contains(estado)) {

            throw new IllegalArgumentException(
                    "Estado inválido"
            );
        }

        Lavado encontrado = em.find(Lavado.class, id);

        if (encontrado == null || encontrado.orden == null) {

            throw new IllegalArgumentException(
                    "El lavado no tiene una OT asociada"
            );
        }

        OrdenTrabajo orden = lock(
                OrdenTrabajo.class,
                encontrado.orden.getIdOrden()
        );

        if (cerrada(orden)) {

            throw new IllegalArgumentException(
                    "La orden está cerrada"
            );
        }

        Lavado lavado = lock(Lavado.class, id);

        if (List.of("Cancelado", "Finalizado")
                .contains(lavado.estado)) {

            throw new IllegalArgumentException(
                    "El lavado ya está cerrado"
            );
        }

        if ("Cancelado".equals(estado)) {
            editable(orden);
        }

        lavado.estado = estado;

        calcular(orden);
    }

    // HU-14: REGISTRO DE PAGOS

    public void pago(
            String tipo,
            Long id,
            String metodo,
            BigDecimal monto
    ) {

        dinero(monto);

        if (monto.signum() <= 0
                || !List.of(
                        "Efectivo",
                        "Tarjeta",
                        "Transferencia",
                        "SINPE"
                ).contains(metodo)) {

            throw new IllegalArgumentException(
                    "Pago inválido"
            );
        }

        Pago pago = new Pago();

        pago.metodo = metodo;
        pago.monto = monto;

        BigDecimal total;
        BigDecimal previo;
        boolean pagado;

        switch (tipo) {

            case "Venta":

                pago.venta = lock(Venta.class, id);

                total = pago.venta.getTotal();
                pagado = pago.venta.pagado;

                previo = em.createQuery(
                        "select sum(p.monto) from Pago p "
                        + "where p.venta = :v",
                        BigDecimal.class
                ).setParameter("v", pago.venta)
                        .getSingleResult();

                break;

            case "Orden":

                pago.orden = lock(
                        OrdenTrabajo.class,
                        id
                );

                if ("Cancelada".equals(
                        pago.orden.getEstado())) {

                    throw new IllegalArgumentException(
                            "No se puede pagar una orden cancelada"
                    );
                }

                total = pago.orden.total;
                pagado = pago.orden.pagado;
                previo = pagosOrden(pago.orden);

                break;

            default:

                throw new IllegalArgumentException(
                        "Seleccione una venta o una OT"
                );
        }

        if (previo == null) {
            previo = BigDecimal.ZERO;
        }

        BigDecimal acumulado = previo.add(monto);

        if (pagado
                || total == null
                || acumulado.compareTo(total) > 0) {

            throw new IllegalArgumentException(
                    "El pago excede el saldo pendiente "
                    + "o ya está pagado"
            );
        }

        em.persist(pago);

        boolean completo =
                acumulado.compareTo(total) == 0;

        if (pago.venta != null) {
            pago.venta.pagado = completo;
        }

        if (pago.orden != null) {

            pago.orden.pagado = completo;

            for (Lavado l : lavadosOrden(pago.orden)) {

                if (!"Cancelado".equals(l.estado)) {
                    l.pagado = completo;
                }
            }
        }
    }

    // CONSULTAR SALDO PENDIENTE

    public BigDecimal saldoOrden(Long id) {

        OrdenTrabajo orden = em.find(
                OrdenTrabajo.class,
                id
        );

        if (orden == null || orden.total == null) {
            return BigDecimal.ZERO;
        }

        return orden.total
                .subtract(pagosOrden(orden))
                .max(BigDecimal.ZERO);
    }

    public BigDecimal saldoVenta(Long id) {

        Venta venta = em.find(Venta.class, id);

        if (venta == null || venta.getTotal() == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal previo = em.createQuery(
                "select sum(p.monto) from Pago p "
                + "where p.venta = :v",
                BigDecimal.class
        ).setParameter("v", venta)
                .getSingleResult();

        return venta.getTotal()
                .subtract(previo == null
                        ? BigDecimal.ZERO : previo)
                .max(BigDecimal.ZERO);
    }
}