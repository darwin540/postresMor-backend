package com.postresmor.sync;

import java.util.List;

/** Respuesta de la subida: cuántos se guardaron y cuáles se rechazaron. */
public record ResultadoSync(int guardados, List<RegistroRechazado> rechazados) {
}
