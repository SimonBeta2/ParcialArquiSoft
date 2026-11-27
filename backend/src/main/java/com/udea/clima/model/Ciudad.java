package com.udea.clima.model;

import com.udea.clima.util.TextoUtil;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "ciudades",
        uniqueConstraints = @UniqueConstraint(name = "uk_ciudad_pais",
                columnNames = {"nombre_normalizado", "pais_normalizado"}))
public class Ciudad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 100)
    private String pais;

    @Column(name = "codigo_pais", length = 3)
    private String codigoPais;

    private Double latitud;

    private Double longitud;

    @Column(name = "nombre_normalizado", nullable = false, length = 100)
    private String nombreNormalizado;

    @Column(name = "pais_normalizado", nullable = false, length = 100)
    private String paisNormalizado;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    protected Ciudad() {
    }

    public Ciudad(String nombre, String pais, String codigoPais, Double latitud, Double longitud) {
        this.nombre = nombre.trim();
        this.pais = pais.trim();
        this.codigoPais = codigoPais == null ? null : codigoPais.trim().toUpperCase();
        this.latitud = latitud;
        this.longitud = longitud;
    }

    @PrePersist
    @PreUpdate
    void antesDeGuardar() {
        this.nombreNormalizado = TextoUtil.normalizar(nombre);
        this.paisNormalizado = TextoUtil.normalizar(pais);
        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getPais() { return pais; }
    public String getCodigoPais() { return codigoPais; }
    public Double getLatitud() { return latitud; }
    public Double getLongitud() { return longitud; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
}
