package com.postresmor.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** Una variedad de lasaña que se vende, por ejemplo "Boloñesa grande". */
@Entity
@Table(name = "producto")
public class Producto extends Sincronizable {

    @Column(nullable = false)
    public String nombre;

    @Column(nullable = false)
    public BigDecimal precio;

    @Column(nullable = false)
    public boolean activo = true;
}
