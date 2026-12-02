package com.proyecto.security;

import com.proyecto.model.Usuario;
import com.proyecto.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import java.util.Collection;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UsuarioAutenticacionService implements UserDetailsService {
    private final UsuarioRepository repository;

    @Override
    public UserDetails loadUserByUsername(String identificador) {
        Usuario usuario = repository
                .buscarPorIdentificador(identificador == null ? "" : identificador.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Credenciales invalidas"));

        return new PrincipalVersionado(usuario);
    }

    /** Principal por composicion: identidad estable y revision separada para revocar JWT. */
    public static final class PrincipalVersionado implements UserDetails, CredentialsContainer {
        private static final long serialVersionUID = 1L;
        private final User identidad;
        private final String revision;
        PrincipalVersionado(Usuario usuario) {
            this.identidad = new User(usuario.getNombreUsuario(), usuario.getClave(),
                    Boolean.TRUE.equals(usuario.getActivo()), true, true, true,
                    java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + usuario.getRol())));
            this.revision = usuario.getId() + ":" + usuario.getVersion();
        }
        public String revision() { return revision; }
        @Override public String getUsername() { return identidad.getUsername(); }
        @Override public String getPassword() { return identidad.getPassword(); }
        @Override public Collection<? extends GrantedAuthority> getAuthorities() { return identidad.getAuthorities(); }
        @Override public boolean isEnabled() { return identidad.isEnabled(); }
        @Override public boolean isAccountNonExpired() { return identidad.isAccountNonExpired(); }
        @Override public boolean isAccountNonLocked() { return identidad.isAccountNonLocked(); }
        @Override public boolean isCredentialsNonExpired() { return identidad.isCredentialsNonExpired(); }
        @Override public void eraseCredentials() { identidad.eraseCredentials(); }
        @Override public boolean equals(Object other) {
            return other instanceof PrincipalVersionado p && getUsername().equals(p.getUsername());
        }
        @Override public int hashCode() { return Objects.hash(getUsername()); }
    }
}