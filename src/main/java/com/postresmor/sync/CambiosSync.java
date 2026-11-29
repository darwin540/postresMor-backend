package com.postresmor.sync;

import com.postresmor.dominio.Cliente;
import com.postresmor.dominio.Pago;
import com.postresmor.dominio.Pedido;
import com.postresmor.dominio.Produccion;
import com.postresmor.dominio.Producto;

import java.time.Instant;
import java.util.List;

/**
 * Lote de cambios que viaja entre el celular y el servidor, en ambas direcciones.
 *
 * @param servidorHora solo en la respuesta de descarga: el valor que el celular debe enviar
 *                     como {@code desde} en la próxima descarga.
 */
public record CambiosSync(
        Instant servidorHora,
        List<Producto> productos,
        List<Cliente> clientes,
        List<Pedido> pedidos,
        List<Pago> pagos,
        List<Produccion> producciones) {
}
