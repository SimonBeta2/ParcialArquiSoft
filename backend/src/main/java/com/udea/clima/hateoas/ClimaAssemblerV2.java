package com.udea.clima.hateoas;

import com.udea.clima.controller.v1.CiudadControllerV1;
import com.udea.clima.controller.v2.ClimaControllerV2;
import com.udea.clima.dto.ClimaDto;
import com.udea.clima.dto.ClimaV2;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class ClimaAssemblerV2 implements RepresentationModelAssembler<ClimaDto, EntityModel<ClimaV2>> {

    @Override
    @NonNull
    public EntityModel<ClimaV2> toModel(@NonNull ClimaDto d) {
        return EntityModel.of(ClimaV2.desde(d),
                linkTo(methodOn(ClimaControllerV2.class).obtenerPorId(d.id())).withSelfRel(),
                linkTo(methodOn(CiudadControllerV1.class).obtenerPorId(d.ciudadId())).withRel("ciudad"),
                linkTo(methodOn(ClimaControllerV2.class).consultar(d.pais(), d.ciudad(), 0, 5, null))
                        .withRel("historial-ciudad"),
                linkTo(methodOn(ClimaControllerV2.class).crear(null)).withRel("registrar-clima"));
    }
}
