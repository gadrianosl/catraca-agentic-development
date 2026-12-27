package br.com.catraca.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class SeedConfiguration {
  @Bean
  ApplicationRunner seedDevelopmentUsers(
      JdbcTemplate jdbc,
      @Value("${seed.enabled:false}") boolean enabled,
      @Value("${seed.organizer-a.email}") String organizerAEmail,
      @Value("${seed.organizer-a.password}") String organizerAPassword,
      @Value("${seed.organizer-b.email}") String organizerBEmail,
      @Value("${seed.organizer-b.password}") String organizerBPassword,
      @Value("${seed.participant.email}") String participantEmail,
      @Value("${seed.participant.password}") String participantPassword,
      @Value("${partner.api-key}") String partnerApiKey) {
    return args -> {
      if (!enabled) return;
      BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
      insertIfMissing(jdbc, organizerAEmail, organizerAPassword, "ORGANIZER", encoder);
      insertIfMissing(jdbc, organizerBEmail, organizerBPassword, "ORGANIZER", encoder);
      insertIfMissing(jdbc, participantEmail, participantPassword, "PARTICIPANT", encoder);
      seedPartnerKey(jdbc, partnerApiKey, encoder);
    };
  }

  private void seedPartnerKey(JdbcTemplate jdbc, String apiKey, BCryptPasswordEncoder encoder) {
    Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM partner_api_key WHERE name = 'local-development'", Integer.class);
    if (count == null || count == 0) {
      jdbc.update("INSERT INTO partner_api_key (id, name, key_hash, active) VALUES (UUID(), 'local-development', ?, TRUE)", encoder.encode(apiKey));
    } else {
      jdbc.update("UPDATE partner_api_key SET key_hash = ?, active = TRUE WHERE name = 'local-development'", encoder.encode(apiKey));
    }
  }

  private void insertIfMissing(JdbcTemplate jdbc, String email, String password,
                               String role, BCryptPasswordEncoder encoder) {
    Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM app_user WHERE email = ?", Integer.class, email);
    if (count == null || count == 0) {
      jdbc.update("INSERT INTO app_user (id,name,email,password_hash,role) VALUES (UUID(),?,?,?,?)",
          role.equals("ORGANIZER") ? "Organizador " + email : "Participante",
          email, encoder.encode(password), role);
    }
  }
}
