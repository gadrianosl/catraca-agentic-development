package br.com.catraca.checkin;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.catraca.security.OrganizerAccessService;

@Service
public class CheckInService {
  private final JdbcTemplate jdbc;
  private final OrganizerAccessService access;

  public CheckInService(JdbcTemplate jdbc, OrganizerAccessService access) {
    this.jdbc = jdbc;
    this.access = access;
  }

  @Transactional
  public CheckInResult checkIn(String eventId, String code, String organizerEmail) {
    access.requireOwnership(eventId, organizerEmail);

    // R10 precedence: an unknown code or a code from another event wins over
    // the cancelled-event message. This lookup is deliberately before the lock.
    if (code == null || code.isBlank() || !ticketExists(eventId, code)) {
      return new CheckInResult("Ingresso inválido para este evento", false);
    }

    // Serialize check-ins with one another and with event cancellation.
    // EventService.cancel and TicketPaymentService.complete use this same lock first.
    List<String> eventStatuses = jdbc.query(
      "SELECT status FROM event WHERE id = ? FOR UPDATE",
      (rs, row) -> rs.getString("status"), eventId);
    if (eventStatuses.isEmpty()) {
      return new CheckInResult("Ingresso inválido para este evento", false);
    }
    if ("cancelled".equals(eventStatuses.get(0))) {
      return new CheckInResult("Evento cancelado", false);
    }

    List<TicketState> tickets = jdbc.query("""
      SELECT status, checked_in FROM ticket
      WHERE event_id = ? AND code = ?
      FOR UPDATE
      """, (rs, row) -> new TicketState(rs.getString("status"), rs.getBoolean("checked_in")),
      eventId, code);
    if (tickets.isEmpty()) {
      return new CheckInResult("Ingresso inválido para este evento", false);
    }

    TicketState ticket = tickets.get(0);
    if (!"confirmed".equals(ticket.status())) {
      return new CheckInResult("Ingresso não confirmado", false);
    }
    if (ticket.checkedIn()) {
      return new CheckInResult("Ingresso já utilizado", false);
    }

    int updated = jdbc.update("""
      UPDATE ticket SET checked_in = TRUE
      WHERE event_id = ? AND code = ? AND status = 'confirmed' AND checked_in = FALSE
      """, eventId, code);
    return updated == 1
      ? new CheckInResult("Entrada liberada", true)
      : new CheckInResult("Ingresso já utilizado", false);
  }

  private boolean ticketExists(String eventId, String code) {
    Integer count = jdbc.queryForObject(
      "SELECT COUNT(*) FROM ticket WHERE event_id = ? AND code = ?",
      Integer.class, eventId, code);
    return count != null && count > 0;
  }

  private record TicketState(String status, boolean checkedIn) {}
  public record CheckInResult(String message, boolean checkedIn) {}
}
