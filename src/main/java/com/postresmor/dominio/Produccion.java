package com.postresmor.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Movimiento de inventario: lasañas hechas (cantidad positiva) o un ajuste
 * como merma (normalmente negativo). El stock se calcula sumando estos movimientos
 * y restando lo entregado.
 */
@Entity
@Table(name = "produccion")
public class Produccion extends Sincronizable {

    public enum Tipo { PRODUCCION, AJUSTE }

    @Column(name = "producto_id", nullable = false)
    public UUID productoId;

    @Column(nullable = false)
    public int cantidad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public Tipo tipo = Tipo.PRODUCCION;

    @Column(nullable = false)
    public LocalDate fecha;

    public String notas;
}
