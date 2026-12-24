package br.com.catraca.security;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrganizerAccessService {
  private final JdbcTemplate jdbc;
  public OrganizerAccessService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

  /** F02 must call this for every management operation addressed by event ID. */
  public void requireOwnership(String eventId, String authenticatedOrganizerEmail) {
    Integer owned = jdbc.queryForObject("""
      SELECT COUNT(*) FROM event e
      JOIN app_user u ON u.id = e.organizer_id
      WHERE e.id = ? AND u.email = ? AND u.role = 'ORGANIZER'
      """, Integer.class, eventId, authenticatedOrganizerEmail.toLowerCase());
    if (owned == null || owned == 0) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found");
    }
  }
}