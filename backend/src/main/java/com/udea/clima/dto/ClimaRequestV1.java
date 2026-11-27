package com.udea.clima.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

@Schema(name = "ClimaRequestV1", description = "Datos para registrar el clima de una ciudad (v1)")
public record ClimaRequestV1(
        @Schema(example = "Colombia") @NotBlank @Size(max = 100) String pais,
        @Schema(example = "Medellín") @NotBlank @Size(max = 100) String ciudad,
        @Schema(example = "CO") @Size(min = 2, max = 3) String codigoPais,
        @Schema(example = "6.2442") @DecimalMin("-90") @DecimalMax("90") Double latitud,
        @Schema(example = "-75.5812") @DecimalMin("-180") @DecimalMax("180") Double longitud,
        @Schema(description = "°C", example = "24.5") @NotNull @DecimalMin("-90") @DecimalMax("60") Double temperatura,
        @Schema(description = "°C", example = "25.3") @DecimalMin("-100") @DecimalMax("70") Double sensacionTermica,
        @Schema(description = "°C", example = "17.0") @DecimalMin("-90") @DecimalMax("60") Double temperaturaMin,
        @Schema(description = "°C", example = "28.0") @DecimalMin("-90") @DecimalMax("60") Double temperaturaMax,
        @Schema(description = "%", example = "68") @NotNull @Min(0) @Max(100) Integer humedad,
        @Schema(description = "hPa", example = "1013.2") @DecimalMin("850") @DecimalMax("1100") Double presion,
        @Schema(description = "km/h", example = "11.5") @PositiveOrZero Double velocidadViento,
        @Schema(description = "grados 0-360", example = "200") @Min(0) @Max(360) Integer direccionViento,
        @Schema(description = "%", example = "40") @Min(0) @Max(100) Integer nubosidad,
        @Schema(description = "km", example = "10.0") @PositiveOrZero Double visibilidad,
        @Schema(example = "Parcialmente nublado") @NotBlank @Size(max = 150) String descripcion,
        @Schema(description = "Si no se envía se usa la fecha actual", example = "2026-11-27T08:00:00")
        @PastOrPresent LocalDateTime fechaMedicion
) implements DatosClima {
}
