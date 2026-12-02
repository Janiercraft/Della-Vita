package com.proyecto;

import com.proyecto.util.CsvTolerante;
import com.proyecto.util.FechaImportacion;
import com.proyecto.util.MapeoColumnasImportacion;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class CsvToleranteTest {
    private List<Map<String,String>> leer(String s) {
        return CsvTolerante.leer(s.getBytes(StandardCharsets.UTF_8),"AUTO",100);
    }

    @Test void detectaCabeceraConPreliminarYConservaLineasFisicas(){
        var filas=leer("Reporte mensual\r\n\r\nNombre;Apellido;Documento\r\nAna;Ruiz;000123\r\n");
        assertThat(filas).hasSize(2);
        assertThat(filas.get(0)).containsKey("__error").containsEntry("__fila","1");
        assertThat(filas.get(1)).containsEntry("__fila","4").containsEntry("Documento","000123").doesNotContainKey("__error");
    }

    @Test void leeUtf16YDirectivaExcel(){
        var filas=CsvTolerante.leer(("\uFEFFsep=;\r\nNombre;Apellido\r\nJosé;Muñoz\r\n").getBytes(StandardCharsets.UTF_16LE),"AUTO",100);
        assertThat(filas).hasSize(1);
        assertThat(filas.get(0)).containsEntry("Nombre","José").containsEntry("Apellido","Muñoz").containsEntry("__fila","3");
    }

    @Test void conservaSaltosDeLineaYComillasEscapadas(){
        var filas=leer("Nombre,Apellido,Direccion\nAna,Ruiz,\"Calle 1,\nEdificio \"\"Sol\"\"\"\nJuan,Paz,Casa\n");
        assertThat(filas).hasSize(2);
        assertThat(filas.get(0)).containsEntry("Direccion","Calle 1,\nEdificio \"Sol\"");
        assertThat(filas.get(1)).containsEntry("__fila","4").containsEntry("Nombre","Juan");
    }

    @Test void recuperaFilasValidasDespuesDeErroresLocales(){
        var filas=leer("Nombre;Apellido;Documento\nAna;Ruiz;01\nFalta apellido\nLu\"is;Paz;02\nJuan;Paz;03\n");
        assertThat(filas).hasSize(4);
        assertThat(filas.get(1)).containsKey("__error");
        assertThat(filas.get(2)).containsKey("__error");
        assertThat(filas.get(3)).containsEntry("Nombre","Juan").doesNotContainKey("__error");
    }

    @Test void noAdivinaLimitesTrasComillaSinCerrar(){
        var filas=leer("Nombre;Apellido\nAna;Ruiz\n\"Incompleta;Paz\nJuan;Paz");
        assertThat(filas).hasSize(2);
        assertThat(filas.get(1)).containsKey("__error").containsEntry("__fila","3");
    }

    @Test void columnasDuplicadasYVaciasNoSeMezclan(){
        var filas=leer("Nombre;Nombre;;Apellido\nAna;Maria;x;Ruiz\n");
        var fila=filas.get(0);
        assertThat(fila).containsEntry("Nombre [columna 1]","Ana").containsEntry("Nombre [columna 2]","Maria")
            .containsEntry("Columna 3","x").containsEntry("Apellido","Ruiz");
        assertThat(MapeoColumnasImportacion.detectar(fila.keySet())).doesNotContainKeys("primerNombre","nombreCompleto");
    }

    @Test void fechasSegurasYOrdenElegido(){
        assertThat(FechaImportacion.interpretar("31/12/2000","AUTO")).isEqualTo(LocalDate.of(2000,12,31));
        assertThat(FechaImportacion.interpretar("12/31/2000","AUTO")).isEqualTo(LocalDate.of(2000,12,31));
        assertThat(FechaImportacion.interpretar("03/04/2000","DMY")).isEqualTo(LocalDate.of(2000,4,3));
        assertThat(FechaImportacion.interpretar("03/04/2000","MDY")).isEqualTo(LocalDate.of(2000,3,4));
        assertThatThrownBy(()->FechaImportacion.interpretar("03/04/2000","AUTO")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(()->FechaImportacion.interpretar("31/02/2000","DMY")).isInstanceOf(java.time.DateTimeException.class);
    }
}
