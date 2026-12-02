package com.proyecto.service.impl;

import com.proyecto.dto.*;
import com.proyecto.exception.ExcepcionNegocio;
import com.proyecto.model.*;
import com.proyecto.repository.*;
import com.proyecto.service.*;
import com.proyecto.util.Paginacion;
import com.proyecto.util.MapeoColumnasImportacion;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.apache.commons.csv.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImportacionServiceImpl implements ImportacionService {
    private final PreparacionImportacionService preparacionService;
    private final ProcesamientoFilaService procesamientoService;
    private final ImportacionRepository importacionRepository;
    private final FilaImportacionRepository filaRepository;
    private final List<LectorArchivoService> lectores;

    @Override
    public ImportacionDto cargar(
            MultipartFile archivo, ConfiguracionImportacionDto configuracion, boolean confirmar) {
        try {
            Long id =
                    preparacionService.preparar(
                            archivo.getOriginalFilename(), archivo.getBytes(), configuracion);
            if (confirmar) {
                return confirmar(id);
            }
            return consultar(id);
        } catch (IOException error) {
            throw ExcepcionNegocio.invalido("No se pudo leer el archivo");
        }
    }

    @Override
    public ImportacionDto cargarAutomatico(
            MultipartFile archivo, boolean confirmar, int hoja, String separador) {
        ConfiguracionImportacionDto configuracion = ConfiguracionImportacionDto.builder()
                .mapeo(new LinkedHashMap<>())
                .hoja(Math.max(0, hoja))
                .separador(separador == null || separador.isBlank() ? "AUTO" : separador)
                .build();
        return cargar(archivo, configuracion, confirmar);
    }

    @Override
    public AnalisisColumnasImportacionDto analizar(
            MultipartFile archivo, int hoja, String separador) {
        try {
            String nombre = archivo.getOriginalFilename();
            if (nombre == null || nombre.isBlank()) {
                throw ExcepcionNegocio.invalido("Nombre de archivo invalido");
            }
            if (archivo.isEmpty() || archivo.getSize() > 10L * 1024 * 1024) {
                throw ExcepcionNegocio.invalido("El archivo debe contener datos y pesar como maximo 10 MB");
            }
            ConfiguracionImportacionDto configuracion = ConfiguracionImportacionDto.builder()
                    .mapeo(new LinkedHashMap<>())
                    .hoja(Math.max(0, hoja))
                    .separador(separador == null || separador.isBlank() ? "AUTO" : separador)
                    .build();
            LectorArchivoService lector = lectores.stream()
                    .filter(actual -> actual.soporta(nombre))
                    .findFirst()
                    .orElseThrow(() -> ExcepcionNegocio.invalido(
                            "Formato no soportado: use CSV, XLSX o XLS"));
            List<Map<String, String>> filas = lector.leer(archivo.getBytes(), configuracion);
            if (filas.isEmpty()) {
                throw ExcepcionNegocio.invalido("El archivo no contiene filas de datos");
            }
            List<String> columnas = filas.getFirst().keySet().stream()
                    .filter(c -> !c.startsWith("__"))
                    .toList();
            Map<String, String> mapeo = MapeoColumnasImportacion.detectar(columnas);
            return AnalisisColumnasImportacionDto.builder()
                    .archivo(nombre)
                    .columnasDetectadas(columnas)
                    .mapeoDetectado(mapeo)
                    .columnasNoReconocidas(MapeoColumnasImportacion.noReconocidas(columnas, mapeo))
                    .build();
        } catch (IOException error) {
            throw ExcepcionNegocio.invalido("No se pudo leer el archivo");
        }
    }

    @Override
    public ImportacionDto confirmar(Long id) {
        obtener(id);
        List<Long> pendientes = filaRepository.consultarPendientesDeProcesar(id);
        for (Long idFila : pendientes) {
            try {
                procesamientoService.procesar(idFila);
            } catch (DataIntegrityViolationException error) {

                try {
                    procesamientoService.procesar(idFila);
                } catch (ExcepcionNegocio segundoError) {
                    procesamientoService.marcarError(idFila, segundoError.getMessage());
                } catch (DataIntegrityViolationException segundoError) {
                    procesamientoService.marcarError(
                            idFila, "Conflicto de integridad al guardar la fila");
                }
            } catch (ExcepcionNegocio error) {
                procesamientoService.marcarError(idFila, error.getMessage());
            }


        }
        log.info("Procesamiento de importacion finalizado, id={}", id);
        return consultar(id);
    }

    @Override
    public ImportacionDto consultar(Long id) {
        Importacion importacion = obtener(id);
        Map<String, Long> resultados = new LinkedHashMap<>();
        for (String estado :
                List.of(
                        "NUEVO",
                        "IMPORTADO",
                        "DUPLICADO",
                        "PENDIENTE",
                        "ERROR",
                        "OMITIDO",
                        "VINCULADO")) {
            resultados.put(estado, 0L);
        }
        for (Object[] conteo : filaRepository.contarResultados(id)) {
            resultados.put((String) conteo[0], (Long) conteo[1]);
        }
        String estado =
                resultados.get("NUEVO") > 0
                        ? "POR_PROCESAR"
                        : resultados.get("PENDIENTE") > 0 ? "REQUIERE_REVISION" : "FINALIZADA";
        return ImportacionDto.builder()
                .id(id)
                .nombreArchivo(importacion.getNombreArchivo())
                .fecha(importacion.getFecha())
                .estado(estado)
                .total(resultados.values().stream().mapToLong(Long::longValue).sum())
                .resultados(resultados)
                .build();
    }

    @Override
    public Page<ImportacionDto> listar(int pagina, int tamanio) {
        return importacionRepository
                .findAll(Paginacion.crear(pagina, tamanio))
                .map(importacion -> consultar(importacion.getId()));
    }

    @Override
    public Page<FilaImportacion> listarFilas(Long id, String estado, int pagina, int tamanio) {
        obtener(id);
        if (estado == null) {
            return filaRepository.findByIdImportacion(id, Paginacion.crear(pagina, tamanio));
        }
        if (!Set.of("NUEVO", "IMPORTADO", "DUPLICADO", "PENDIENTE", "ERROR", "OMITIDO", "VINCULADO")
                .contains(estado)) {
            throw ExcepcionNegocio.invalido("Estado de fila invalido");
        }
        return filaRepository.findByIdImportacionAndEstado(
                id, estado, Paginacion.crear(pagina, tamanio));
    }

    @Override
    public byte[] reporte(Long id, boolean soloDuplicados) {
        obtener(id);
        Map<String,Long> totales=new TreeMap<>();
        for(FilaImportacion fila:filaRepository.findByIdImportacionOrderByNumeroFila(id)) {
            if(soloDuplicados && !Set.of("DUPLICADO","PENDIENTE","VINCULADO").contains(fila.getEstado())) continue;
            totales.merge(fila.getEstado(),1L,Long::sum);
        }
        StringWriter salida=new StringWriter();
        try(CSVPrinter csv=new CSVPrinter(salida,CSVFormat.DEFAULT.builder().setHeader("estado","cantidad").get())) {
            for(var item:totales.entrySet()) csv.printRecord(item.getKey(),item.getValue());
        } catch(IOException error) {
            throw new IllegalStateException("No fue posible generar el reporte");
        }
        return ("\uFEFF"+salida).getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public ImportacionDto resolver(Long id, Long idFila, ResolverFilaDto dto) {
        obtener(id);
        procesamientoService.resolver(id, idFila, dto);
        return consultar(id);
    }

    private Importacion obtener(Long id) {
        Optional<Importacion> importacion = importacionRepository.findById(id);
        if (importacion.isEmpty()) {
            throw ExcepcionNegocio.noEncontrado("Importacion");
        }
        return importacion.get();
    }
}
