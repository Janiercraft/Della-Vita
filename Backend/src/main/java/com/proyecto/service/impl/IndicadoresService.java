package com.proyecto.service.impl;

import java.text.Normalizer;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class IndicadoresService {
    private final JdbcTemplate jdbc;
    private static final String PERSONAS = " from beneficiario b where b.activo=true and b.id_beneficiario_principal is null";
    private static final String VINCULOS = " from participacion p join programa pr on pr.id=p.id_programa join beneficiario b on b.id=p.id_beneficiario where p.activo=true and pr.activo=true and b.activo=true and b.id_beneficiario_principal is null and p.estado_participacion in ('INSCRITO','EN_PROCESO')";
    private static final String ATENCIONES = " from atencion a where a.activo=true";
    private static final String SEGUIMIENTOS = " from seguimiento s where s.activo=true";

    private long total(String consulta) {
        return Objects.requireNonNull(jdbc.queryForObject("select count(*)"+consulta, Long.class));
    }

    private String normal(String value) {
        return Normalizer.normalize(Objects.toString(value,""),Normalizer.Form.NFD)
                .replaceAll("\\p{M}+","").trim().toLowerCase(Locale.ROOT);
    }

    private Map<String,Long> agrupar(String columna,String origen,java.util.function.Function<String,String> clasificar) {
        Map<String,Long> salida=new LinkedHashMap<>();
        jdbc.query("select "+columna+",count(*)"+origen+" group by "+columna,
                (org.springframework.jdbc.core.RowCallbackHandler) rs -> {salida.merge(clasificar.apply(rs.getString(1)),rs.getLong(2),Long::sum);});
        return salida;
    }

    private String municipio(String v) {
        return switch(normal(v)) {
            case "apartado" -> "Apartadó";
            case "turbo" -> "Turbo";
            case "necocli" -> "Necoclí";
            case "" -> "Sin registrar";
            default -> "Otro municipio";
        };
    }

    private String grupo(String v) {
        return switch(normal(v)) {
            case "comunidad local","comunidad de acogida / local","comunidad de acogida" -> "Comunidad local o de acogida";
            case "persona migrante / refugiada","poblacion migrante y refugiada","migrante","refugiada","refugiado" -> "Personas migrantes o refugiadas";
            case "victima del conflicto armado","victima del conflicto" -> "Víctimas del conflicto armado";
            case "poblacion desplazada","desplazado","desplazada" -> "Personas desplazadas";
            case "retornado(a)","poblacion en retorno" -> "Personas en retorno";
            case "" -> "Sin registrar";
            default -> "Otro grupo";
        };
    }

    private String linea(String v) {
        return switch(normal(v)) {
            case "humanitarian","asistencia humanitaria","asistencia humanitaria y proteccion","r1","1","linea-1" -> "humanitarian";
            case "health","salud","salud y bienestar","r2","2","linea-2" -> "health";
            case "economic","integracion socioeconomica","integracion socioeconomica y cohesion social","r3","3","linea-3" -> "economic";
            default -> "other";
        };
    }

    public Map<String,Object> calcular() {
        Map<String,Object> datos=new LinkedHashMap<>();
        long personas=total(PERSONAS), discapacidad=total(PERSONAS+" and b.tiene_discapacidad=true");
        datos.put("beneficiariosUnicos",personas);
        datos.put("vinculacionesActivas",total(VINCULOS));
        datos.put("atencionesActivas",total(ATENCIONES));
        datos.put("seguimientosActivos",total(SEGUIMIENTOS));
        datos.put("seguimientosPendientes",total(SEGUIMIENTOS+" and s.estado_seguimiento='PENDIENTE'"));
        datos.put("familiaresUnicos",Objects.requireNonNull(jdbc.queryForObject("select count(distinct b.id) from integrante_familia i join familia f on f.id=i.id_familia join beneficiario b on b.id=i.id_beneficiario where i.activo=true and f.activo=true and b.activo=true and b.id_beneficiario_principal is null",Long.class)));
        datos.put("sinDocumento",total(PERSONAS+" and (b.numero_documento is null or trim(b.numero_documento)='')"));
        datos.put("conDiscapacidad",discapacidad);
        datos.put("municipios",agrupar("b.municipio",PERSONAS,this::municipio));
        datos.put("gruposPoblacionales",agrupar("b.grupo_poblacional",PERSONAS,this::grupo));
        datos.put("lineasIntervencion",agrupar("coalesce(nullif(trim(pr.codigo_linea),''),pr.linea_intervencion)",VINCULOS,this::linea));
        datos.put("participacionesPorPrograma",agrupar("pr.nombre",VINCULOS,v -> Objects.toString(v,"Sin nombre")));
        datos.put("tiposAtencion",agrupar("a.tipo_atencion",ATENCIONES,v -> {
            String n=normal(v);
            if(n.matches("^1\\.[0-9].*")) return "Asistencia humanitaria y protección";
            if(n.matches("^2\\.[0-9].*")) return "Salud y bienestar";
            if(n.contains("formacion")||n.contains("empleabilidad")) return "Integración socioeconómica";
            return "Otras atenciones";
        }));
        Map<String,Long> semaforo=new LinkedHashMap<>();
        semaforo.put("urgentCount",total(SEGUIMIENTOS+" and s.estado_seguimiento<>'FINALIZADO' and (s.estado_seguimiento='PENDIENTE' or s.fecha_proximo_seguimiento<current_date)"));
        semaforo.put("upcomingCount",total(SEGUIMIENTOS+" and s.estado_seguimiento not in ('PENDIENTE','FINALIZADO') and s.fecha_proximo_seguimiento between current_date and current_date+7"));
        semaforo.put("onTrackCount",total(SEGUIMIENTOS+" and (s.estado_seguimiento='FINALIZADO' or (s.estado_seguimiento not in ('PENDIENTE','FINALIZADO') and s.fecha_proximo_seguimiento>current_date+7))"));
        semaforo.put("noDateCount",total(SEGUIMIENTOS+" and s.estado_seguimiento not in ('PENDIENTE','FINALIZADO') and s.fecha_proximo_seguimiento is null"));
        datos.put("semaforo",semaforo);
        return datos;
    }
}
