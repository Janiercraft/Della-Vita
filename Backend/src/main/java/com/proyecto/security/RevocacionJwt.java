package com.proyecto.security;
import java.time.Instant;
import java.sql.Timestamp;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RevocacionJwt {
    private final JdbcTemplate jdbc;
    public boolean revocado(String id) {
        return id == null || Boolean.TRUE.equals(jdbc.queryForObject(
            "select exists(select 1 from jwt_revocado where jti = ?)", Boolean.class, id));
    }
    @Transactional
    public void revocar(String id, Instant vence) {
        if (id == null || vence == null || !vence.isAfter(Instant.now())) return;
        jdbc.update("delete from jwt_revocado where vence_en < current_timestamp");
        jdbc.update("insert into jwt_revocado(jti,vence_en) values (?,?) on conflict (jti) do nothing",
            id, Timestamp.from(vence));
    }
}