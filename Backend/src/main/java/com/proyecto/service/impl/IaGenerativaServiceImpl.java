package com.proyecto.service.impl;

import com.proyecto.dto.ResultadoGeneracionIa;
import com.proyecto.exception.ExcepcionNegocio;
import com.proyecto.exception.ProveedorIaException;
import com.proyecto.service.GeminiService;
import com.proyecto.service.IaGenerativaService;
import com.proyecto.util.FormatoRespuestaIa;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class IaGenerativaServiceImpl implements IaGenerativaService {
    private final GeminiService geminiService;
    private final java.util.concurrent.Semaphore capacidad = new java.util.concurrent.Semaphore(8);

    @Value("${application.ia.datos-individuales-autorizados:false}")
    private boolean datosIndividualesAutorizados;

    @Value("${application.ia.reintentos-gemini:0}")
    private int reintentosGemini;

    @Value("${application.ia.espera-reintento-ms:700}")
    private long esperaReintentoMs;

    @Override
    public ResultadoGeneracionIa generarRespuesta(
            String instrucciones, String pregunta, Object contexto) {
        if (!(contexto instanceof com.proyecto.dto.ResumenIaDto) && !datosIndividualesAutorizados) {
            throw ExcepcionNegocio.servicioNoDisponible("La transferencia de contextos individuales a proveedores externos no esta autorizada");
        }
        if (!capacidad.tryAcquire()) {
            throw new ExcepcionNegocio(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS,
                    "Asistente ocupado; intente nuevamente");
        }
        try {
            return generarLimitado(instrucciones, pregunta, contexto);
        } finally {
            capacidad.release();
        }
    }

    private ResultadoGeneracionIa generarLimitado(String instrucciones, String pregunta, Object contexto) {
        if (!geminiService.estaConfigurado()) {
            throw ExcepcionNegocio.servicioNoDisponible("El asistente IA no esta configurado. Configure GEMINI_API_KEY");
        }
        try {
            return resultado(ejecutarConReintentos("GEMINI", reintentosGemini,
                    () -> geminiService.generarRespuesta(instrucciones, pregunta, contexto)), "GEMINI");
        } catch (ProveedorIaException error) {
            log.warn("Gemini no completo la consulta. estadoHttp={}, reintentable={}",
                    error.getEstadoHttp(), error.isReintentable());
            throw ExcepcionNegocio.servicioNoDisponible(
                    "El asistente IA no esta disponible temporalmente. Intente nuevamente en unos segundos");
        }
    }

    private String ejecutarConReintentos(
            String proveedor, int reintentosAdicionales, OperacionProveedor operacion) {
        int reintentos = Math.max(0, Math.min(reintentosAdicionales, 3));
        ProveedorIaException ultimoError = null;

        for (int intento = 0; intento <= reintentos; intento++) {
            try {
                return operacion.ejecutar();
            } catch (ProveedorIaException error) {
                ultimoError = error;
                boolean puedeReintentar = error.isReintentable() && intento < reintentos;
                if (!puedeReintentar) {
                    throw error;
                }

                log.info(
                        "Reintentando proveedor IA={}, intento={} de {}",
                        proveedor,
                        intento + 2,
                        reintentos + 1);
                esperarAntesDeReintentar();
            }
        }

        throw ultimoError;
    }

    private void esperarAntesDeReintentar() {
        try {
            Thread.sleep(Math.max(0, Math.min(esperaReintentoMs, 3000)));
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw ProveedorIaException.conexion(
                    "IA", "La consulta al proveedor IA fue interrumpida", error);
        }
    }

    private ResultadoGeneracionIa resultado(String respuesta, String proveedor) {
        String textoPlano = FormatoRespuestaIa.textoPlano(respuesta);
        if (textoPlano.isBlank()) {
            throw ProveedorIaException.respuestaInvalida(
                    proveedor, "El proveedor IA no genero texto util");
        }
        return new ResultadoGeneracionIa(textoPlano, proveedor);
    }

    @FunctionalInterface
    private interface OperacionProveedor {
        String ejecutar();
    }
}
