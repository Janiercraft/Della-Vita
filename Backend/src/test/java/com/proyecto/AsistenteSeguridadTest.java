package com.proyecto;
import com.proyecto.dto.ResumenIaDto;
import com.proyecto.exception.ExcepcionNegocio;
import com.proyecto.exception.ProveedorIaException;
import com.proyecto.service.GeminiService;
import com.proyecto.service.impl.IaGenerativaServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AsistenteSeguridadTest {
    @Test void bloqueaContextoIndividualAntesDeConsultarProveedor() {
        GeminiService g=mock(GeminiService.class);
        assertThatThrownBy(()->new IaGenerativaServiceImpl(g).generarRespuesta("prueba","prueba",java.util.Map.of("nombre","SINTETICO")))
            .isInstanceOf(ExcepcionNegocio.class);
        verifyNoInteractions(g);
    }
    @Test void geminiRespondeConIdentidadCorrecta() {
        GeminiService g=mock(GeminiService.class);
        var contexto=ResumenIaDto.builder().build();
        when(g.estaConfigurado()).thenReturn(true);
        when(g.generarRespuesta("prueba","prueba",contexto)).thenReturn("Respuesta de prueba");
        var res=new IaGenerativaServiceImpl(g).generarRespuesta("prueba","prueba",contexto);
        assertThat(res.proveedor()).isEqualTo("GEMINI");
        verify(g).generarRespuesta("prueba","prueba",contexto);
    }
    @Test void sinGeminiFallaDeFormaControlada() {
        GeminiService g=mock(GeminiService.class);
        assertThatThrownBy(()->new IaGenerativaServiceImpl(g).generarRespuesta("prueba","prueba",ResumenIaDto.builder().build()))
            .isInstanceOf(ExcepcionNegocio.class);
        verify(g,never()).generarRespuesta(anyString(),anyString(),any());
    }
    @Test void errorTemporalReintentaYRecupera() {
        GeminiService g=mock(GeminiService.class);
        var ctx=ResumenIaDto.builder().build();
        when(g.estaConfigurado()).thenReturn(true);
        when(g.generarRespuesta("p","p",ctx)).thenThrow(ProveedorIaException.http("GEMINI",503,"simulado",null)).thenReturn("Correcto");
        var servicio=new IaGenerativaServiceImpl(g);
        ReflectionTestUtils.setField(servicio,"reintentosGemini",1);
        assertThat(servicio.generarRespuesta("p","p",ctx).proveedor()).isEqualTo("GEMINI");
        verify(g,times(2)).generarRespuesta("p","p",ctx);
    }
    @Test void errorNoReintentableNoConsumeMasLlamadas() {
        GeminiService g=mock(GeminiService.class);
        var ctx=ResumenIaDto.builder().build();
        when(g.estaConfigurado()).thenReturn(true);
        when(g.generarRespuesta("p","p",ctx)).thenThrow(ProveedorIaException.http("GEMINI",401,"simulado",null));
        var servicio=new IaGenerativaServiceImpl(g);
        ReflectionTestUtils.setField(servicio,"reintentosGemini",3);
        assertThatThrownBy(()->servicio.generarRespuesta("p","p",ctx)).isInstanceOf(ExcepcionNegocio.class);
        verify(g,times(1)).generarRespuesta("p","p",ctx);
    }
    @Test void falloPersistenteLiberaCapacidad() {
        GeminiService g=mock(GeminiService.class);
        var ctx=ResumenIaDto.builder().build();
        when(g.estaConfigurado()).thenReturn(true);
        when(g.generarRespuesta("p","p",ctx)).thenThrow(ProveedorIaException.http("GEMINI",503,"simulado",null));
        var servicio=new IaGenerativaServiceImpl(g);
        for(int i=0;i<10;i++) assertThatThrownBy(()->servicio.generarRespuesta("p","p",ctx)).isInstanceOf(ExcepcionNegocio.class);
        verify(g,times(10)).generarRespuesta("p","p",ctx);
    }
}