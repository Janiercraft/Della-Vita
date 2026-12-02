package com.proyecto.service.impl;

import com.proyecto.dto.ConfiguracionImportacionDto;
import com.proyecto.exception.ExcepcionNegocio;
import com.proyecto.service.LectorArchivoService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class LectorCsvServiceImpl implements LectorArchivoService {
    @Value("${application.importacion.max-filas}")
    private int maxFilas;

    @Override
    public boolean soporta(String nombre) {
        return nombre.toLowerCase(Locale.ROOT).endsWith(".csv");
    }

    @Override
    public List<Map<String, String>> leer(byte[] contenido, ConfiguracionImportacionDto configuracion) {
        try {
            List<Map<String,String>> filas = com.proyecto.util.CsvTolerante.leer(contenido, configuracion.getSeparador(), maxFilas);
            if (!filas.isEmpty()) validarEncabezados(filas.getFirst().keySet().stream().filter(c -> !c.startsWith("__")).toList(), configuracion);
            return filas;
        } catch (IllegalArgumentException error) {
            throw ExcepcionNegocio.invalido(error.getMessage());
        }
    }

    public static void validarEncabezados(
            List<String> encabezados, ConfiguracionImportacionDto configuracion) {
        if (encabezados.isEmpty()
                || encabezados.size() > 200
                || encabezados.stream().anyMatch(valor -> valor.isBlank() || valor.startsWith("__"))
                || new HashSet<>(encabezados).size() != encabezados.size()) {
            throw ExcepcionNegocio.invalido(
                    "Use de 1 a 200 encabezados no vacios, unicos y sin prefijo reservado __");
        }
        Map<String, String> mapeo = configuracion.getMapeo() == null ? Map.of() : configuracion.getMapeo();
        for (String columna : mapeo.values()) {
            if (!encabezados.contains(columna)) {
                throw ExcepcionNegocio.invalido("No se encontro la columna mapeada: " + columna);
            }
        }
    }
}
