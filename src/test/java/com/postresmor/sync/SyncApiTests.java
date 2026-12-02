package com.postresmor.sync;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class SyncApiTests {

    @Autowired
    WebApplicationContext contexto;

    MockMvc mvc;

    // Ids únicos por prueba: todas comparten la misma base en memoria.
    final String producto = UUID.randomUUID().toString();
    final String cliente = UUID.randomUUID().toString();
    final String pedido = UUID.randomUUID().toString();
    final String item1 = UUID.randomUUID().toString();
    final String item2 = UUID.randomUUID().toString();
    final String pago = UUID.randomUUID().toString();
    final String produccion = UUID.randomUUID().toString();

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    @Test
    void healthEsPublico() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ok"));
    }

    @Test
    void syncSinCredencialesDa401SinVentanaDeLogin() throws Exception {
        mvc.perform(get("/api/sync"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"));
    }

    @Test
    void permiteCorsDesdeLaAppAndroid() throws Exception {
        mvc.perform(options("/api/sync")
                        .header("Origin", "https://localhost")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://localhost"));
    }

    @Test
    void rechazaCorsDeOtroOrigen() throws Exception {
        mvc.perform(options("/api/sync")
                        .header("Origin", "https://sitio-malo.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void syncConClaveIncorrectaDa401() throws Exception {
        mvc.perform(get("/api/sync").with(httpBasic("mor", "otra")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void subeUnLoteCompletoYLoDescarga() throws Exception {
        subir(loteCompleto("2026-11-28T10:00:00Z", "Ana", item1Json() + "," + item2Json()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guardados").value(5));

        mvc.perform(get("/api/sync").with(httpBasic("mor", "clave-de-prueba")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servidorHora").exists())
                .andExpect(jsonPath("$.productos[?(@.id=='%s')].nombre".formatted(producto)).value("Boloñesa grande"))
                .andExpect(jsonPath("$.clientes[?(@.id=='%s')].nombre".formatted(cliente)).value("Ana"))
                .andExpect(jsonPath("$.pedidos[?(@.id=='%s')].items[*].cantidad".formatted(pedido), contains(2, 1)))
                .andExpect(jsonPath("$.pedidos[?(@.id=='%s')].fechaEntrega".formatted(pedido)).value("2026-11-30"))
                .andExpect(jsonPath("$.pagos[?(@.id=='%s')].metodo".formatted(pago)).value("NEQUI"))
                .andExpect(jsonPath("$.producciones[?(@.id=='%s')].cantidad".formatted(produccion)).value(6));
    }

    @Test
    void reenviarElMismoLoteNoDuplicaYQuitarUnItemLoBorra() throws Exception {
        subir(loteCompleto("2026-11-28T10:00:00Z", "Ana", item1Json() + "," + item2Json())).andExpect(status().isOk());
        subir(loteCompleto("2026-11-28T10:00:00Z", "Ana", item1Json() + "," + item2Json())).andExpect(status().isOk());
        subir(loteCompleto("2026-11-28T11:00:00Z", "Ana", item1Json())).andExpect(status().isOk());

        mvc.perform(get("/api/sync").with(httpBasic("mor", "clave-de-prueba")))
                .andExpect(jsonPath("$.clientes[?(@.id=='%s')]".formatted(cliente), hasSize(1)))
                .andExpect(jsonPath("$.pedidos[?(@.id=='%s')].items[*].id".formatted(pedido), contains(item1)));
    }

    @Test
    void ganaLaUltimaEdicion() throws Exception {
        subir(loteCompleto("2026-11-28T12:00:00Z", "Ana nueva", item1Json())).andExpect(status().isOk());
        // Llega tarde una edición más vieja (por ejemplo, desde una cola de salida atrasada).
        subir(loteCompleto("2026-11-28T09:00:00Z", "Ana vieja", item1Json()))
                .andExpect(jsonPath("$.guardados").value(0));

        mvc.perform(get("/api/sync").with(httpBasic("mor", "clave-de-prueba")))
                .andExpect(jsonPath("$.clientes[?(@.id=='%s')].nombre".formatted(cliente)).value("Ana nueva"));
    }

    @Test
    void desdeFiltraLoQueYaSeDescargo() throws Exception {
        subir(loteCompleto("2026-11-28T10:00:00Z", "Ana", item1Json())).andExpect(status().isOk());

        mvc.perform(get("/api/sync").param("desde", "2999-01-01T00:00:00Z").with(httpBasic("mor", "clave-de-prueba")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientes", empty()))
                .andExpect(jsonPath("$.pedidos", empty()));
    }

    @Test
    void unRegistroMaloNoFrenaAlRestoDelLote() throws Exception {
        String bueno = UUID.randomUUID().toString();
        String malo = UUID.randomUUID().toString();
        String lote = """
                {
                  "clientes":[
                    {"id":"%s","actualizadoEn":"2026-11-28T10:00:00Z","nombre":"Ana"},
                    {"id":"%s","actualizadoEn":"2026-11-28T10:00:00Z"}
                  ],
                  "pedidos":[{"id":"%s","actualizadoEn":"2026-11-28T10:00:00Z","fechaPedido":"2026-11-28",
                    "estado":"PENDIENTE","items":[]}]
                }
                """.formatted(bueno, malo, pedido);

        subir(lote)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guardados").value(1))
                .andExpect(jsonPath("$.rechazados", hasSize(2)))
                .andExpect(jsonPath("$.rechazados[*].id", contains(malo, pedido)));

        mvc.perform(get("/api/sync").with(httpBasic("mor", "clave-de-prueba")))
                .andExpect(jsonPath("$.clientes[?(@.id=='%s')].nombre".formatted(bueno)).value("Ana"))
                .andExpect(jsonPath("$.clientes[?(@.id=='%s')]".formatted(malo), empty()))
                .andExpect(jsonPath("$.pedidos[?(@.id=='%s')]".formatted(pedido), empty()));
    }

    @Test
    void unPagoDeUnPedidoQueNoExisteSeRechazaSinFrenarAlResto() throws Exception {
        // La base lo rechaza por llave foránea (no por validación): debe ir a "rechazados", no dar error 500.
        String pedidoInexistente = UUID.randomUUID().toString();
        String lote = """
                {
                  "clientes":[{"id":"%s","actualizadoEn":"2026-11-28T10:00:00Z","nombre":"Luis"}],
                  "pagos":[{"id":"%s","actualizadoEn":"2026-11-28T10:00:00Z","pedidoId":"%s",
                    "monto":10000,"metodo":"EFECTIVO","fecha":"2026-11-28"}]
                }
                """.formatted(cliente, pago, pedidoInexistente);

        subir(lote)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guardados").value(1))
                .andExpect(jsonPath("$.rechazados[*].id", contains(pago)))
                .andExpect(jsonPath("$.rechazados[0].coleccion").value("pagos"));

        mvc.perform(get("/api/sync").with(httpBasic("mor", "clave-de-prueba")))
                .andExpect(jsonPath("$.clientes[?(@.id=='%s')].nombre".formatted(cliente)).value("Luis"))
                .andExpect(jsonPath("$.pagos[?(@.id=='%s')]".formatted(pago), empty()));
    }

    private ResultActions subir(String json) throws Exception {
        return mvc.perform(post("/api/sync")
                .with(httpBasic("mor", "clave-de-prueba"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private String item1Json() {
        return """
                {"id":"%s","productoId":"%s","cantidad":2,"precioUnitario":45000}""".formatted(item1, producto);
    }

    private String item2Json() {
        return """
                {"id":"%s","productoId":"%s","cantidad":1,"precioUnitario":45000}""".formatted(item2, producto);
    }

    private String loteCompleto(String actualizadoEn, String nombreCliente, String items) {
        return """
                {
                  "productos":[{"id":"%1$s","actualizadoEn":"%8$s","nombre":"Boloñesa grande","precio":45000,"activo":true}],
                  "clientes":[{"id":"%2$s","actualizadoEn":"%8$s","nombre":"%9$s","telefono":"3001234567"}],
                  "pedidos":[{"id":"%3$s","actualizadoEn":"%8$s","clienteId":"%2$s","fechaPedido":"2026-11-28",
                              "fechaEntrega":"2026-11-30","estado":"PENDIENTE","items":[%10$s]}],
                  "pagos":[{"id":"%5$s","actualizadoEn":"%8$s","pedidoId":"%3$s","monto":50000,"metodo":"NEQUI","fecha":"2026-11-28"}],
                  "producciones":[{"id":"%6$s","actualizadoEn":"%8$s","productoId":"%1$s","cantidad":6,"tipo":"PRODUCCION","fecha":"2026-11-28"}]
                }
                """.formatted(producto, cliente, pedido, null, pago, produccion, null, actualizadoEn, nombreCliente, items);
    }
}
