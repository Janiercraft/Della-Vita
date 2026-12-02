package com.proyecto.service;

import com.proyecto.dto.ParticipacionDto;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.async.DeferredResult;
import org.springframework.web.server.ResponseStatusException;






@Service
public class CambiosParticipacionService {
    private final Map<Long, Set<DeferredResult<Map<String, Object>>>> esperas = new HashMap<>();
    private int total;
    private static final int MAX_TOTAL = 512;
    private static final int MAX_PERSONA = 6;

    public DeferredResult<Map<String, Object>> esperar(Long id, String revision,
            Supplier<List<ParticipacionDto>> consultar) {
        String cursor = revision == null ? "" : revision;
        DeferredResult<Map<String, Object>> resultado = new DeferredResult<>(25000L,
                Map.of("revision", cursor, "cambio", false));
        synchronized (this) {
            Set<DeferredResult<Map<String,Object>>> grupo = esperas.get(id);
            if (total >= MAX_TOTAL || (grupo != null && grupo.size() >= MAX_PERSONA))
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Demasiadas conexiones de actualizacion");
            esperas.computeIfAbsent(id, key -> new HashSet<>()).add(resultado);
            total++;
        }
        boolean listo = false;
        try {
            resultado.onCompletion(() -> retirar(id, resultado));
            resultado.onTimeout(() -> retirar(id, resultado));
            resultado.onError(error -> retirar(id, resultado));

            String actual = revision(consultar.get());
            if (!actual.equals(cursor)) {
                resultado.setResult(Map.of("revision", actual, "cambio", true));
                retirar(id, resultado);
            }
            listo = true;
            return resultado;
        } finally {
            if (!listo) retirar(id, resultado);
        }
    }

    private synchronized void retirar(Long id, DeferredResult<Map<String,Object>> resultado) {
        var grupo = esperas.get(id);
        if (grupo != null && grupo.remove(resultado)) {
            total--;
            if (grupo.isEmpty()) esperas.remove(id);
        }
    }

    public void notificarTrasCommit(Long id) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || !TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("La notificacion requiere una transaccion activa");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { notificar(id); }
        });
    }

    private void notificar(Long id) {
        Set<DeferredResult<Map<String,Object>>> grupo;
        synchronized (this) {
            grupo = esperas.remove(id);
            if (grupo == null) return;
            total -= grupo.size();
        }
        for (var espera : grupo) {

            espera.setResult(Map.of("cambio", true));
        }
    }

    public static String revision(List<ParticipacionDto> participaciones) {
        String contenido = participaciones.stream()
                .sorted(Comparator.comparing(ParticipacionDto::getId))
                .map(p -> p.getId() + ":" + p.getVersion() + ":" + p.getEstadoParticipacion()
                        + ":" + p.getActivo() + ":" + p.getVinculacionPrincipal())
                .reduce("", (a,b) -> a + ";" + b);
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(contenido.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
