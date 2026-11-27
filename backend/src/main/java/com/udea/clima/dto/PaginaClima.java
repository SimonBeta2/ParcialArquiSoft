package com.udea.clima.dto;

import java.io.Serializable;
import java.util.List;

/**
 * Página de resultados serializable para guardar en Redis
 * (PageImpl de Spring Data no es apta para cache).
 */
public record PaginaClima(
        List<ClimaDto> contenido,
        int pagina,
        int tamano,
        long totalElementos
) implements Serializable {
}
