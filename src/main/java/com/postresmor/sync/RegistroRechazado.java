package com.postresmor.sync;

/**
 * Un registro del lote que no se pudo guardar. El celular lo saca de la cola
 * de pendientes para que no frene al resto.
 */
public record RegistroRechazado(String coleccion, String id, String motivo) {
}
