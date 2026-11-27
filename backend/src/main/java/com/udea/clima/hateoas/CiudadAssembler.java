package com.udea.clima.hateoas;

import com.udea.clima.controller.v1.CiudadControllerV1;
import com.udea.clima.controller.v1.ClimaControllerV1;
import com.udea.clima.controller.v2.ClimaControllerV2;
import com.udea.clima.dto.CiudadDto;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class CiudadAssembler implements RepresentationModelAssembler<CiudadDto, EntityModel<CiudadDto>> {

    @Override
    @NonNull
    public EntityModel<CiudadDto> toModel(@NonNull CiudadDto c) {
        return EntityModel.of(c,
                linkTo(methodOn(CiudadControllerV1.class).obtenerPorId(c.id())).withSelfRel(),
                linkTo(methodOn(ClimaControllerV1.class).consultar(c.pais(), c.nombre(), 0, 5, null))
                        .withRel("clima-v1"),
                linkTo(methodOn(ClimaControllerV2.class).consultar(c.pais(), c.nombre(), 0, 5, null))
                        .withRel("clima-v2"),
                linkTo(methodOn(CiudadControllerV1.class).listar(null, 0, 10, null)).withRel("ciudades"));
    }
}
