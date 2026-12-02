package com.proyecto.service.impl;

import com.proyecto.dto.*;
import com.proyecto.exception.ExcepcionNegocio;
import com.proyecto.model.*;
import com.proyecto.repository.*;
import com.proyecto.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventoServiceImpl implements EventoService {
    private final EventoRepository eventoRepository;
    private final InscripcionEventoRepository inscripcionRepository;
    private final ProgramaRepository programaRepository;
    private final BeneficiarioRepository beneficiarioRepository;
    private final ParticipacionRepository participacionRepository;
    private final ParticipacionService participacionService;
    private final ControlAccesoService controlAcceso;
    private final AuditoriaService auditoriaService;
    private final CambiosParticipacionService cambiosParticipacion;

    @Override
    @Transactional
    public EventoDto crear(EventoDto dto) {
        validarEvento(dto);
        Evento e = new Evento();
        copiar(dto, e);
        return toDto(eventoRepository.saveAndFlush(e));
    }

    @Override
    @Transactional
    public EventoDto editar(Long id, EventoDto dto) {
        validarEvento(dto);
        Evento e = eventoRepository.findById(id).orElseThrow(() -> ExcepcionNegocio.noEncontrado("Evento"));
        if (dto.getVersion() == null || !Objects.equals(dto.getVersion(), e.getVersion())) {
            throw ExcepcionNegocio.conflicto("El evento fue modificado por otro usuario; consulte nuevamente");
        }
        copiar(dto, e);
        if (dto.getActivo() != null) e.setActivo(dto.getActivo());
        return toDto(eventoRepository.saveAndFlush(e));
    }

    @Override
    public List<EventoDto> listar(Long idPrograma, Boolean soloActivos) {
        List<Evento> eventos;
        if (idPrograma != null) eventos = Boolean.TRUE.equals(soloActivos)
                ? eventoRepository.findByIdProgramaAndActivoTrueOrderByFechaInicioAsc(idPrograma)
                : eventoRepository.findByIdProgramaOrderByFechaInicioAsc(idPrograma);
        else if (Boolean.TRUE.equals(soloActivos)) eventos = eventoRepository.findByActivoTrueOrderByFechaInicioAsc();
        else eventos = eventoRepository.findAll().stream().sorted(Comparator.comparing(Evento::getFechaInicio)).toList();
        return eventos.stream().map(this::toDto).toList();
    }

    @Override
    @Transactional
    public PostulacionProgramaDto postularme(Long idPrograma) {
        Usuario usuario = beneficiarioActual();
        Long idBeneficiario = usuario.getIdBeneficiario();
        bloquearBeneficiario(idBeneficiario);
        ParticipacionDto participacion = asegurarParticipacionPrograma(idBeneficiario, idPrograma);

        return PostulacionProgramaDto.builder().participacion(participacion)
                .eventosVinculados(List.of()).cantidadEventosVinculados(0).build();
    }

    @Override
    @Transactional
    public ParticipacionDto decidirPostulacion(Long id, DecisionPostulacionDto decision) {
        Usuario usuario = controlAcceso.usuarioActual();
        if (!Set.of("ADMIN", "OPERADOR").contains(usuario.getRol()))
            throw new ExcepcionNegocio(HttpStatus.FORBIDDEN, "Decision reservada al equipo tecnico");
        Participacion inicial = participacionRepository.findById(id)
                .orElseThrow(() -> ExcepcionNegocio.noEncontrado("Participacion"));
        controlAcceso.validarBeneficiario(inicial.getIdBeneficiario());
        bloquearBeneficiario(inicial.getIdBeneficiario());
        Participacion p = participacionRepository.findById(id).orElseThrow();
        if (!Objects.equals(p.getVersion(), decision.getVersion()) || !Boolean.TRUE.equals(p.getActivo())
                || !"POSTULADO".equals(p.getEstadoParticipacion()))
            throw ExcepcionNegocio.conflicto("La solicitud ya fue modificada o resuelta; actualice los datos");
        ParticipacionDto anterior = convertirParticipacion(p);
        boolean aceptar = "ACEPTAR".equals(decision.getAccion());
        if (aceptar) {
            Beneficiario ben = beneficiarioRepository.findById(p.getIdBeneficiario()).orElseThrow();
            if (controlAcceso.esOperador() && !"OTORGADO".equals(ben.getEstadoConsentimiento()))
                throw ExcepcionNegocio.conflicto("El funcionario requiere consentimiento informado OTORGADO");
            Programa programa = programaRepository.findById(p.getIdPrograma()).orElseThrow();
            if (!Boolean.TRUE.equals(programa.getActivo())) throw ExcepcionNegocio.conflicto("Programa inactivo");
            p.setEstadoParticipacion("INSCRITO");
            if (!participacionRepository.existsByIdBeneficiarioAndVinculacionPrincipalTrue(p.getIdBeneficiario()))
                p.setVinculacionPrincipal(true);
        } else {
            p.setEstadoParticipacion("RECHAZADO");
        }
        participacionRepository.saveAndFlush(p);
        ParticipacionDto resultado = convertirParticipacion(p);
        auditoriaService.registrar("Participacion", id, aceptar ? "ACEPTAR_POSTULACION" : "RECHAZAR_POSTULACION",
                anterior, resultado, decision.getMotivo());
        if (aceptar) {
            for (Evento evento : eventoRepository.findByIdProgramaAndActivoTrueAndFechaFinGreaterThanEqualOrderByFechaInicioAsc(p.getIdPrograma(), LocalDateTime.now())) {
                try { inscribirEnEvento(evento, p.getIdBeneficiario()); }
                catch (ExcepcionNegocio ex) { if (ex.getEstado() != HttpStatus.CONFLICT) throw ex; }
            }
        }
        cambiosParticipacion.notificarTrasCommit(p.getIdBeneficiario());
        return resultado;
    }

    @Override
    @Transactional
    public ParticipacionDto cancelarMiParticipacion(Long idParticipacion) {
        Usuario usuario = beneficiarioActual();
        bloquearBeneficiario(usuario.getIdBeneficiario());
        Participacion p = participacionRepository.findById(idParticipacion)
                .filter(registro -> Objects.equals(registro.getIdBeneficiario(), usuario.getIdBeneficiario()))
                .orElseThrow(() -> ExcepcionNegocio.noEncontrado("Participacion propia"));
        if (!Boolean.TRUE.equals(p.getActivo())) {
            throw ExcepcionNegocio.conflicto("La participacion fue desactivada por el equipo administrativo");
        }
        if (p.isVinculacionPrincipal()) throw ExcepcionNegocio.conflicto("La vinculacion principal solo puede ser modificada por el equipo tecnico");
        if (!"POSTULADO".equals(p.getEstadoParticipacion())) {
            throw ExcepcionNegocio.conflicto("Solo se puede cancelar una postulacion pendiente de decision");
        }
        ParticipacionDto anterior = convertirParticipacion(p);

        p.setEstadoParticipacion("RETIRADO");
        participacionRepository.saveAndFlush(p);
        ParticipacionDto resultado = convertirParticipacion(p);
        auditoriaService.registrar("Participacion", p.getId(), "CANCELAR_POSTULACION", anterior, resultado,
                "Cancelacion de solicitud pendiente desde el portal del beneficiario");
        cambiosParticipacion.notificarTrasCommit(p.getIdBeneficiario());
        return resultado;
    }

    private void bloquearBeneficiario(Long idBeneficiario) {
        Beneficiario registro = beneficiarioRepository.bloquearParaUnificar(List.of(idBeneficiario))
                .stream().findFirst().orElseThrow(() -> ExcepcionNegocio.noEncontrado("Beneficiario"));
        if (!Boolean.TRUE.equals(registro.getActivo())) throw ExcepcionNegocio.conflicto("Beneficiario esta inactivo");
        if (!"APROBADO".equals(registro.getEstadoRevisionDuplicidad())) {
            throw ExcepcionNegocio.conflicto("El beneficiario esta en revision por duplicidad");
        }
    }

    @Override
    @Transactional
    public InscripcionEventoDto postularmeEvento(Long idEvento) {
        Usuario usuario = beneficiarioActual();
        Evento evento = eventoRepository.findById(idEvento)
                .orElseThrow(() -> ExcepcionNegocio.noEncontrado("Evento"));
        if (!Boolean.TRUE.equals(evento.getActivo())) {
            throw ExcepcionNegocio.conflicto("El evento esta inactivo");
        }
        if (evento.getFechaFin() != null && evento.getFechaFin().isBefore(LocalDateTime.now())) {
            throw ExcepcionNegocio.conflicto("El evento ya finalizo");
        }

        bloquearBeneficiario(usuario.getIdBeneficiario());

        boolean aprobado = participacionRepository.findByIdBeneficiarioAndActivoTrueOrderByFechaIngresoDesc(usuario.getIdBeneficiario())
                .stream().anyMatch(p -> Objects.equals(p.getIdPrograma(), evento.getIdPrograma())
                        && Set.of("INSCRITO", "EN_PROCESO").contains(p.getEstadoParticipacion()));
        if (!aprobado) throw ExcepcionNegocio.conflicto("Primero debe contar con una inscripcion aprobada al programa del evento");
        return inscribirEnEvento(evento, usuario.getIdBeneficiario());
    }

    @Override
    @Transactional
    public InscripcionEventoDto cancelarMiInscripcionEvento(Long idEvento) {
        Usuario usuario = beneficiarioActual();
        Evento evento = eventoRepository.findById(idEvento)
                .orElseThrow(() -> ExcepcionNegocio.noEncontrado("Evento"));
        InscripcionEvento inscripcion = inscripcionRepository
                .findByIdEventoAndIdBeneficiario(idEvento, usuario.getIdBeneficiario())
                .orElseThrow(() -> ExcepcionNegocio.noEncontrado("Inscripcion al evento"));

        inscripcion.setActivo(false);
        inscripcion.setEstado("CANCELADO");
        return toInscripcionDto(inscripcionRepository.saveAndFlush(inscripcion), evento);
    }

    @Override
    public List<ParticipacionDto> misParticipaciones() {
        Usuario usuario = controlAcceso.usuarioActual();
        if (!"CONSULTA".equals(usuario.getRol()) || usuario.getIdBeneficiario() == null) {
            throw new ExcepcionNegocio(HttpStatus.FORBIDDEN, "Esta operacion es exclusiva del portal del beneficiario");
        }
        return participacionRepository.findByIdBeneficiarioAndActivoTrueOrderByFechaIngresoDesc(usuario.getIdBeneficiario())
                .stream().filter(p -> p.isVinculacionPrincipal() || !"RETIRADO".equals(p.getEstadoParticipacion())).map(this::convertirParticipacion).toList();
    }

    @Override
    public List<InscripcionEventoDto> misEventos() {
        Usuario usuario = controlAcceso.usuarioActual();
        if (!"CONSULTA".equals(usuario.getRol()) || usuario.getIdBeneficiario() == null) {
            throw new ExcepcionNegocio(HttpStatus.FORBIDDEN, "Esta operacion es exclusiva del portal del beneficiario");
        }
        return inscripcionRepository.findByIdBeneficiarioAndActivoTrueOrderByFechaInscripcionDesc(usuario.getIdBeneficiario())
                .stream().map(i -> eventoRepository.findById(i.getIdEvento()).map(e -> toInscripcionDto(i,e)).orElse(null))
                .filter(Objects::nonNull).toList();
    }

    private Usuario beneficiarioActual() {
        Usuario usuario = controlAcceso.usuarioActual();
        if (!"CONSULTA".equals(usuario.getRol()) || usuario.getIdBeneficiario() == null) {
            throw new ExcepcionNegocio(HttpStatus.FORBIDDEN, "Esta operacion es exclusiva del portal del beneficiario");
        }
        Beneficiario beneficiario = beneficiarioRepository.findById(usuario.getIdBeneficiario())
                .orElseThrow(() -> ExcepcionNegocio.noEncontrado("Beneficiario"));
        if (!Boolean.TRUE.equals(beneficiario.getActivo())) {
            throw ExcepcionNegocio.conflicto("Beneficiario esta inactivo");
        }
        return usuario;
    }

    private ParticipacionDto asegurarParticipacionPrograma(Long idBeneficiario, Long idPrograma) {
        Programa programa = programaRepository.findById(idPrograma)
                .orElseThrow(() -> ExcepcionNegocio.noEncontrado("Programa"));
        if (!Boolean.TRUE.equals(programa.getActivo())) {
            throw ExcepcionNegocio.conflicto("Programa esta inactivo");
        }
        var principal = participacionRepository.findByIdBeneficiarioAndIdProgramaAndVinculacionPrincipalTrue(idBeneficiario, idPrograma);
        if (principal.isPresent()) {
            Participacion p = principal.get();
            if (Boolean.TRUE.equals(p.getActivo()) && Set.of("INSCRITO", "EN_PROCESO").contains(p.getEstadoParticipacion())) return convertirParticipacion(p);
            throw ExcepcionNegocio.conflicto("La vinculacion principal requiere gestion del equipo tecnico");
        }
        String periodo = String.valueOf(LocalDate.now().getYear());
        var existente = participacionRepository.findByIdBeneficiarioAndIdProgramaAndPeriodo(idBeneficiario, idPrograma, periodo);
        if (existente.isPresent()) {
            Participacion p = existente.get();
            if (!Boolean.TRUE.equals(p.getActivo())) {
                throw ExcepcionNegocio.conflicto("La participacion fue desactivada por el equipo administrativo");
            }
            if (Set.of("RETIRADO", "RECHAZADO").contains(p.getEstadoParticipacion())) {
                ParticipacionDto anterior = convertirParticipacion(p);
                p.setEstadoParticipacion("POSTULADO");
                participacionRepository.saveAndFlush(p);
                ParticipacionDto resultado = convertirParticipacion(p);
                auditoriaService.registrar("Participacion", p.getId(), "REPOSTULAR", anterior, resultado,
                        "Nueva postulacion del beneficiario desde el portal");
                cambiosParticipacion.notificarTrasCommit(p.getIdBeneficiario());
                return resultado;
            }
            if (!Set.of("INSCRITO", "EN_PROCESO", "POSTULADO").contains(p.getEstadoParticipacion())) {
                throw ExcepcionNegocio.conflicto("La participacion ya fue finalizada; consulte al equipo administrativo");
            }
            return convertirParticipacion(p);
        }
        return participacionService.guardar(ParticipacionDto.builder()
                .idBeneficiario(idBeneficiario).idPrograma(idPrograma).periodo(periodo)
                .fechaIngreso(LocalDate.now()).estadoParticipacion("POSTULADO")
                .observaciones("Postulacion realizada por el beneficiario desde el portal de autogestion")
                .build());
    }

    private InscripcionEventoDto inscribirEnEvento(Evento evento, Long idBeneficiario) {
        Optional<InscripcionEvento> existente =
                inscripcionRepository.findByIdEventoAndIdBeneficiario(evento.getId(), idBeneficiario);
        if (existente.isPresent() && Boolean.TRUE.equals(existente.get().getActivo())) {
            return toInscripcionDto(existente.get(), evento);
        }
        if (evento.getCupo() != null
                && inscripcionRepository.countByIdEventoAndActivoTrue(evento.getId()) >= evento.getCupo()) {
            throw ExcepcionNegocio.conflicto("El evento no tiene cupos disponibles");
        }

        InscripcionEvento inscripcion = existente.orElseGet(() -> InscripcionEvento.builder()
                .idEvento(evento.getId())
                .idBeneficiario(idBeneficiario)
                .build());
        inscripcion.setActivo(true);
        inscripcion.setEstado("INSCRITO");
        inscripcion.setFechaInscripcion(LocalDateTime.now());
        return toInscripcionDto(inscripcionRepository.saveAndFlush(inscripcion), evento);
    }

    private void validarEvento(EventoDto dto) {
        Programa p = programaRepository.findById(dto.getIdPrograma()).orElseThrow(() -> ExcepcionNegocio.noEncontrado("Programa"));
        if (!Boolean.TRUE.equals(p.getActivo())) throw ExcepcionNegocio.conflicto("Programa esta inactivo");
        if (dto.getFechaFin().isBefore(dto.getFechaInicio())) throw ExcepcionNegocio.invalido("La fecha de fin no puede ser anterior a la fecha de inicio");
    }
    private void copiar(EventoDto dto, Evento e) {
        e.setIdPrograma(dto.getIdPrograma()); e.setNombre(dto.getNombre().trim()); e.setDescripcion(dto.getDescripcion());
        e.setFechaInicio(dto.getFechaInicio()); e.setFechaFin(dto.getFechaFin()); e.setLugar(dto.getLugar().trim()); e.setCupo(dto.getCupo());
    }
    private EventoDto toDto(Evento e) {
        return EventoDto.builder().id(e.getId()).version(e.getVersion()).activo(e.getActivo()).dtCreacion(e.getDtCreacion()).dtActualizacion(e.getDtActualizacion())
                .idPrograma(e.getIdPrograma()).nombre(e.getNombre()).descripcion(e.getDescripcion()).fechaInicio(e.getFechaInicio()).fechaFin(e.getFechaFin())
                .lugar(e.getLugar()).cupo(e.getCupo()).inscritos(inscripcionRepository.countByIdEventoAndActivoTrue(e.getId())).build();
    }
    private InscripcionEventoDto toInscripcionDto(InscripcionEvento i, Evento e) {
        return InscripcionEventoDto.builder().id(i.getId()).idEvento(e.getId()).idBeneficiario(i.getIdBeneficiario()).nombreEvento(e.getNombre())
                .fechaInicio(e.getFechaInicio()).lugar(e.getLugar()).fechaInscripcion(i.getFechaInscripcion()).estado(i.getEstado()).build();
    }
    private ParticipacionDto convertirParticipacion(Participacion p) {
        return ParticipacionDto.builder().id(p.getId()).version(p.getVersion()).activo(p.getActivo()).dtCreacion(p.getDtCreacion()).dtActualizacion(p.getDtActualizacion())
                .usuarioCreacion(p.getUsuarioCreacion()).usuarioActualizacion(p.getUsuarioActualizacion()).idBeneficiario(p.getIdBeneficiario()).idPrograma(p.getIdPrograma())
                .periodo(p.getPeriodo()).fechaIngreso(p.getFechaIngreso()).estadoParticipacion(p.getEstadoParticipacion()).vinculacionPrincipal(p.isVinculacionPrincipal()).observaciones(p.getObservaciones()).build();
    }
}
