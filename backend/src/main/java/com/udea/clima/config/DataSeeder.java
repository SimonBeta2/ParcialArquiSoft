package com.udea.clima.config;

import com.udea.clima.dto.ClimaRequestV2;
import com.udea.clima.repository.CiudadRepository;
import com.udea.clima.service.ClimaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Carga datos de ejemplo la primera vez que arranca (BD vacía). */
@Configuration
@Profile("!test")
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private record Semilla(String pais, String ciudad, String codigo, double lat, double lon,
                           double tempBase, int humedad, String descripcion) {
    }

    @Bean
    CommandLineRunner cargarDatos(CiudadRepository ciudades, ClimaService servicio) {
        return args -> {
            if (ciudades.count() > 0) {
                return;
            }
            List<Semilla> semillas = List.of(
                    new Semilla("Colombia", "Medellín", "CO", 6.2442, -75.5812, 23, 70, "Parcialmente nublado"),
                    new Semilla("Colombia", "Bogotá", "CO", 4.7110, -74.0721, 14, 80, "Lluvia ligera"),
                    new Semilla("Colombia", "Cartagena", "CO", 10.3910, -75.4794, 30, 78, "Soleado"),
                    new Semilla("Perú", "Lima", "PE", -12.0464, -77.0428, 19, 85, "Nublado"),
                    new Semilla("España", "Madrid", "ES", 40.4168, -3.7038, 9, 60, "Despejado"),
                    new Semilla("Argentina", "Buenos Aires", "AR", -34.6037, -58.3816, 25, 65, "Soleado"));

            LocalDateTime ahora = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS);
            for (Semilla s : semillas) {
                // 12 mediciones por ciudad (una cada 3 horas) para poder probar la paginación
                for (int i = 0; i < 12; i++) {
                    double variacion = Math.sin(i / 2.0) * 3;
                    double temp = Math.round((s.tempBase() + variacion) * 10) / 10.0;
                    servicio.crear(new ClimaRequestV2(
                            s.pais(), s.ciudad(), s.codigo(), s.lat(), s.lon(),
                            temp, temp + 1.2, temp - 4, temp + 4,
                            Math.min(100, s.humedad() + (i % 3) * 3), 1010.0 + i % 5,
                            8.0 + i, (i * 45) % 360, 20 + (i * 7) % 70, 10.0,
                            s.descripcion(), ahora.minusHours(3L * i),
                            Math.max(0, 8 - i * 0.6), (i * 9) % 100));
                }
            }
            log.info("Datos de ejemplo cargados: {} ciudades", semillas.size());
        };
    }
}
