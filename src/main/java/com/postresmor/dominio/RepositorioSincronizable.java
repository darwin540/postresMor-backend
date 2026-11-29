package com.postresmor.dominio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@NoRepositoryBean
public interface RepositorioSincronizable<T extends Sincronizable> extends JpaRepository<T, UUID> {

    /** Registros que el servidor guardó después de {@code desde} (para que el celular los descargue). */
    List<T> findByServidorEnAfter(Instant desde);
}
