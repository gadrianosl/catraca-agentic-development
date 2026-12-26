package br.com.catraca.auth;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
  private final JdbcTemplate jdbc;
  private final PasswordEncoder passwordEncoder;
  public AuthService(JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
    this.jdbc = jdbc;
    this.passwordEncoder = passwordEncoder;
  }

  @Transactional
  public void registerParticipant(String name, String email, String password) {
    try {
      jdbc.update("""
        INSERT INTO app_user (id, name, email, password_hash, role)
        VALUES (UUID(), ?, ?, ?, 'PARTICIPANT')
        """, name.trim(), email.trim().toLowerCase(), passwordEncoder.encode(password));
    } catch (DuplicateKeyException exception) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
    }
  }
}