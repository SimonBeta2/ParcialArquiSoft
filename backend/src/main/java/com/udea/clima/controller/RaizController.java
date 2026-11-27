package com.udea.clima.controller;

import com.udea.clima.controller.v1.CiudadControllerV1;
import com.udea.clima.controller.v1.ClimaControllerV1;
import com.udea.clima.controller.v2.ClimaControllerV2;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;

/**
 * Puntos de entrada del API (HATEOAS): el cliente solo necesita conocer
 * /api/v1 o /api/v2 y desde ahí navega por los links.
 */
@RestController
@Tag(name = "Raíz", description = "Puntos de entrada navegables del API")
public class RaizController {

    @GetMapping(value = "/api/v1", produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE})
    @Operation(summary = "Entrada de la v1")
    public ResponseEntity<RepresentationModel<?>> v1() {
        var modelo = new RepresentationModel<>();
        modelo.add(linkTo(RaizController.class).slash("api").slash("v1").withSelfRel());
        modelo.add(plantilla(linkTo(ClimaControllerV1.class).toUri().toString(), "clima"));
        modelo.add(linkTo(ClimaControllerV1.class).withRel("registrar-clima"));
        modelo.add(plantilla(linkTo(CiudadControllerV1.class).toUri().toString(), "ciudades"));
        modelo.add(linkTo(RaizController.class).slash("api").slash("v2").withRel("version-v2"));
        modelo.add(linkTo(RaizController.class).slash("swagger-ui.html").withRel("documentacion"));
        return ResponseEntity.ok(modelo);
    }

    @GetMapping(value = "/api/v2", produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE})
    @Operation(summary = "Entrada de la v2")
    public ResponseEntity<RepresentationModel<?>> v2() {
        var modelo = new RepresentationModel<>();
        modelo.add(linkTo(RaizController.class).slash("api").slash("v2").withSelfRel());
        modelo.add(plantilla(linkTo(ClimaControllerV2.class).toUri().toString(), "clima"));
        modelo.add(linkTo(ClimaControllerV2.class).withRel("registrar-clima"));
        modelo.add(plantilla(linkTo(CiudadControllerV1.class).toUri().toString(), "ciudades"));
        modelo.add(linkTo(RaizController.class).slash("api").slash("v1").withRel("version-v1"));
        modelo.add(linkTo(RaizController.class).slash("swagger-ui.html").withRel("documentacion"));
        return ResponseEntity.ok(modelo);
    }

    private static Link plantilla(String base, String rel) {
        String vars = rel.equals("clima") ? "{?pais,ciudad,page,size}" : "{?pais,page,size}";
        return Link.of(base + vars, rel);
    }
}
