package br.com.catraca.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class PartnerApiKeyFilter extends OncePerRequestFilter {
  private final ObjectProvider<JdbcTemplate> jdbcProvider;
  private final PasswordEncoder passwordEncoder;

  public PartnerApiKeyFilter(ObjectProvider<JdbcTemplate> jdbcProvider, PasswordEncoder passwordEncoder) {
    this.jdbcProvider = jdbcProvider;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return "OPTIONS".equalsIgnoreCase(request.getMethod()) || !request.getRequestURI().startsWith(request.getContextPath() + "/api/partner/");
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    String suppliedKey = request.getHeader("X-Api-Key");
    boolean authenticated = false;
    JdbcTemplate jdbc = jdbcProvider.getIfAvailable();
    if (jdbc != null && suppliedKey != null && !suppliedKey.isBlank()) {
      List<String> hashes = jdbc.query(
        "SELECT key_hash FROM partner_api_key WHERE active = TRUE",
        (rs, row) -> rs.getString("key_hash"));
      for (String hash : hashes) {
        if (passwordEncoder.matches(suppliedKey, hash)) {
          authenticated = true;
          break;
        }
      }
    }
    if (!authenticated) {
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
      response.setCharacterEncoding(StandardCharsets.UTF_8.name());
      response.setContentType(MediaType.APPLICATION_JSON_VALUE);
      response.getWriter().write("{\"error\":\"unauthorized\"}");
      return;
    }
    filterChain.doFilter(request, response);
  }
}
