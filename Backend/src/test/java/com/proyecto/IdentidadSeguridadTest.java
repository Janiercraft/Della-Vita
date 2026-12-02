package com.proyecto;

import com.proyecto.model.Usuario;
import com.proyecto.repository.UsuarioRepository;
import com.proyecto.security.JwtService;
import com.proyecto.security.UsuarioAutenticacionService;
import com.proyecto.config.SeguridadConfig;
import com.proyecto.service.CambiosParticipacionService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class IdentidadSeguridadTest {
    @Test void identidadEstableRevisionRevocaYNoRetieneCredencial() {
        var repo = mock(UsuarioRepository.class);
        var model = Usuario.builder().nombreUsuario("qa").clave("hash-sintetico").rol("ADMIN").build();
        model.setId(7L);
        model.setVersion(1L);
        when(repo.buscarPorIdentificador("qa")).thenReturn(Optional.of(model));
        var service = new UsuarioAutenticacionService(repo);
        var a = service.loadUserByUsername("qa");
        var jwt = new JwtService("clave-sintetica-local-no-produccion-123456", 60000);
        String token = jwt.generar(a);
        model.setVersion(2L);
        var b = service.loadUserByUsername("qa");
        assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
        assertThat(jwt.esValido(token,b)).isFalse();
        var springUser = User.withUsername("qa").password("hash").roles("ADMIN").build();
        assertThat(a.equals(springUser)).isFalse();
        assertThat(springUser.equals(a)).isFalse();
        ((CredentialsContainer)a).eraseCredentials();
        assertThat(a.getPassword()).isNull();
        assertThat(b.getPassword()).isEqualTo("hash-sintetico");
        assertThat(a).isEqualTo(b);
    }

    @Test void configuracionFallidaNoPermiteArranqueInseguro() throws Exception {
        var config = mock(AuthenticationConfiguration.class);
        var failure = new IllegalStateException("Fallo simulado");
        when(config.getAuthenticationManager()).thenThrow(failure);
        assertThatThrownBy(() -> new SeguridadConfig().authenticationManager(config))
            .isInstanceOf(IllegalStateException.class).hasCause(failure);
        var http = mock(HttpSecurity.class);
        var httpFailure = new IllegalStateException("Fallo de cadena simulado");
        when(http.sessionManagement(any())).thenThrow(httpFailure);
        assertThatThrownBy(() -> new SeguridadConfig().seguridad(http,null,null,null,null,false,false))
            .isInstanceOf(IllegalStateException.class).hasCause(httpFailure);
    }

    @Test void errorInclusoNoRuntimeLiberaSuscripciones() {
        var servicio = new CambiosParticipacionService();
        String cursor = CambiosParticipacionService.revision(List.of());
        for(int i=0;i<7;i++) {
            assertThatThrownBy(() -> servicio.esperar(1L,cursor,()->{throw new AssertionError("simulado");}))
                .isInstanceOf(AssertionError.class);
        }
        assertThat(servicio.esperar(1L,cursor,List::of).hasResult()).isFalse();
    }
}
