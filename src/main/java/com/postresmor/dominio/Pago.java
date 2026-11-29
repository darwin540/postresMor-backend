package com.postresmor.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Un pago o abono a un pedido. Un pedido puede tener varios. */
@Entity
@Table(name = "pago")
public class Pago extends Sincronizable {

    public enum Metodo { EFECTIVO, TRANSFERENCIA, NEQUI, DAVIPLATA, TARJETA, OTRO }

    @Column(name = "pedido_id", nullable = false)
    public UUID pedidoId;

    @Column(nullable = false)
    public BigDecimal monto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public Metodo metodo;

    @Column(nullable = false)
    public LocalDate fecha;

    public String notas;
}
