package com.postresmor.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

import java.time.Instant;
import java.util.UUID;

/**
 * Campos comunes de todo registro que se sincroniza con el celular.
 * Las entidades usan campos públicos: son simples contenedores de datos que viajan tal cual en el JSON.
 */
@MappedSuperclass
public abstract class Sincronizable {

    /** Generado en el celular para poder crear registros sin conexión. */
    @Id
    public UUID id;

    /** Hora de la última edición en el celular. En conflictos gana la más reciente. */
    @Column(name = "actualizado_en", nullable = false)
    public Instant actualizadoEn;

    /** Hora en que el servidor guardó el registro. La pone siempre el servidor. */
    @Column(name = "servidor_en", nullable = false)
    public Instant servidorEn;

    @Column(nullable = false)
    public boolean eliminado;
}
