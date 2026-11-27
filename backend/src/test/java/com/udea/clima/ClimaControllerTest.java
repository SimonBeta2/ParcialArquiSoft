package com.udea.clima;

import com.udea.clima.controller.v1.CiudadControllerV1;
import com.udea.clima.controller.v1.ClimaControllerV1;
import com.udea.clima.controller.v2.ClimaControllerV2;
import com.udea.clima.dto.ClimaDto;
import com.udea.clima.dto.DatosClima;
import com.udea.clima.dto.PaginaClima;
import com.udea.clima.exception.ConflictoException;
import com.udea.clima.exception.RecursoNoEncontradoException;
import com.udea.clima.exception.ReglaNegocioException;
import com.udea.clima.hateoas.CiudadAssembler;
import com.udea.clima.hateoas.ClimaAssemblerV1;
import com.udea.clima.hateoas.ClimaAssemblerV2;
import com.udea.clima.service.ClimaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {ClimaControllerV1.class, ClimaControllerV2.class, CiudadControllerV1.class})
@Import({ClimaAssemblerV1.class, ClimaAssemblerV2.class, CiudadAssembler.class})
@ActiveProfiles("test")
class ClimaControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ClimaService service;

    private static ClimaDto ejemplo(long id) {
        return new ClimaDto(id, 1L, "Medellín", "Colombia", "CO", 6.24, -75.58,
                24.0, 25.0, 18.0, 28.0, 70, 1013.0, 10.0, 180, 40, 10.0, 7.5, 30,
                "Parcialmente nublado", LocalDateTime.of(2026, 11, 27, 8, 0), LocalDateTime.of(2026, 11, 27, 8, 1));
    }

    private static final String BODY_V1 = """
            {"pais":"Colombia","ciudad":"Medellín","temperatura":24.0,"humedad":70,
             "descripcion":"Parcialmente nublado"}
            """;

    @Test
    void getV1_devuelve200_conHateoasYPaginacion() throws Exception {
        when(service.buscarPorCiudad("Colombia", "Medellín", 0, 2))
                .thenReturn(new PaginaClima(new ArrayList<>(List.of(ejemplo(1), ejemplo(2))), 0, 2, 12));

        mvc.perform(get("/api/v1/clima").param("pais", "Colombia").param("ciudad", "Medellín")
                        .param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/hal+json"))
                .andExpect(jsonPath("$._embedded.climas", hasSize(2)))
                .andExpect(jsonPath("$._embedded.climas[0].temperatura").value(24.0))
                .andExpect(jsonPath("$._embedded.climas[0]._links.self.href", endsWith("/api/v1/clima/1")))
                .andExpect(jsonPath("$._embedded.climas[0]._links.ciudad.href", endsWith("/api/v1/ciudades/1")))
                .andExpect(jsonPath("$._links.next.href", containsString("page=1")))
                .andExpect(jsonPath("$._links.last.href", containsString("page=5")))
                .andExpect(jsonPath("$._links.registrar-clima").exists())
                .andExpect(jsonPath("$.page.totalElements").value(12))
                .andExpect(jsonPath("$.page.totalPages").value(6));
    }

    @Test
    void getV2_devuelveRepresentacionEstructurada() throws Exception {
        when(service.buscarPorCiudad(anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(new PaginaClima(new ArrayList<>(List.of(ejemplo(1))), 0, 5, 1));

        mvc.perform(get("/api/v2/clima").param("pais", "Colombia").param("ciudad", "Medellín"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.climas[0].ciudad.nombre").value("Medellín"))
                .andExpect(jsonPath("$._embedded.climas[0].temperatura.fahrenheit").value(75.2))
                .andExpect(jsonPath("$._embedded.climas[0].viento.direccionCardinal").value("S"))
                .andExpect(jsonPath("$._embedded.climas[0].indiceUv.nivel").value("Alto"))
                .andExpect(jsonPath("$._embedded.climas[0]._links.self.href", endsWith("/api/v2/clima/1")));
    }

    @Test
    void get_sinParametros_devuelve400() throws Exception {
        mvc.perform(get("/api/v1/clima").param("pais", "Colombia"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void get_tamanoInvalido_devuelve400() throws Exception {
        mvc.perform(get("/api/v1/clima").param("pais", "Colombia").param("ciudad", "Medellín").param("size", "500"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void get_ciudadInexistente_devuelve404() throws Exception {
        when(service.buscarPorCiudad(anyString(), anyString(), anyInt(), anyInt()))
                .thenThrow(new RecursoNoEncontradoException("No existe la ciudad"));

        mvc.perform(get("/api/v1/clima").param("pais", "Colombia").param("ciudad", "Gotham"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void post_valido_devuelve201ConLocation() throws Exception {
        when(service.crear(any(DatosClima.class))).thenReturn(ejemplo(99));

        mvc.perform(post("/api/v1/clima").contentType(MediaType.APPLICATION_JSON).content(BODY_V1))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/clima/99")))
                .andExpect(jsonPath("$.id").value(99))
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/v1/clima/99")));
    }

    @Test
    void post_invalido_devuelve400ConErrores() throws Exception {
        mvc.perform(post("/api/v1/clima").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pais\":\"\",\"ciudad\":\"Medellín\",\"temperatura\":200,\"humedad\":150}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.pais").exists())
                .andExpect(jsonPath("$.errores.temperatura").exists())
                .andExpect(jsonPath("$.errores.humedad").exists())
                .andExpect(jsonPath("$.errores.descripcion").exists());
    }

    @Test
    void postV2_sinCoordenadas_devuelve400() throws Exception {
        mvc.perform(post("/api/v2/clima").contentType(MediaType.APPLICATION_JSON).content(BODY_V1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.codigoPais").exists())
                .andExpect(jsonPath("$.errores.latitud").exists());
    }

    @Test
    void post_duplicado_devuelve409() throws Exception {
        when(service.crear(any(DatosClima.class))).thenThrow(new ConflictoException("duplicado"));

        mvc.perform(post("/api/v1/clima").contentType(MediaType.APPLICATION_JSON).content(BODY_V1))
                .andExpect(status().isConflict());
    }

    @Test
    void post_reglaNegocio_devuelve422() throws Exception {
        when(service.crear(any(DatosClima.class))).thenThrow(new ReglaNegocioException("min > max"));

        mvc.perform(post("/api/v1/clima").contentType(MediaType.APPLICATION_JSON).content(BODY_V1))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void post_contentTypeIncorrecto_devuelve415() throws Exception {
        mvc.perform(post("/api/v1/clima").contentType(MediaType.TEXT_PLAIN).content("hola"))
                .andExpect(status().isUnsupportedMediaType());
    }
}
