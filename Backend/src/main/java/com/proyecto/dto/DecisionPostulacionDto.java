package com.proyecto.dto;
import jakarta.validation.constraints.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class DecisionPostulacionDto {
    @NotBlank @Pattern(regexp = "ACEPTAR|RECHAZAR")
    private String accion;
    @NotNull @PositiveOrZero
    private Long version;
    @NotBlank @Size(max = 500)
    private String motivo;
}
