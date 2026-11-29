package com.postresmor.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "cliente")
public class Cliente extends Sincronizable {

    @Column(nullable = false)
    public String nombre;

    public String telefono;

    public String notas;
}
