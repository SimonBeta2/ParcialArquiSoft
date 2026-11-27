package com.udea.clima.dto;

import java.time.LocalDateTime;

/**
 * Contrato común de entrada para registrar clima. Lo implementan los
 * request de la v1 y de la v2, así el servicio no depende de la versión.
 */
public interface DatosClima {
    String pais();
    String ciudad();
    String codigoPais();
    Double latitud();
    Double longitud();
    Double temperatura();
    Double sensacionTermica();
    Double temperaturaMin();
    Double temperaturaMax();
    Integer humedad();
    Double presion();
    Double velocidadViento();
    Integer direccionViento();
    Integer nubosidad();
    Double visibilidad();
    String descripcion();
    LocalDateTime fechaMedicion();

    /** Solo existe en la v2. */
    default Double indiceUv() {
        return null;
    }

    /** Solo existe en la v2. */
    default Integer probabilidadLluvia() {
        return null;
    }
}
