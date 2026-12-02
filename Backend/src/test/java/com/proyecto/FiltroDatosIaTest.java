package com.proyecto;

import com.proyecto.exception.ExcepcionNegocio;
import com.proyecto.model.*;
import com.proyecto.repository.*;
import com.proyecto.service.impl.FiltroDatosIaServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class FiltroDatosIaTest {
    private final BeneficiarioRepository beneficiarios = mock(BeneficiarioRepository.class);
    private final ProgramaRepository programas = mock(ProgramaRepository.class);
    private final ParticipacionRepository participaciones = mock(ParticipacionRepository.class);
    private final AtencionRepository atenciones = mock(AtencionRepository.class);
    private final SeguimientoRepository seguimientos = mock(SeguimientoRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final FiltroDatosIaServiceImpl filtro = new FiltroDatosIaServiceImpl(beneficiarios, programas, participaciones, atenciones, seguimientos, usuarios);
    private final LocalDate hoy = LocalDate.now();

    private Beneficiario persona(long id, String nombre, String municipio) {
        var b = Beneficiario.builder().primerNombre(nombre).primerApellido("Prueba")
                .municipio(municipio).numeroDocumento("1234567890").celular("3001234567")
                .direccion("Direccion reservada").fechaNacimiento(hoy.minusYears(30)).build();
        b.setId(id);
        when(beneficiarios.findById(id)).thenReturn(Optional.of(b));
        return b;
    }

    private Participacion participacion(long id, long persona, String estado, boolean activo) {
        var p = Participacion.builder().idBeneficiario(persona).idPrograma(100L)
                .estadoParticipacion(estado).periodo("QA").fechaIngreso(hoy).build();
        p.setId(id);
        p.setActivo(activo);
        when(participaciones.findById(id)).thenReturn(Optional.of(p));
        return p;
    }

    private Atencion atencion(long id, String estado) {
        var a = Atencion.builder().idParticipacion(id).fechaAtencion(hoy)
                .tipoAtencion("Orientacion").estadoValidacionAyuda(estado)
                .observaciones("Nota reservada").build();
        a.setUsuarioCreacion("operador-qa");
        return a;
    }

    private Seguimiento seguimiento(long id) {
        var s = Seguimiento.builder().idParticipacion(id).fechaSeguimiento(hoy)
                .fechaProximoSeguimiento(hoy.plusDays(2)).estadoSeguimiento("PENDIENTE")
                .observaciones("Nota privada").build();
        s.setUsuarioCreacion("operador-qa");
        return s;
    }

    @Test void agregadoNoConsultaIdentidadesIndividuales() {
        when(beneficiarios.contarBeneficiariosPorMunicipio()).thenReturn(List.of(new Object[]{"Turbo", 2L}, new Object[]{null, 1L}));
        when(beneficiarios.count()).thenReturn(3L);
        when(seguimientos.countByEstadoSeguimientoIgnoreCaseAndActivoTrue("PENDIENTE")).thenReturn(1L);
        var r = filtro.prepararResumenSeguro();
        assertThat(r.getBeneficiariosRegistrados()).isEqualTo(3);
        assertThat(r.getBeneficiariosPorMunicipio()).containsEntry("Turbo", 2L).containsEntry("SIN MUNICIPIO", 1L);
        assertThat(r.getSeguimientosPendientes()).isEqualTo(1);
        verify(beneficiarios, never()).findById(anyLong());
    }

    @Test void contextoIndividualEnmascaraIdentificadoresYExcluyeCamposNoAutorizados() {
        persona(1L,"Titular","Turbo");
        var inscrita = participacion(10L,1L,"INSCRITO",true);
        var rechazada = participacion(11L,1L,"RECHAZADO",true);
        var inactiva = participacion(12L,1L,"INSCRITO",false);
        when(participaciones.findByIdBeneficiario(eq(1L),any(Pageable.class))).thenReturn(new PageImpl<>(List.of(inscrita,rechazada,inactiva)));
        when(programas.findById(100L)).thenReturn(Optional.of(Programa.builder().nombre("Programa QA").build()));
        when(atenciones.findByIdParticipacion(eq(10L),any(Pageable.class))).thenReturn(new PageImpl<>(List.of(atencion(10L,"VALIDADA"),atencion(10L,"PENDIENTE"))));
        when(atenciones.findByIdParticipacion(eq(11L),any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        when(atenciones.findByIdParticipacion(eq(12L),any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        when(seguimientos.findByIdParticipacion(eq(10L),any(Pageable.class))).thenReturn(new PageImpl<>(List.of(seguimiento(10L))));
        when(seguimientos.findByIdParticipacion(eq(11L),any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        when(seguimientos.findByIdParticipacion(eq(12L),any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        var admin = filtro.prepararBeneficiarioAdmin(1L);
        assertThat(admin.getDocumentoEnmascarado()).isEqualTo("XXXXXX7890");
        assertThat(admin.getCelularEnmascarado()).isEqualTo("XXXXXX4567");
        assertThat(admin.getEdad()).isEqualTo(30);
        assertThat(admin.getProgramas()).containsExactly("Programa QA");
        assertThat(admin.getAtenciones()).hasSize(2);
        clearInvocations(atenciones,seguimientos);
        var user = filtro.prepararBeneficiarioUsuario(1L);
        assertThat(user.getAtencionesRecibidas()).hasSize(1).allSatisfy(a -> assertThat(a).doesNotContain("Nota reservada","operador-qa","1234567890"));
        assertThat(user.getSeguimientos()).hasSize(1).allSatisfy(s -> assertThat(s).doesNotContain("Nota privada","operador-qa"));
        verify(atenciones,never()).findByIdParticipacion(eq(11L),any(Pageable.class));
        verify(atenciones,never()).findByIdParticipacion(eq(12L),any(Pageable.class));
    }

    @Test void funcionarioNoRecibeRegistrosDeOtroMunicipio() {
        persona(1L,"Permitido","Turbo");
        persona(2L,"Excluido","Apartado");
        participacion(10L,1L,"INSCRITO",true);
        participacion(20L,2L,"INSCRITO",true);
        var op=Usuario.builder().nombreUsuario("operador-qa").nombreCompleto("Funcionario QA").rol("OPERADOR").municipioAsignado("Turbo").build();
        when(usuarios.findByNombreUsuario("operador-qa")).thenReturn(Optional.of(op));
        when(programas.findById(100L)).thenReturn(Optional.of(Programa.builder().nombre("Programa QA").build()));
        when(atenciones.findByUsuarioCreacion(eq("operador-qa"),any(Pageable.class))).thenReturn(new PageImpl<>(List.of(atencion(10L,"VALIDADA"),atencion(20L,"VALIDADA"))));
        when(seguimientos.findByUsuarioCreacion(eq("operador-qa"),any(Pageable.class))).thenReturn(new PageImpl<>(List.of(seguimiento(10L),seguimiento(20L))));
        var ctx=filtro.prepararFuncionario("operador-qa");
        assertThat(ctx.getTotalAtenciones()).isEqualTo(1);
        assertThat(ctx.getTotalSeguimientos()).isEqualTo(1);
        assertThat(ctx.getAtencionesHoy()).isEqualTo(1);
        assertThat(ctx.getSeguimientosSemana()).isEqualTo(1);
        assertThat(ctx.getAtencionesRealizadas()).allSatisfy(a->assertThat(a).contains("Permitido","XXXXXX7890").doesNotContain("Excluido","1234567890"));
        assertThat(ctx.getSeguimientosRealizados()).allSatisfy(s->assertThat(s).contains("Permitido").doesNotContain("Excluido"));
        assertThatThrownBy(()->filtro.prepararFuncionario("desconocido")).isInstanceOf(ExcepcionNegocio.class);
    }
}
