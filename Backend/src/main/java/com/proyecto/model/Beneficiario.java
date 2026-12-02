package com.proyecto.model;

import jakarta.persistence.*;

import lombok.*;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "beneficiario")
public class Beneficiario extends RegistroAuditable {
    @Column(name = "primer_nombre", nullable = false, length = 100)
    private String primerNombre;

    @Column(name = "segundo_nombre", nullable = true, length = 100)
    private String segundoNombre;

    @Column(name = "primer_apellido", nullable = false, length = 100)
    private String primerApellido;

    @Column(name = "segundo_apellido", nullable = true, length = 100)
    private String segundoApellido;

    @Column(name = "tipo_documento", nullable = true, length = 20)
    private String tipoDocumento;

    @Column(name = "numero_documento", nullable = true, length = 40)
    private String numeroDocumento;

    @Column(name = "fecha_nacimiento", nullable = true)
    private LocalDate fechaNacimiento;

    @Column(name = "celular", nullable = true, length = 30)
    private String celular;

    @Column(name = "municipio", nullable = true, length = 150)
    private String municipio;

    @Column(name = "direccion", nullable = true, length = 250)
    private String direccion;

    @Column(nullable = false, unique = true, length = 40)
    private String codigoInterno;

    private Long idBeneficiarioPrincipal;

    @Column(nullable = false, length = 450)
    private String nombreNormalizado;


    @Column(name = "grupo_poblacional", length = 150)
    private String grupoPoblacional;

    @Column(name = "genero", length = 80)
    private String genero;

    @Column(name = "pertenencia_etnica", length = 150)
    private String pertenenciaEtnica;

    @Column(name = "jefatura_hogar", nullable = false)
    @Builder.Default
    private Boolean jefaturaHogar = false;

    @Column(name = "tiene_discapacidad", nullable = false)
    @Builder.Default
    private Boolean tieneDiscapacidad = false;

    @Column(name = "discapacidad", length = 500)
    private String discapacidad;

    @Column(name = "observaciones", length = 2000)
    private String observaciones;

    @Column(name = "estado_revision_duplicidad", nullable = false, length = 40)
    @Builder.Default
    private String estadoRevisionDuplicidad = "APROBADO";

    @Column(name = "estado_consentimiento", nullable = false, length = 30)
    @Builder.Default
    private String estadoConsentimiento = "PENDIENTE";
}
