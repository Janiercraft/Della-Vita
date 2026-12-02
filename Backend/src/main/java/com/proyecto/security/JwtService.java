package com.proyecto.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

@Service
public final class JwtService {
    private final SecretKey clave;
    private final long expiracionMs;

    public JwtService(
            @Value("${JWT_SECRET:}") String secreto,
            @Value("${JWT_EXPIRATION_MS:28800000}") long expiracionMs) {
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 bytes");
        }
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.expiracionMs = expiracionMs;
    }

    public String generar(UserDetails usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(usuario.getUsername()).id(java.util.UUID.randomUUID().toString()).claim("cred", huella(usuario))
                .claims(Map.of("authorities", usuario.getAuthorities().stream().map(Object::toString).toList()))
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plusMillis(expiracionMs)))
                .signWith(clave)
                .compact();
    }

    public String extraerId(String token) { return claims(token).getId(); }
    public Instant extraerExpiracion(String token) { return claims(token).getExpiration().toInstant(); }

    public String extraerUsuario(String token) {
        return claims(token).getSubject();
    }

    public boolean esValido(String token, UserDetails usuario) {
        try {
            Claims claims = claims(token);
            return usuario.getUsername().equals(claims.getSubject())
                    && claims.getExpiration() != null
                    && claims.getExpiration().after(new Date())
                    && huellaCoincide(usuario, claims.get("cred", String.class)) && usuario.isEnabled()
                    && usuario.isAccountNonLocked()
                    && usuario.isAccountNonExpired()
                    && usuario.isCredentialsNonExpired();
        } catch (RuntimeException error) {
            return false;
        }
    }

    public long getExpiracionMs() {
        return expiracionMs;
    }

    private boolean huellaCoincide(UserDetails usuario, String esperada) {
        return esperada != null && java.security.MessageDigest.isEqual(
                huella(usuario).getBytes(StandardCharsets.UTF_8), esperada.getBytes(StandardCharsets.UTF_8));
    }

    private String huella(UserDetails usuario) {
        try {
            var mac = javax.crypto.Mac.getInstance(clave.getAlgorithm());
            mac.init(clave);
            String datos = usuario.getUsername() + "\n" + usuario.getPassword() + "\n"
                    + usuario.getAuthorities().stream().map(Object::toString).sorted().toList()
                    + (usuario instanceof UsuarioAutenticacionService.PrincipalVersionado p ? p.revision() : "");
            return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(
                    mac.doFinal(datos.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("No fue posible verificar la sesion", e);
        }
    }

    private Claims claims(String token) {
        return Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
    }
}
