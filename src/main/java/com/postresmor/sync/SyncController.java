package com.postresmor.sync;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SyncController {

    private final SyncService sync;

    public SyncController(SyncService sync) {
        this.sync = sync;
    }

    /** Público. El celular lo llama para despertar el servidor en Render. */
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("estado", "ok");
    }

    @GetMapping("/sync")
    public CambiosSync bajar(@RequestParam(required = false)
                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant desde) {
        return sync.entregar(desde);
    }

    @PostMapping("/sync")
    public Map<String, Integer> subir(@RequestBody CambiosSync cambios) {
        return Map.of("guardados", sync.recibir(cambios));
    }
}
