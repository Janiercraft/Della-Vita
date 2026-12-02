package com.proyecto;

import com.proyecto.dto.*;
import com.proyecto.model.Beneficiario;
import com.proyecto.model.Usuario;
import com.proyecto.repository.*;
import com.proyecto.service.*;
import com.proyecto.service.impl.*;
import com.proyecto.exception.ExcepcionNegocio;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDate;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class DecisionesRiesgoTest {
    final BeneficiarioRepository repo=mock(BeneficiarioRepository.class);
    final BeneficiarioService personas=mock(BeneficiarioService.class);
    final UnificacionService unificar=mock(UnificacionService.class);
    final AuditoriaService auditoria=mock(AuditoriaService.class);
    final DuplicidadServiceImpl duplicidad=new DuplicidadServiceImpl(repo,personas,unificar,auditoria);
    final FiltroDatosIaService filtro=mock(FiltroDatosIaService.class);
    final IaGenerativaService ia=mock(IaGenerativaService.class);
    final UsuarioRepository usuarios=mock(UsuarioRepository.class);
    final AsistenteIaServiceImpl asistente=new AsistenteIaServiceImpl(ia,filtro,repo,usuarios,auditoria);

    Beneficiario persona(long id,String nombre) {
        var b=Beneficiario.builder().nombreNormalizado(nombre).fechaNacimiento(LocalDate.of(1990,1,1))
            .estadoRevisionDuplicidad("EN_REVISION_DUPLICIDAD").build();
        b.setId(id);b.setVersion(0L);
        when(repo.findById(id)).thenReturn(Optional.of(b));
        return b;
    }
    DecisionDuplicidadDto decision(String accion) {
        return DecisionDuplicidadDto.builder().version(0L).accion(accion).motivo("QA").build();
    }
    void rol(String nombre,String rol) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(nombre,null,List.of(new SimpleGrantedAuthority("ROLE_"+rol))));
    }
    @AfterEach void limpiar(){SecurityContextHolder.clearContext();}

    @Test void accionDesconocidaNoMutaNiFusiona(){
        var b=persona(1L,"qa");
        var d=decision("DESCONOCIDA");d.setIdDestino(2L);d.setVersionDestino(0L);
        assertThatThrownBy(()->duplicidad.resolver(1L,d)).isInstanceOf(ExcepcionNegocio.class);
        assertThat(b.getEstadoRevisionDuplicidad()).isEqualTo("EN_REVISION_DUPLICIDAD");
        verify(repo,never()).saveAndFlush(any());verifyNoInteractions(unificar,auditoria);
    }
    @Test void versionObsoletaYEstadoIncorrectoNoMutan(){
        var b=persona(1L,"qa");
        var d=decision("ACEPTAR");d.setVersion(3L);
        assertThatThrownBy(()->duplicidad.resolver(1L,d)).isInstanceOf(ExcepcionNegocio.class);
        b.setEstadoRevisionDuplicidad("APROBADO");
        assertThatThrownBy(()->duplicidad.resolver(1L,decision("DESCARTAR"))).isInstanceOf(ExcepcionNegocio.class);
        verify(repo,never()).saveAndFlush(any());verifyNoInteractions(unificar,auditoria);
    }
    @Test void aceptarYDescartarConAuditoria(){
        var a=persona(1L,"a");var b=persona(2L,"b");
        duplicidad.resolver(1L,decision("ACEPTAR"));
        duplicidad.resolver(2L,decision("DESCARTAR"));
        assertThat(a.getEstadoRevisionDuplicidad()).isEqualTo("APROBADO");
        assertThat(b.getEstadoRevisionDuplicidad()).isEqualTo("DESCARTADO");
        assertThat(b.getActivo()).isFalse();
        verify(auditoria).registrar("Beneficiario",1L,"APROBAR_DUPLICIDAD","EN_REVISION_DUPLICIDAD","APROBADO","QA");
        verify(auditoria).registrar("Beneficiario",2L,"DESCARTAR_DUPLICIDAD","EN_REVISION_DUPLICIDAD","DESCARTADO","QA");
    }
    @Test void candidatosExcluyenPropiaIdentidad(){
        var a=persona(1L,"qa");var b=persona(2L,"qa");
        when(repo.findByNombreNormalizadoAndFechaNacimientoOrderById("qa",a.getFechaNacimiento())).thenReturn(List.of(a,b));
        when(personas.consultar(2L)).thenReturn(BeneficiarioDto.builder().id(2L).build());
        assertThat(duplicidad.candidatos(1L)).extracting(BeneficiarioDto::getId).containsExactly(2L);
        a.setFechaNacimiento(null);
        assertThat(duplicidad.candidatos(1L)).isEmpty();
    }
    @Test void homonimosExactosNoEligenPersonaNiLlamanIa(){
        rol("admin","ADMIN");
        var a=persona(1L,"ANA QA");var b=persona(2L,"ANA QA");
        when(repo.findTop10ByNombreNormalizadoContainingOrderById("ANA QA")).thenReturn(List.of(a,b));
        assertThatThrownBy(()->asistente.preguntar(ConsultaIaDto.builder().pregunta("reporte de Ana QA").build()))
            .isInstanceOf(ExcepcionNegocio.class).hasMessageContaining("varias personas");
        verifyNoInteractions(ia,filtro);
    }
    @Test void consultaAjenaDenegadaAntesDeRecuperarDatos(){
        rol("lector","CONSULTA");
        when(usuarios.findByNombreUsuario("lector")).thenReturn(Optional.of(Usuario.builder().idBeneficiario(1L).build()));
        assertThatThrownBy(()->asistente.preguntar(ConsultaIaDto.builder().pregunta("Mi informacion").idBeneficiario(2L).build()))
            .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(ia,filtro);
    }
    @Test void rolInvalidoYConsultaEjecutivaNoAutorizada(){
        rol("qa","OPERADOR");
        assertThatThrownBy(()->asistente.resumenEjecutivo()).isInstanceOf(AccessDeniedException.class);
        rol("qa","DESCONOCIDO");
        assertThatThrownBy(()->asistente.preguntar(ConsultaIaDto.builder().pregunta("QA").build())).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(ia,filtro);
    }
}
