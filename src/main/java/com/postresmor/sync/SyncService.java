package com.postresmor.sync;

import com.postresmor.dominio.Clientes;
import com.postresmor.dominio.Pagos;
import com.postresmor.dominio.Pedido;
import com.postresmor.dominio.PedidoItem;
import com.postresmor.dominio.Pedidos;
import com.postresmor.dominio.Producciones;
import com.postresmor.dominio.Productos;
import com.postresmor.dominio.RepositorioSincronizable;
import com.postresmor.dominio.Sincronizable;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Recibe y entrega cambios del celular.
 *
 * <p>Subida: cada registro se valida y guarda por su cuenta. Si uno falla, va a
 * {@code rechazados} y el resto del lote sigue. Reenviar el mismo lote no cambia
 * nada (idempotente).
 *
 * <p>Descarga: devuelve lo que el servidor guardó después de {@code desde}. El cursor
 * que se devuelve va unos segundos atrás para no perder registros guardados al mismo
 * tiempo; los repetidos no hacen daño porque el celular también aplica "gana la última edición".
 */
@Service
public class SyncService {

    static final Duration MARGEN_CURSOR = Duration.ofSeconds(5);

    private final Productos productos;
    private final Clientes clientes;
    private final Pedidos pedidos;
    private final Pagos pagos;
    private final Producciones producciones;
    private final Clock reloj;

    public SyncService(Productos productos, Clientes clientes, Pedidos pedidos, Pagos pagos,
                       Producciones producciones, Clock reloj) {
        this.productos = productos;
        this.clientes = clientes;
        this.pedidos = pedidos;
        this.pagos = pagos;
        this.producciones = producciones;
        this.reloj = reloj;
    }

    /**
     * Sin transacción envolvente: cada {@code repo.save} es su propia transacción corta,
     * así un registro malo no revierte a los que ya se guardaron.
     */
    public ResultadoSync recibir(CambiosSync cambios) {
        Instant ahora = ahora();
        List<RegistroRechazado> rechazados = new ArrayList<>();
        // El orden importa: los pedidos referencian clientes y productos; los pagos, pedidos.
        int guardados = guardar("productos", cambios.productos(), productos, ahora, rechazados,
                e -> requerido(e.nombre, "nombre", "producto"))
                + guardar("clientes", cambios.clientes(), clientes, ahora, rechazados,
                e -> requerido(e.nombre, "nombre", "cliente"))
                + guardar("pedidos", cambios.pedidos(), pedidos, ahora, rechazados, this::validarPedido)
                + guardar("pagos", cambios.pagos(), pagos, ahora, rechazados, e -> {
                    requerido(e.pedidoId, "pedidoId", "pago");
                    requerido(e.monto, "monto", "pago");
                    requerido(e.metodo, "metodo", "pago");
                    requerido(e.fecha, "fecha", "pago");
                })
                + guardar("producciones", cambios.producciones(), producciones, ahora, rechazados, e -> {
                    requerido(e.productoId, "productoId", "producción");
                    requerido(e.fecha, "fecha", "producción");
                });
        return new ResultadoSync(guardados, List.copyOf(rechazados));
    }

    @Transactional(readOnly = true)
    public CambiosSync entregar(Instant desde) {
        Instant inicio = ahora();
        Instant d = desde == null ? Instant.EPOCH : desde;
        return new CambiosSync(
                inicio.minus(MARGEN_CURSOR),
                productos.findByServidorEnAfter(d),
                clientes.findByServidorEnAfter(d),
                pedidos.findByServidorEnAfter(d),
                pagos.findByServidorEnAfter(d),
                producciones.findByServidorEnAfter(d));
    }

    private <T extends Sincronizable> int guardar(String coleccion, List<T> lista,
                                                  RepositorioSincronizable<T> repo, Instant ahora,
                                                  List<RegistroRechazado> rechazados, Consumer<T> validar) {
        if (lista == null) {
            return 0;
        }
        int guardados = 0;
        for (T entrante : lista) {
            String id = entrante.id == null ? "?" : entrante.id.toString();
            try {
                if (entrante.id == null) {
                    throw new DatoInvalidoException("Falta el id de un registro");
                }
                requerido(entrante.actualizadoEn, "actualizadoEn", id);
                validar.accept(entrante);
                entrante.actualizadoEn = entrante.actualizadoEn.truncatedTo(ChronoUnit.MICROS);

                boolean masViejo = repo.findById(entrante.id)
                        .map(actual -> actual.actualizadoEn.isAfter(entrante.actualizadoEn))
                        .orElse(false);
                if (masViejo) {
                    continue;
                }
                entrante.servidorEn = ahora;
                repo.save(entrante);
                guardados++;
            } catch (DatoInvalidoException | DataAccessException ex) {
                rechazados.add(new RegistroRechazado(coleccion, id, ex.getMessage()));
            }
        }
        return guardados;
    }

    private void validarPedido(Pedido p) {
        requerido(p.clienteId, "clienteId", "pedido");
        requerido(p.fechaPedido, "fechaPedido", "pedido");
        requerido(p.estado, "estado", "pedido");
        if (p.items == null) {
            throw new DatoInvalidoException("El pedido " + p.id + " no trae ítems");
        }
        for (PedidoItem item : p.items) {
            requerido(item.id, "id", "ítem de pedido");
            requerido(item.productoId, "productoId", "ítem de pedido");
            requerido(item.precioUnitario, "precioUnitario", "ítem de pedido");
            if (item.cantidad <= 0) {
                throw new DatoInvalidoException("La cantidad de un ítem debe ser mayor que cero");
            }
        }
    }

    private static void requerido(Object valor, String campo, String donde) {
        if (valor == null || (valor instanceof String s && s.isBlank())) {
            throw new DatoInvalidoException("Falta '" + campo + "' en " + donde);
        }
    }

    private Instant ahora() {
        return reloj.instant().truncatedTo(ChronoUnit.MICROS);
    }
}
