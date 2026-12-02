package com.proyecto;

import com.proyecto.dto.*;
import com.proyecto.model.*;
import com.proyecto.repository.*;
import com.proyecto.service.*;
import com.proyecto.service.impl.*;
import com.proyecto.exception.ExcepcionNegocio;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class RepeticionAutorizadaTest {
    final AtencionRepository atenciones=mock(AtencionRepository.class);
    final SeguimientoRepository seguimientos=mock(SeguimientoRepository.class);
    final AuditoriaService auditoria=mock(AuditoriaService.class);
    final ParticipacionRepository participaciones=mock(ParticipacionRepository.class);
    final HuellaService huella=mock(HuellaService.class);
    final ControlAccesoService acceso=mock(ControlAccesoService.class);
    final AtencionServiceImpl atencion=new AtencionServiceImpl(atenciones,auditoria,participaciones,huella,acceso);
    final SeguimientoServiceImpl seguimiento=new SeguimientoServiceImpl(seguimientos,auditoria,participaciones,huella,acceso);
    final String clave="qa-repeticion-01";

    @Test void atencionRevalidaPermisoEnCadaRepeticion(){
        var dto=AtencionDto.builder().idParticipacion(9L).build();
        var registro=Atencion.builder().idParticipacion(9L).hashSolicitud("hash").build();
        registro.setId(5L);
        when(huella.calcular(dto)).thenReturn("hash");
        when(atenciones.findByClaveIdempotencia(clave)).thenReturn(Optional.of(registro));
        assertThat(atencion.guardar(dto,clave).getId()).isEqualTo(5L);
        doThrow(new ExcepcionNegocio(HttpStatus.FORBIDDEN,"Sin acceso")).when(acceso).validarParticipacion(9L);
        assertThatThrownBy(()->atencion.guardar(dto,clave)).isInstanceOf(ExcepcionNegocio.class)
            .hasMessage("Sin acceso");
        verify(atenciones,never()).saveAndFlush(any());
        verifyNoInteractions(auditoria);
    }
    @Test void seguimientoRevalidaPermisoEnCadaRepeticion(){
        var dto=SeguimientoDto.builder().idParticipacion(9L).build();
        var registro=Seguimiento.builder().idParticipacion(9L).hashSolicitud("hash").build();
        registro.setId(6L);
        when(huella.calcular(dto)).thenReturn("hash");
        when(seguimientos.findByClaveIdempotencia(clave)).thenReturn(Optional.of(registro));
        assertThat(seguimiento.guardar(dto,clave).getId()).isEqualTo(6L);
        doThrow(new ExcepcionNegocio(HttpStatus.FORBIDDEN,"Sin acceso")).when(acceso).validarParticipacion(9L);
        assertThatThrownBy(()->seguimiento.guardar(dto,clave)).isInstanceOf(ExcepcionNegocio.class)
            .hasMessage("Sin acceso");
        verify(seguimientos,never()).saveAndFlush(any());
        verifyNoInteractions(auditoria);
    }
    @Test void edicionNoRevelaVersionDeRegistroAjeno(){
        var a=Atencion.builder().idParticipacion(9L).build();a.setVersion(2L);
        var s=Seguimiento.builder().idParticipacion(9L).build();s.setVersion(2L);
        when(atenciones.findById(5L)).thenReturn(Optional.of(a));
        when(seguimientos.findById(6L)).thenReturn(Optional.of(s));
        doThrow(new ExcepcionNegocio(HttpStatus.FORBIDDEN,"Sin acceso")).when(acceso).validarParticipacion(9L);
        assertThatThrownBy(()->atencion.editar(5L,AtencionDto.builder().version(1L).build())).hasMessage("Sin acceso");
        assertThatThrownBy(()->seguimiento.editar(6L,SeguimientoDto.builder().version(1L).build())).hasMessage("Sin acceso");
        verify(atenciones,never()).saveAndFlush(any());verify(seguimientos,never()).saveAndFlush(any());
    }
}
