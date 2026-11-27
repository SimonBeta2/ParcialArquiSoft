package com.udea.clima.dto;

import com.udea.clima.model.Ciudad;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

@Relation(collectionRelation = "ciudades", itemRelation = "ciudad")
public record CiudadDto(
        Long id,
        String nombre,
        String pais,
        String codigoPais,
        Double latitud,
        Double longitud,
        LocalDateTime fechaCreacion
) {
    public static CiudadDto desde(Ciudad c) {
        return new CiudadDto(c.getId(), c.getNombre(), c.getPais(), c.getCodigoPais(),
                c.getLatitud(), c.getLongitud(), c.getFechaCreacion());
    }
}
