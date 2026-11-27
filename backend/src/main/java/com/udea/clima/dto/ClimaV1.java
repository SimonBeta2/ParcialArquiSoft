package com.udea.clima.dto;

import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

/** Vista plana del clima expuesta por la v1 del API. */
@Relation(collectionRelation = "climas", itemRelation = "clima")
public record ClimaV1(
        Long id,
        String ciudad,
        String pais,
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
        String descripcion,
        LocalDateTime fechaMedicion,
        LocalDateTime fechaRegistro
) {
    public static ClimaV1 desde(ClimaDto d) {
        return new ClimaV1(d.id(), d.ciudad(), d.pais(), d.temperatura(), d.sensacionTermica(),
                d.temperaturaMin(), d.temperaturaMax(), d.humedad(), d.presion(), d.velocidadViento(),
                d.direccionViento(), d.nubosidad(), d.visibilidad(), d.descripcion(),
                d.fechaMedicion(), d.fechaRegistro());
    }
}
