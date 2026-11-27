package com.udea.clima.controller.v1;

import com.udea.clima.dto.CiudadDto;
import com.udea.clima.hateoas.CiudadAssembler;
import com.udea.clima.service.ClimaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping(value = "/api/v1/ciudades", produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE})
@Tag(name = "Ciudades v1", description = "Catálogo de ciudades registradas")
public class CiudadControllerV1 {

    private final ClimaService service;
    private final CiudadAssembler assembler;

    public CiudadControllerV1(ClimaService service, CiudadAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @GetMapping
    @Operation(summary = "Listar ciudades (paginado, filtro opcional por país)")
    public ResponseEntity<PagedModel<EntityModel<CiudadDto>>> listar(
            @Parameter(description = "Filtrar por país", example = "Colombia") @RequestParam(required = false) String pais,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size,
            @Parameter(hidden = true) PagedResourcesAssembler<CiudadDto> pagedAssembler) {

        var pagina = service.listarCiudades(pais, PageRequest.of(page, size, Sort.by("pais", "nombre")));
        PagedModel<EntityModel<CiudadDto>> modelo = pagedAssembler.toModel(pagina, assembler);
        modelo.add(linkTo(methodOn(ClimaControllerV1.class).crear(null)).withRel("registrar-clima"));
        return ResponseEntity.ok(modelo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una ciudad por id")
    public ResponseEntity<EntityModel<CiudadDto>> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(service.obtenerCiudad(id)));
    }
}
