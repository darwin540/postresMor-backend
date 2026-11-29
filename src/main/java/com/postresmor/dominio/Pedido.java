package com.postresmor.dominio;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Un encargo de un cliente. Sus ítems viajan dentro del pedido. */
@Entity
@Table(name = "pedido")
public class Pedido extends Sincronizable {

    public enum Estado { PENDIENTE, ENTREGADO, CANCELADO }

    @Column(name = "cliente_id", nullable = false)
    public UUID clienteId;

    @Column(name = "fecha_pedido", nullable = false)
    public LocalDate fechaPedido;

    @Column(name = "fecha_entrega")
    public LocalDate fechaEntrega;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public Estado estado = Estado.PENDIENTE;

    public String notas;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "pedido_id", nullable = false)
    public List<PedidoItem> items = new ArrayList<>();
}
