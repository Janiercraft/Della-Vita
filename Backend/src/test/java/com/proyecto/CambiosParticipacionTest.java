package com.proyecto;

import com.proyecto.dto.ParticipacionDto;
import com.proyecto.service.CambiosParticipacionService;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.assertj.core.api.Assertions.*;

class CambiosParticipacionTest {
    @Test
    void soloNotificaDespuesDelCommitYAlBeneficiarioCorrecto() {
        var servicio = new CambiosParticipacionService();
        String revision = CambiosParticipacionService.revision(List.of());
        var propia = servicio.esperar(1L,revision,List::of);
        var ajena = servicio.esperar(2L,revision,List::of);
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            servicio.notificarTrasCommit(1L);
            assertThat(propia.hasResult()).isFalse();
            TransactionSynchronizationManager.getSynchronizations().forEach(s -> s.afterCommit());
            assertThat(propia.getResult()).isEqualTo(Map.of("cambio",true));
            assertThat(ajena.hasResult()).isFalse();
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
    }

    @Test
    void revisionDetectaDecisionAunqueSePierdaElAviso() {
        var servicio = new CambiosParticipacionService();
        var anterior = ParticipacionDto.builder().id(1L).version(0L).estadoParticipacion("POSTULADO").build();
        var actual = ParticipacionDto.builder().id(1L).version(1L).estadoParticipacion("RECHAZADO").build();
        String revision = CambiosParticipacionService.revision(List.of(anterior));
        var espera = servicio.esperar(1L,revision,()->List.of(actual));
        assertThat(espera.getResult()).isEqualTo(Map.of("cambio",true,
                "revision",CambiosParticipacionService.revision(List.of(actual))));
    }
}
