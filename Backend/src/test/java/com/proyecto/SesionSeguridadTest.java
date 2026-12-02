package com.proyecto;
import com.proyecto.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import java.util.concurrent.atomic.AtomicLong;
import static org.assertj.core.api.Assertions.*;
class SesionSeguridadTest {
    @Test void cambioClaveORolRevocaTokens() {
        var jwt=new JwtService("secreto-sintetico-solo-pruebas-1234567890123456",60000);
        var original=User.withUsername("demo").password("hash-original").roles("CONSULTA").build();
        var cambiado=User.withUsername("demo").password("hash-nuevo").roles("CONSULTA").build();
        var admin=User.withUsername("demo").password("hash-original").roles("ADMIN").build();
        String token=jwt.generar(original);
        assertThat(jwt.esValido(token,original)).isTrue();
        assertThat(jwt.esValido(token,cambiado)).isFalse();
        assertThat(jwt.esValido(token,admin)).isFalse();
        assertThat(jwt.generar(original)).isNotEqualTo(token);
    }
    @Test void limiteIndependienteYRecuperable() {
        var reloj=new AtomicLong(1000);
        var f=new FiltroLimiteSolicitudes(2,10,1000,reloj::get);
        assertThat(f.admitir("login:a",2)).isTrue();
        assertThat(f.admitir("login:a",2)).isTrue();
        assertThat(f.admitir("login:a",2)).isFalse();
        assertThat(f.admitir("login:b",2)).isTrue();
        reloj.set(2000);
        assertThat(f.admitir("login:a",2)).isTrue();
    }
    @Test void filtroDevuelve429SinInvocarCadena() throws Exception {
        var f=new FiltroLimiteSolicitudes(1,100,60000);
        var req=new org.springframework.mock.web.MockHttpServletRequest("POST","/api/v1/auth/login");
        var res=new org.springframework.mock.web.MockHttpServletResponse();
        f.doFilter(req,res,new org.springframework.mock.web.MockFilterChain());
        var req2=new org.springframework.mock.web.MockHttpServletRequest("POST","/api/v1/auth/login");
        var res2=new org.springframework.mock.web.MockHttpServletResponse();
        f.doFilter(req2,res2,new org.springframework.mock.web.MockFilterChain());
        assertThat(res2.getStatus()).isEqualTo(429);
        assertThat(res2.getHeader("Retry-After")).isNotBlank();
    }
}