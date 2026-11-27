package com.udea.clima.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Registro (medición) del clima de una ciudad en un momento dado.
 * Una ciudad tiene muchos registros de clima (relación 1:N).
 */
@Entity
@Table(name = "climas",
        uniqueConstraints = @UniqueConstraint(name = "uk_clima_ciudad_fecha",
                columnNames = {"ciudad_id", "fecha_medicion"}),
        indexes = @Index(name = "idx_clima_ciudad_fecha", columnList = "ciudad_id, fecha_medicion"))
public class Clima {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ciudad_id", nullable = false)
    private Ciudad ciudad;

    /** Temperatura en °C */
    @Column(nullable = false)
    private Double temperatura;

    @Column(name = "sensacion_termica")
    private Double sensacionTermica;

    @Column(name = "temperatura_min")
    private Double temperaturaMin;

    @Column(name = "temperatura_max")
    private Double temperaturaMax;

    /** Humedad relativa en % */
    @Column(nullable = false)
    private Integer humedad;

    /** Presión atmosférica en hPa */
    private Double presion;

    /** Velocidad del viento en km/h */
    @Column(name = "velocidad_viento")
    private Double velocidadViento;

    /** Dirección del viento en grados (0-360) */
    @Column(name = "direccion_viento")
    private Integer direccionViento;

    /** Nubosidad en % */
    private Integer nubosidad;

    /** Visibilidad en km */
    private Double visibilidad;

    /** Índice UV (agregado en la v2 del API) */
    @Column(name = "indice_uv")
    private Double indiceUv;

    /** Probabilidad de lluvia en % (agregado en la v2 del API) */
    @Column(name = "probabilidad_lluvia")
    private Integer probabilidadLluvia;

    @Column(nullable = false, length = 150)
    private String descripcion;

    @Column(name = "fecha_medicion", nullable = false)
    private LocalDateTime fechaMedicion;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    protected Clima() {
    }

    public Clima(Ciudad ciudad) {
        this.ciudad = ciudad;
    }

    @PrePersist
    void antesDeGuardar() {
        fechaRegistro = LocalDateTime.now();
        if (fechaMedicion == null) {
            fechaMedicion = fechaRegistro;
        }
    }

    public Long getId() { return id; }
    public Ciudad getCiudad() { return ciudad; }
    public Double getTemperatura() { return temperatura; }
    public void setTemperatura(Double temperatura) { this.temperatura = temperatura; }
    public Double getSensacionTermica() { return sensacionTermica; }
    public void setSensacionTermica(Double sensacionTermica) { this.sensacionTermica = sensacionTermica; }
    public Double getTemperaturaMin() { return temperaturaMin; }
    public void setTemperaturaMin(Double temperaturaMin) { this.temperaturaMin = temperaturaMin; }
    public Double getTemperaturaMax() { return temperaturaMax; }
    public void setTemperaturaMax(Double temperaturaMax) { this.temperaturaMax = temperaturaMax; }
    public Integer getHumedad() { return humedad; }
    public void setHumedad(Integer humedad) { this.humedad = humedad; }
    public Double getPresion() { return presion; }
    public void setPresion(Double presion) { this.presion = presion; }
    public Double getVelocidadViento() { return velocidadViento; }
    public void setVelocidadViento(Double velocidadViento) { this.velocidadViento = velocidadViento; }
    public Integer getDireccionViento() { return direccionViento; }
    public void setDireccionViento(Integer direccionViento) { this.direccionViento = direccionViento; }
    public Integer getNubosidad() { return nubosidad; }
    public void setNubosidad(Integer nubosidad) { this.nubosidad = nubosidad; }
    public Double getVisibilidad() { return visibilidad; }
    public void setVisibilidad(Double visibilidad) { this.visibilidad = visibilidad; }
    public Double getIndiceUv() { return indiceUv; }
    public void setIndiceUv(Double indiceUv) { this.indiceUv = indiceUv; }
    public Integer getProbabilidadLluvia() { return probabilidadLluvia; }
    public void setProbabilidadLluvia(Integer probabilidadLluvia) { this.probabilidadLluvia = probabilidadLluvia; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public LocalDateTime getFechaMedicion() { return fechaMedicion; }
    public void setFechaMedicion(LocalDateTime fechaMedicion) { this.fechaMedicion = fechaMedicion; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
}
