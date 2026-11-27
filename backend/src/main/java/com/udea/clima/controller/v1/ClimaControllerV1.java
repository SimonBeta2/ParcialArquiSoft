package com.udea.clima.controller.v1;

import com.udea.clima.dto.ClimaDto;
import com.udea.clima.dto.ClimaRequestV1;
import com.udea.clima.dto.ClimaV1;
import com.udea.clima.dto.PaginaClima;
import com.udea.clima.hateoas.ClimaAssemblerV1;
import com.udea.clima.service.ClimaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping(value = "/api/v1/clima", produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE})
@Tag(name = "Clima v1", description = "Consulta y registro del clima de una ciudad (versión 1)")
public class ClimaControllerV1 {

    private final ClimaService service;
    private final ClimaAssemblerV1 assembler;

    public ClimaControllerV1(ClimaService service, ClimaAssemblerV1 assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @GetMapping
    @Operation(summary = "Consultar el clima de una ciudad",
            description = "Devuelve el historial paginado de mediciones (más reciente primero) de la ciudad indicada.")
    @ApiResponse(responseCode = "200", description = "Clima encontrado")
    @ApiResponse(responseCode = "400", description = "Parámetros faltantes o inválidos")
    @ApiResponse(responseCode = "404", description = "La ciudad no existe en ese país")
    public ResponseEntity<PagedModel<EntityModel<ClimaV1>>> consultar(
            @Parameter(description = "Nombre del país", example = "Colombia") @RequestParam String pais,
            @Parameter(description = "Nombre de la ciudad", example = "Medellín") @RequestParam String ciudad,
            @Parameter(description = "Número de página (desde 0)") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Tamaño de página (1-50)") @RequestParam(defaultValue = "5") @Min(1) @Max(50) int size,
            @Parameter(hidden = true) PagedResourcesAssembler<ClimaDto> pagedAssembler) {

        PaginaClima r = service.buscarPorCiudad(pais, ciudad, page, size);
        var pagina = new PageImpl<>(r.contenido(), PageRequest.of(page, size), r.totalElementos());

        PagedModel<EntityModel<ClimaV1>> modelo = pagedAssembler.toModel(pagina, assembler);
        modelo.add(linkTo(methodOn(ClimaControllerV1.class).crear(null)).withRel("registrar-clima"));
        modelo.add(linkTo(methodOn(CiudadControllerV1.class).listar(null, 0, 10, null)).withRel("ciudades"));
        modelo.add(linkTo(methodOn(com.udea.clima.controller.v2.ClimaControllerV2.class)
                .consultar(pais, ciudad, page, size, null)).withRel("version-v2"));
        return ResponseEntity.ok(modelo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un registro de clima por id")
    @ApiResponse(responseCode = "200", description = "Registro encontrado")
    @ApiResponse(responseCode = "404", description = "No existe el registro")
    public ResponseEntity<EntityModel<ClimaV1>> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(service.obtenerPorId(id)));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Registrar el clima de una ciudad",
            description = "Si la ciudad no existe se crea automáticamente. Invalida la cache de consultas.")
    @ApiResponse(responseCode = "201", description = "Registro creado (header Location con la URI del recurso)")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "409", description = "Ya existe una medición para esa ciudad y fecha")
    @ApiResponse(responseCode = "422", description = "Regla de negocio incumplida (temperaturaMin > temperaturaMax)")
    public ResponseEntity<EntityModel<ClimaV1>> crear(@Valid @RequestBody ClimaRequestV1 request) {
        EntityModel<ClimaV1> modelo = assembler.toModel(service.crear(request));
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }
}
