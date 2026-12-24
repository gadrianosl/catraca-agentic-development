package br.com.catraca.security;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {
  private final JdbcTemplate jdbc;
  public DatabaseUserDetailsService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

  @Override
  public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
    return jdbc.query("SELECT email, password_hash, role FROM app_user WHERE email = ?",
      rs -> {
        if (!rs.next()) throw new UsernameNotFoundException("User not found");
        return User.withUsername(rs.getString("email")).password(rs.getString("password_hash"))
          .roles(rs.getString("role")).build();
      }, email.toLowerCase());
  }
}