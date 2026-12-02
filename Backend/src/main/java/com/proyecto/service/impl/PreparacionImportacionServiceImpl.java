package com.proyecto.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.dto.*;
import com.proyecto.exception.ExcepcionNegocio;
import com.proyecto.model.*;
import com.proyecto.repository.*;
import com.proyecto.service.*;
import com.proyecto.util.Normalizador;
import com.proyecto.util.MapeoColumnasImportacion;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class PreparacionImportacionServiceImpl implements PreparacionImportacionService {
    private final List<LectorArchivoService> lectores;
    private final ImportacionRepository importacionRepository;
    private final FilaImportacionRepository filaRepository;
    private final ControlImportacionRepository controlRepository;
    private final HuellaService huellaService;
    private final AuditoriaService auditoriaService;
    private final ObjectMapper mapper;
    private final Validator validator;
    private static final Set<String> CAMPOS =
            Set.of(
                    "nombreCompleto",
                    "primerNombre",
                    "segundoNombre",
                    "primerApellido",
                    "segundoApellido",
                    "tipoDocumento",
                    "numeroDocumento",
                    "fechaNacimiento",
                    "celular",
                    "municipio",
                    "direccion",
                    "grupoPoblacional",
                    "genero",
                    "observaciones");

    @Override
    @Transactional
    public Long preparar(
            String nombreArchivo, byte[] contenido, ConfiguracionImportacionDto configuracion) {
        if (contenido.length == 0 || contenido.length > 10 * 1024 * 1024) {
            throw ExcepcionNegocio.invalido(
                    "El archivo debe contener datos y pesar como maximo 10 MB");
        }
        if (nombreArchivo == null || nombreArchivo.length() > 255) {
            throw ExcepcionNegocio.invalido("Nombre de archivo invalido");
        }
        if (configuracion == null) {
            configuracion = ConfiguracionImportacionDto.builder().build();
        }
        if (configuracion.getMapeo() == null) {
            configuracion.setMapeo(new LinkedHashMap<>());
        }
        if (!CAMPOS.containsAll(configuracion.getMapeo().keySet())) {
            throw ExcepcionNegocio.invalido("El mapeo contiene campos no admitidos");
        }
        if (configuracion.getMapeo().values().stream()
                .anyMatch(valor -> valor == null || valor.isBlank())) {
            throw ExcepcionNegocio.invalido("El mapeo contiene encabezados vacios");
        }
        LectorArchivoService lectorSeleccionado = null;
        for (LectorArchivoService lector : lectores) {
            if (lector.soporta(nombreArchivo)) {
                lectorSeleccionado = lector;
                break;
            }
        }
        if (lectorSeleccionado == null) {
            throw ExcepcionNegocio.invalido(
                    "Formato no soportado: use CSV, XLSX o XLS. Otros origenes requieren un"
                            + " adaptador");
        }
        List<Map<String, String>> filas = lectorSeleccionado.leer(contenido, configuracion);
        if (filas.isEmpty()) {
            throw ExcepcionNegocio.invalido("El archivo no contiene filas de datos");
        }

        List<String> encabezados = filas.getFirst().keySet().stream()
                .filter(campo -> !campo.startsWith("__"))
                .toList();
        Map<String, String> mapeoFinal = new LinkedHashMap<>(
                configuracion.isMapeoExclusivo() ? Map.of() : MapeoColumnasImportacion.detectar(encabezados));

        Map<String, String> manual = configuracion.getMapeo();
        if (manual.containsKey("nombreCompleto")) {
            mapeoFinal.keySet().removeAll(Set.of("primerNombre", "segundoNombre", "primerApellido", "segundoApellido"));
        }
        mapeoFinal.putAll(manual);
        if (!manual.containsKey("nombreCompleto") && mapeoFinal.containsKey("primerNombre")
                && mapeoFinal.containsKey("primerApellido")) mapeoFinal.remove("nombreCompleto");
        if (configuracion.isMapeoExclusivo() && mapeoFinal.containsKey("nombreCompleto") &&
                Set.of("primerNombre", "segundoNombre", "primerApellido", "segundoApellido").stream().anyMatch(mapeoFinal::containsKey)) {
            throw ExcepcionNegocio.invalido("Seleccione nombre completo o nombres y apellidos separados, no ambos");
        }
        boolean tieneNombreCompleto = mapeoFinal.containsKey("nombreCompleto");
        boolean tieneNombreSeparado = mapeoFinal.containsKey("primerNombre")
                && mapeoFinal.containsKey("primerApellido");
        if (!tieneNombreCompleto && !tieneNombreSeparado) {
            throw ExcepcionNegocio.invalido(
                    "Mapee primerNombre y primerApellido o una columna de nombreCompleto");
        }
        if (new HashSet<>(mapeoFinal.values()).size() != mapeoFinal.size()) {
            throw ExcepcionNegocio.invalido("Una columna no puede representar dos campos distintos");
        }
        configuracion.setMapeo(mapeoFinal);

        Map<String, Object> opciones = new TreeMap<>();
        opciones.put("mapeo", new TreeMap<>(mapeoFinal));
        opciones.put("separador", configuracion.getSeparador());
        opciones.put("hoja", configuracion.getHoja());
        opciones.put("formatoFecha", configuracion.getFormatoFecha());
        opciones.put("contenido", huellaService.calcularBytes(contenido));


        String columnaTipo = mapeoFinal.get("tipoDocumento");
        String columnaNumero = mapeoFinal.get("numeroDocumento");
        if (columnaTipo != null && filas.stream().anyMatch(fila ->
                !fila.containsKey("__error") && ausenciaExplicitaDeDocumento(
                        fila.get(columnaTipo), columnaNumero == null ? null : fila.get(columnaNumero)))) {
            opciones.put("reglaDocumentoAusente", 1);
        }
        String huella = huellaService.calcular(opciones);

        controlRepository.bloquearProcesamiento();
        Optional<Importacion> anterior = importacionRepository.findByHuella(huella);
        if (anterior.isPresent()) {
            return anterior.get().getId();
        }
        Importacion importacion = new Importacion();
        importacion.setNombreArchivo(nombreArchivo);
        importacion.setHuella(huella);
        importacion.setFecha(Instant.now());
        importacion.setUsuario(RegistroAuditable.usuarioActual());
        importacion.setConfiguracion(json(opciones));
        importacionRepository.saveAndFlush(importacion);
        int numeroFila = 2;
        for (Map<String, String> original : filas) {
            FilaImportacion fila = new FilaImportacion();
            fila.setIdImportacion(importacion.getId());
            fila.setNumeroFila(original.containsKey("__fila") ? Integer.parseInt(original.get("__fila")) : numeroFila);
            numeroFila++;
            fila.setOriginales(json(original));
            fila.setNormalizados("{}");
            fila.setEstado("NUEVO");
            fila.setMotivo("Pendiente de procesamiento");
            try {
                if (original.containsKey("__error")) {
                    throw ExcepcionNegocio.invalido(original.get("__error"));
                }
                Map<String, String> valores = new LinkedHashMap<>();
                configuracion
                        .getMapeo()
                        .forEach(
                                (campo, columna) ->
                                        valores.put(
                                                campo, Normalizador.texto(original.get(columna))));
                BeneficiarioDto dto = normalizar(valores, configuracion.getFormatoFecha());
                Set<ConstraintViolation<BeneficiarioDto>> errores = validator.validate(dto);
                if (!errores.isEmpty()) {
                    List<String> mensajes = new ArrayList<>();
                    for (ConstraintViolation<BeneficiarioDto> error : errores) {
                        mensajes.add(error.getPropertyPath() + ": " + error.getMessage());
                    }
                    Collections.sort(mensajes);
                    throw ExcepcionNegocio.invalido(String.join("; ", mensajes));
                }
                fila.setNormalizados(json(dto));
            } catch (ExcepcionNegocio error) {
                fila.setEstado("ERROR");
                fila.setMotivo(
                        error.getMessage()
                                .substring(0, Math.min(error.getMessage().length(), 2000)));
            }
            filaRepository.save(fila);
        }
        auditoriaService.registrar(
                "Importacion",
                importacion.getId(),
                "CARGAR",
                null,
                Map.of("filas", filas.size()),
                "Archivo preparado");
        log.info("Importacion preparada, id={}, filas={}", importacion.getId(), filas.size());
        return importacion.getId();
    }

    private BeneficiarioDto normalizar(Map<String, String> valores, String formatoFecha) {
        BeneficiarioDto dto = new BeneficiarioDto();
        String nombreCompleto = Normalizador.texto(valores.get("nombreCompleto"));
        if (nombreCompleto != null) {
            asignarNombreCompleto(dto, nombreCompleto);
        } else {
            dto.setPrimerNombre(valores.get("primerNombre"));
            dto.setSegundoNombre(valores.get("segundoNombre"));
            dto.setPrimerApellido(valores.get("primerApellido"));
            dto.setSegundoApellido(valores.get("segundoApellido"));
        }
        dto.setTipoDocumento(
                Normalizador.texto(valores.get("tipoDocumento")) == null
                        ? null
                        : Normalizador.clave(valores.get("tipoDocumento")));
        String documentoOriginal = valores.get("numeroDocumento");


        if (ausenciaExplicitaDeDocumento(dto.getTipoDocumento(), documentoOriginal)) {
            dto.setTipoDocumento(null);
            documentoOriginal = null;
        } else if (marcadorSinDocumento(dto.getTipoDocumento())) {
            throw ExcepcionNegocio.invalido("Tipo sin documento contradice el numero informado; requiere revision");
        }
        if (documentoOriginal != null && documentoOriginal.matches("(?i)[0-9]+(?:[.,][0-9]+)?e[+-]?[0-9]+")) {
            throw ExcepcionNegocio.invalido("Documento en notacion cientifica; no se pueden recuperar los digitos originales con seguridad");
        }
        if (documentoOriginal != null && documentoOriginal.matches("[0-9]+[.,][0-9]+")
                && !documentoOriginal.matches("[0-9]{1,3}\\.[0-9]{3}")) {
            throw ExcepcionNegocio.invalido("Documento con separador decimal ambiguo; requiere revision");
        }
        dto.setNumeroDocumento(Normalizador.documento(documentoOriginal));
        if (dto.getTipoDocumento() != null) {
            String tipo = dto.getTipoDocumento().replaceAll("[^A-Z0-9]", "");
            dto.setTipoDocumento(switch (tipo) {
                case "CC", "CEDULA", "CEDULADECIUDADANIA" -> "CC";
                case "CE", "CEDULADEEXTRANJERIA" -> "CE";
                case "TI", "TARJETADEIDENTIDAD" -> "TI";
                case "RC", "REGISTROCIVIL" -> "RC";
                default -> dto.getTipoDocumento();
            });
        }
        dto.setCelular(valores.get("celular"));
        dto.setMunicipio(valores.get("municipio"));
        dto.setDireccion(valores.get("direccion"));
        dto.setGrupoPoblacional(valores.get("grupoPoblacional"));
        dto.setGenero(valores.get("genero"));
        dto.setObservaciones(valores.get("observaciones"));
        if ((dto.getTipoDocumento() == null) != (dto.getNumeroDocumento() == null)) {
            throw ExcepcionNegocio.invalido(
                    "Informe tipo y numero de documento juntos o deje ambos vacios");
        }
        if (dto.getNumeroDocumento() != null
                && (!Normalizador.documentoValido(dto.getNumeroDocumento()))) {
            throw ExcepcionNegocio.invalido(
                    "Documento invalido; no utilice ceros ni textos como sin documento");
        }
        String fecha = valores.get("fechaNacimiento");
        if (fecha != null) {
            try {
                dto.setFechaNacimiento(com.proyecto.util.FechaImportacion.interpretar(fecha, formatoFecha));
            } catch (Exception error) {
                throw ExcepcionNegocio.invalido(
                        "Fecha de nacimiento invalida o ambigua; seleccione el orden de fecha en la importacion");
            }
        }
        return dto;
    }

    private static boolean marcadorSinDocumento(String valor) {
        String clave = Normalizador.clave(valor).replaceAll("[^A-Z0-9]", "");
        return Set.of("SINDOCUMENTO", "SINCEDULA", "SINIDENTIFICACION",
                "NOTIENEDOCUMENTO", "NODOCUMENTO", "SD").contains(clave);
    }

    private static boolean ausenciaExplicitaDeDocumento(String tipo, String numero) {
        return marcadorSinDocumento(tipo)
                && (Normalizador.texto(numero) == null || marcadorSinDocumento(numero));
    }

    private void asignarNombreCompleto(BeneficiarioDto dto, String nombre) {
        String[] partes = nombre.trim().replaceAll("\\s+", " ").split(" ");
        if (partes.length < 2) {
            throw ExcepcionNegocio.invalido(
                    "nombreCompleto debe contener al menos un nombre y un apellido");
        }
        dto.setPrimerNombre(partes[0]);
        if (partes.length == 2) {
            dto.setPrimerApellido(partes[1]);
            return;
        }
        if (partes.length == 3) {
            dto.setSegundoNombre(partes[1]);
            dto.setPrimerApellido(partes[2]);
            return;
        }
        dto.setSegundoNombre(String.join(" ", Arrays.copyOfRange(partes, 1, partes.length - 2)));
        dto.setPrimerApellido(partes[partes.length - 2]);
        dto.setSegundoApellido(partes[partes.length - 1]);
    }

    private String json(Object valor) {
        try {
            return mapper.writeValueAsString(valor);
        } catch (Exception error) {
            throw new IllegalStateException("No fue posible conservar la fila original");
        }
    }
}
