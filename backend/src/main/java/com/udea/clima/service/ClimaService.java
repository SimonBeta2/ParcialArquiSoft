package com.udea.clima.service;

import com.udea.clima.config.CacheConfig;
import com.udea.clima.dto.CiudadDto;
import com.udea.clima.dto.ClimaDto;
import com.udea.clima.dto.DatosClima;
import com.udea.clima.dto.PaginaClima;
import com.udea.clima.exception.ConflictoException;
import com.udea.clima.exception.RecursoNoEncontradoException;
import com.udea.clima.exception.ReglaNegocioException;
import com.udea.clima.model.Ciudad;
import com.udea.clima.model.Clima;
import com.udea.clima.repository.CiudadRepository;
import com.udea.clima.repository.ClimaRepository;
import com.udea.clima.util.TextoUtil;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

@Service
public class ClimaService {

    private static final Logger log = LoggerFactory.getLogger(ClimaService.class);

    private final CiudadRepository ciudadRepository;
    private final ClimaRepository climaRepository;
    private final MeterRegistry meterRegistry;

    public ClimaService(CiudadRepository ciudadRepository, ClimaRepository climaRepository,
                        MeterRegistry meterRegistry) {
        this.ciudadRepository = ciudadRepository;
        this.climaRepository = climaRepository;
        this.meterRegistry = meterRegistry;
    }

    /**
     * Consulta paginada del historial de clima de una ciudad (más reciente primero).
     * El resultado se guarda en Redis; si está en cache no se consulta PostgreSQL.
     */
    @Cacheable(cacheNames = CacheConfig.CLIMA_CIUDAD,
            key = "T(com.udea.clima.util.TextoUtil).normalizar(#pais) + '|' + "
                    + "T(com.udea.clima.util.TextoUtil).normalizar(#ciudad) + '|' + #pagina + '|' + #tamano")
    @Transactional(readOnly = true)
    public PaginaClima buscarPorCiudad(String pais, String ciudad, int pagina, int tamano) {
        log.info("CACHE MISS -> consultando PostgreSQL: clima de '{}' ({}) pagina={} tamano={}",
                ciudad, pais, pagina, tamano);
        Ciudad c = buscarCiudad(pais, ciudad);
        Page<Clima> page = climaRepository.findByCiudad(c,
                PageRequest.of(pagina, tamano, Sort.by(Sort.Direction.DESC, "fechaMedicion")));
        var contenido = new ArrayList<>(page.getContent().stream().map(ClimaDto::desde).toList());
        return new PaginaClima(contenido, pagina, tamano, page.getTotalElements());
    }

    @Cacheable(cacheNames = CacheConfig.CLIMA_ID, key = "#id")
    @Transactional(readOnly = true)
    public ClimaDto obtenerPorId(Long id) {
        log.info("CACHE MISS -> consultando PostgreSQL: clima id={}", id);
        return climaRepository.findWithCiudadById(id)
                .map(ClimaDto::desde)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un registro de clima con id " + id));
    }

    /**
     * Registra el clima. Si la ciudad no existe se crea (pais + nombre).
     * Invalida la cache de consultas por ciudad para no devolver datos viejos.
     */
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.CLIMA_CIUDAD, allEntries = true)
    public ClimaDto crear(DatosClima d) {
        if (d.temperaturaMin() != null && d.temperaturaMax() != null && d.temperaturaMin() > d.temperaturaMax()) {
            throw new ReglaNegocioException("temperaturaMin (" + d.temperaturaMin()
                    + ") no puede ser mayor que temperaturaMax (" + d.temperaturaMax() + ")");
        }

        Ciudad ciudad = ciudadRepository
                .findByNombreNormalizadoAndPaisNormalizado(TextoUtil.normalizar(d.ciudad()), TextoUtil.normalizar(d.pais()))
                .orElseGet(() -> {
                    log.info("Creando ciudad nueva '{}' ({})", d.ciudad(), d.pais());
                    return ciudadRepository.save(new Ciudad(d.ciudad(), d.pais(), d.codigoPais(), d.latitud(), d.longitud()));
                });

        LocalDateTime fecha = (d.fechaMedicion() != null ? d.fechaMedicion() : LocalDateTime.now())
                .truncatedTo(ChronoUnit.SECONDS);
        if (climaRepository.existsByCiudadAndFechaMedicion(ciudad, fecha)) {
            throw new ConflictoException("Ya existe un registro de clima para " + ciudad.getNombre()
                    + " en la fecha " + fecha);
        }

        Clima clima = new Clima(ciudad);
        clima.setTemperatura(d.temperatura());
        clima.setSensacionTermica(d.sensacionTermica());
        clima.setTemperaturaMin(d.temperaturaMin());
        clima.setTemperaturaMax(d.temperaturaMax());
        clima.setHumedad(d.humedad());
        clima.setPresion(d.presion());
        clima.setVelocidadViento(d.velocidadViento());
        clima.setDireccionViento(d.direccionViento());
        clima.setNubosidad(d.nubosidad());
        clima.setVisibilidad(d.visibilidad());
        clima.setDescripcion(d.descripcion().trim());
        clima.setIndiceUv(d.indiceUv());
        clima.setProbabilidadLluvia(d.probabilidadLluvia());
        clima.setFechaMedicion(fecha);

        Clima guardado = climaRepository.save(clima);

        Counter.builder("clima.registros.creados")
                .description("Registros de clima creados vía POST")
                .tag("pais", ciudad.getPais())
                .tag("ciudad", ciudad.getNombre())
                .register(meterRegistry)
                .increment();
        log.info("Clima registrado id={} ciudad='{}' temperatura={}°C", guardado.getId(), ciudad.getNombre(),
                guardado.getTemperatura());
        return ClimaDto.desde(guardado);
    }

    @Transactional(readOnly = true)
    public Page<CiudadDto> listarCiudades(String pais, Pageable pageable) {
        Page<Ciudad> page = (pais == null || pais.isBlank())
                ? ciudadRepository.findAll(pageable)
                : ciudadRepository.findByPaisNormalizado(TextoUtil.normalizar(pais), pageable);
        return page.map(CiudadDto::desde);
    }

    @Transactional(readOnly = true)
    public CiudadDto obtenerCiudad(Long id) {
        return ciudadRepository.findById(id)
                .map(CiudadDto::desde)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una ciudad con id " + id));
    }

    private Ciudad buscarCiudad(String pais, String ciudad) {
        return ciudadRepository
                .findByNombreNormalizadoAndPaisNormalizado(TextoUtil.normalizar(ciudad), TextoUtil.normalizar(pais))
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe la ciudad '" + ciudad + "' en el país '" + pais + "'"));
    }
}
