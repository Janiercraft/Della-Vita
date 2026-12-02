package com.proyecto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.service.impl.GeminiServiceImpl;
import com.proyecto.exception.ProveedorIaException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.assertj.core.api.Assertions.*;


@EnabledIfEnvironmentVariable(named="QA_IA_REAL", matches="true")
class ProveedoresIaRealTest {
    private String env(String nombre,String defecto) { return System.getenv().getOrDefault(nombre,defecto); }
    private final String instrucciones = "Responde en español con una sola frase breve usando únicamente los datos sintéticos.";
    private final String pregunta = "¿Cuántos beneficiarios hay? Indica la cifra exacta en números.";
    private final Map<String,Integer> contexto = Map.of("beneficiarios",37);
    @Test void geminiReal() {
        var g = new GeminiServiceImpl(new ObjectMapper(),"https://generativelanguage.googleapis.com",
            env("GEMINI_API_KEY",""),env("GEMINI_MODEL","gemini-3.6-flash"),5000,15000);
        org.junit.jupiter.api.Assumptions.assumeTrue(g.estaConfigurado(),"Sin clave Gemini");
        long inicio=System.nanoTime();
        try {
            String respuesta=g.generarRespuesta(instrucciones,pregunta,contexto);
            assertThat(respuesta).contains("37");
            System.out.printf("QA_IA GEMINI PASS ms=%d%n",(System.nanoTime()-inicio)/1000000);
        } catch(ProveedorIaException ex) { throw new AssertionError("GEMINI HTTP="+ex.getEstadoHttp()+"; "+ex.getMessage()); }
    }
}
