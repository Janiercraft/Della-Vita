package com.proyecto;

import com.proyecto.exception.ExcepcionNegocio;
import com.proyecto.security.JwtService;
import com.proyecto.service.CambiosParticipacionService;
import com.proyecto.util.FormatoRespuestaIa;
import com.proyecto.util.MapeoColumnasImportacion;
import com.proyecto.util.Paginacion;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class RiesgosCalidadTest {
    @Test void jwtRechazaClaveInsuficienteYTokensAjenos() {
        assertThatThrownBy(() -> new JwtService("corta", 60000)).isInstanceOf(IllegalStateException.class);
        var jwt = new JwtService("clave-sintetica-de-prueba-1234567890123456", 60000);
        var otro = new JwtService("otra-clave-sintetica-12345678901234567890", 60000);
        var user = User.withUsername("qa").password("hash").roles("CONSULTA").build();
        assertThat(jwt.esValido(otro.generar(user), user)).isFalse();
        assertThat(jwt.esValido("token-invalido", user)).isFalse();
        assertThat(jwt.esValido(null, user)).isFalse();
    }

    @Test void jwtRechazaCuentaDeshabilitadaYTokenExpirado() {
        var jwt = new JwtService("clave-sintetica-de-prueba-1234567890123456", 60000);
        var expired = new JwtService("clave-sintetica-de-prueba-1234567890123456", -60000);
        var user = User.withUsername("qa").password("hash").roles("CONSULTA").build();
        var disabled = User.withUsername("qa").password("hash").roles("CONSULTA").disabled(true).build();
        assertThat(jwt.esValido(jwt.generar(user), disabled)).isFalse();
        assertThat(jwt.esValido(expired.generar(user), user)).isFalse();
    }

    @Test void fallaDeConsultaLiberaCupoSinOcultarError() {
        var service = new CambiosParticipacionService();
        var cursor = CambiosParticipacionService.revision(List.of());
        for (int i = 0; i < 10; i++) {
            assertThatThrownBy(() -> service.esperar(7L, cursor, () -> { throw new IllegalStateException("falla simulada"); }))
                    .isInstanceOf(IllegalStateException.class).hasMessage("falla simulada");
        }
        assertThat(service.esperar(7L, cursor, List::of).hasResult()).isFalse();
    }

    @Test void paginacionLimitaLecturasYOrdenaPorIdentidad() {
        var page = Paginacion.crear(2, 100);
        assertThat(page.getPageNumber()).isEqualTo(2);
        assertThat(page.getPageSize()).isEqualTo(100);
        assertThat(page.getSort().getOrderFor("id").isAscending()).isTrue();
        assertThatThrownBy(() -> Paginacion.crear(-1, 10)).isInstanceOf(ExcepcionNegocio.class);
        assertThatThrownBy(() -> Paginacion.crear(0, 0)).isInstanceOf(ExcepcionNegocio.class);
        assertThatThrownBy(() -> Paginacion.crear(0, 101)).isInstanceOf(ExcepcionNegocio.class);
    }

    @Test void mapeoDeColumnasConservaNombresOriginalesYNoConfundeCampos() {
        var headers = List.of("Nombres", "Primer apellido", "Número de documento ficticio", "Campo adicional");
        var mapping = MapeoColumnasImportacion.detectar(headers);
        assertThat(mapping).containsEntry("primerNombre", "Nombres")
                .containsEntry("primerApellido", "Primer apellido")
                .containsEntry("numeroDocumento", "Número de documento ficticio");
        assertThat(MapeoColumnasImportacion.noReconocidas(headers, mapping)).containsExactly("Campo adicional");
        assertThat(MapeoColumnasImportacion.detectar(List.of("Nombre"))).containsEntry("nombreCompleto", "Nombre");
    }

    @Test void formatoIaRetiraMarcadoSinPerderContenido() {
        assertThat(FormatoRespuestaIa.textoPlano(null)).isEmpty();
        assertThat(FormatoRespuestaIa.textoPlano("# Resumen\r\n- **Dato**\n[Referencia](https://example.invalid)"))
                .isEqualTo("Resumen\nDato\nReferencia");
    }
}
