package com.postresmor.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "pedido_item")
public class PedidoItem {

    @Id
    public UUID id;

    @Column(name = "producto_id", nullable = false)
    public UUID productoId;

    @Column(nullable = false)
    public int cantidad;

    /** Precio al momento del encargo; no cambia si luego sube el precio del producto. */
    @Column(name = "precio_unitario", nullable = false)
    public BigDecimal precioUnitario;
}
