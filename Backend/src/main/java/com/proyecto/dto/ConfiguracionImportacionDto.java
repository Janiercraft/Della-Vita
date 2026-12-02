package com.proyecto.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfiguracionImportacionDto {


    @Builder.Default
    private Map<String, String> mapeo = new LinkedHashMap<>();

    @Builder.Default
    @NotBlank
    @Pattern(regexp = "AUTO|[,;|\\t]")
    private String separador = "AUTO";

    @Builder.Default
    private boolean mapeoExclusivo = false;

    @Builder.Default
    @NotBlank @Pattern(regexp = "AUTO|DMY|MDY")
    private String formatoFecha = "AUTO";

    @Builder.Default
    @Min(0)
    @NotNull(message = "Falta hoja")
    private Integer hoja = 0;
}
