package com.udea.clima.dto;

import com.udea.clima.model.Clima;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Representación interna (independiente de la versión del API) que se
 * guarda en Redis. Las vistas v1 y v2 se construyen a partir de ella.
 */
public record ClimaDto(
        Long id,
        Long ciudadId,
        String ciudad,
        String pais,
        String codigoPais,
        Double latitud,
        Double longitud,
        Double temperatura,
        Double sensacionTermica,
        Double temperaturaMin,
        Double temperaturaMax,
        Integer humedad,
        Double presion,
        Double velocidadViento,
        Integer direccionViento,
        Integer nubosidad,
        Double visibilidad,
        Double indiceUv,
        Integer probabilidadLluvia,
        String descripcion,
        LocalDateTime fechaMedicion,
        LocalDateTime fechaRegistro
) implements Serializable {

    public static ClimaDto desde(Clima c) {
        var ciudad = c.getCiudad();
        return new ClimaDto(
                c.getId(), ciudad.getId(), ciudad.getNombre(), ciudad.getPais(), ciudad.getCodigoPais(),
                ciudad.getLatitud(), ciudad.getLongitud(),
                c.getTemperatura(), c.getSensacionTermica(), c.getTemperaturaMin(), c.getTemperaturaMax(),
                c.getHumedad(), c.getPresion(), c.getVelocidadViento(), c.getDireccionViento(),
                c.getNubosidad(), c.getVisibilidad(), c.getIndiceUv(), c.getProbabilidadLluvia(),
                c.getDescripcion(), c.getFechaMedicion(), c.getFechaRegistro());
    }
}
