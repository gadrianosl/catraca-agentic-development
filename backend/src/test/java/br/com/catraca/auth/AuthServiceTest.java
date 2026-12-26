package br.com.catraca.auth;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {
  @Test
  void registrationNormalizesEmailHashesPasswordAndForcesParticipantRole() {
    JdbcTemplate jdbc = org.mockito.Mockito.mock(JdbcTemplate.class);
    PasswordEncoder encoder = new BCryptPasswordEncoder();
    AuthService service = new AuthService(jdbc, encoder);

    service.registerParticipant(" Ada Lovelace ", "ADA@example.com", "a-strong-password");

    ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
    ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
    verify(jdbc).update(sql.capture(), eq("Ada Lovelace"), eq("ada@example.com"), hash.capture());
    assertTrue(sql.getValue().contains("'PARTICIPANT'"));
    assertNotEquals("a-strong-password", hash.getValue());
    assertTrue(encoder.matches("a-strong-password", hash.getValue()));
  }
}