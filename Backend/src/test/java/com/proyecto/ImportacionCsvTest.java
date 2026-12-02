package com.proyecto;
import com.proyecto.dto.ConfiguracionImportacionDto;
import com.proyecto.service.impl.LectorCsvServiceImpl;
import com.proyecto.util.MapeoColumnasImportacion;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.nio.charset.*;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
class ImportacionCsvTest {
    @Test void reconocePlantillaDelRepositorio() {
        assertThat(MapeoColumnasImportacion.detectar(List.of("Nombre","Apellido","Tipo","Documento","Municipio")))
            .containsEntry("primerNombre","Nombre").containsEntry("primerApellido","Apellido")
            .containsEntry("tipoDocumento","Tipo").containsEntry("numeroDocumento","Documento")
            .doesNotContainKey("nombreCompleto");
    }
    @Test void reconoceEncabezadosHackathonSinConfundirIdInternoConDocumento() {
        var mapeo = MapeoColumnasImportacion.detectar(List.of("ID_Beneficiario", "Nombre_completo",
                "Tipo_documento", "Numero_documento_ficticio", "Municipio", "Tipo_poblacion", "Observaciones"));
        assertThat(mapeo).containsEntry("numeroDocumento", "Numero_documento_ficticio")
                .containsEntry("grupoPoblacional", "Tipo_poblacion")
                .containsEntry("observaciones", "Observaciones")
                .doesNotContainValue("ID_Beneficiario");
        assertThat(MapeoColumnasImportacion.detectar(List.of("Numero_documento", "Numero_documento_ficticio")))
                .containsEntry("numeroDocumento", "Numero_documento");
        assertThat(MapeoColumnasImportacion.detectar(List.of("ID_Beneficiario")))
                .doesNotContainKey("numeroDocumento");
    }
    @Test void conservaNombreCompletoSinApellidoSeparado() {
        assertThat(MapeoColumnasImportacion.detectar(List.of("Nombre","Documento")))
            .containsEntry("nombreCompleto","Nombre").doesNotContainKey("primerNombre");
    }
    @Test void leeExcelCsvWindowsYConservaCabecerasEnPrimeraFilaInvalida() {
        var lector = new LectorCsvServiceImpl();
        ReflectionTestUtils.setField(lector,"maxFilas",100);
        var filas = lector.leer("Nombre;Apellido;Tipo;Documento\nIncompleta\nJosé;Muñoz;CC;001234\n".getBytes(Charset.forName("windows-1252")), ConfiguracionImportacionDto.builder().build());
        assertThat(filas).hasSize(2);
        assertThat(filas.get(0)).containsKeys("Nombre","Apellido","__error");
        assertThat(filas.get(1)).containsEntry("Nombre","José").containsEntry("Apellido","Muñoz").containsEntry("Documento","001234");
    }
    @Test void aceptaBomUtf8YComillas() {
        var lector = new LectorCsvServiceImpl();
        ReflectionTestUtils.setField(lector,"maxFilas",100);
        var filas = lector.leer("\uFEFFNombre,Apellido,Municipio\nAna,Ruiz,\"Turbo, Antioquia\"\n".getBytes(StandardCharsets.UTF_8), ConfiguracionImportacionDto.builder().build());
        assertThat(filas.get(0)).containsEntry("Nombre","Ana").containsEntry("Municipio","Turbo, Antioquia");
    }
}
