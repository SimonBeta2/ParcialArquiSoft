package com.udea.clima.dto;

import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

/**
 * Vista estructurada del clima expuesta por la v2 del API.
 * Cambios frente a v1: ciudad anidada con coordenadas, temperatura en °C y °F,
 * viento con dirección cardinal, índice UV con nivel y probabilidad de lluvia.
 */
@Relation(collectionRelation = "climas", itemRelation = "clima")
public record ClimaV2(
        Long id,
        CiudadResumen ciudad,
        Temperatura temperatura,
        Viento viento,
        Integer humedad,
        Double presion,
        Integer nubosidad,
        Double visibilidad,
        IndiceUv indiceUv,
        Integer probabilidadLluvia,
        String descripcion,
        LocalDateTime fechaMedicion,
        LocalDateTime fechaRegistro
) {

    public record CiudadResumen(Long id, String nombre, String pais, String codigoPais,
                                Double latitud, Double longitud) {
    }

    public record Temperatura(Double celsius, Double fahrenheit, Double sensacionTermica,
                              Double minima, Double maxima) {
    }

    public record Viento(Double velocidadKmh, Integer direccionGrados, String direccionCardinal) {
    }

    public record IndiceUv(Double valor, String nivel) {
    }

    public static ClimaV2 desde(ClimaDto d) {
        return new ClimaV2(
                d.id(),
                new CiudadResumen(d.ciudadId(), d.ciudad(), d.pais(), d.codigoPais(), d.latitud(), d.longitud()),
                new Temperatura(d.temperatura(), aFahrenheit(d.temperatura()), d.sensacionTermica(),
                        d.temperaturaMin(), d.temperaturaMax()),
                new Viento(d.velocidadViento(), d.direccionViento(), cardinal(d.direccionViento())),
                d.humedad(), d.presion(), d.nubosidad(), d.visibilidad(),
                d.indiceUv() == null ? null : new IndiceUv(d.indiceUv(), nivelUv(d.indiceUv())),
                d.probabilidadLluvia(), d.descripcion(), d.fechaMedicion(), d.fechaRegistro());
    }

    static Double aFahrenheit(Double c) {
        return c == null ? null : Math.round((c * 9 / 5 + 32) * 10) / 10.0;
    }

    static String cardinal(Integer grados) {
        if (grados == null) {
            return null;
        }
        String[] puntos = {"N", "NE", "E", "SE", "S", "SO", "O", "NO"};
        return puntos[(int) Math.round((grados % 360) / 45.0) % 8];
    }

    static String nivelUv(double uv) {
        if (uv < 3) return "Bajo";
        if (uv < 6) return "Moderado";
        if (uv < 8) return "Alto";
        if (uv < 11) return "Muy alto";
        return "Extremo";
    }
}
