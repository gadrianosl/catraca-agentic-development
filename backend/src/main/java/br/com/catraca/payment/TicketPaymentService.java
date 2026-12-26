package br.com.catraca.payment;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketPaymentService {
  private final JdbcTemplate jdbc;

  public TicketPaymentService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

  /**
   * Serializes the gateway response with event cancellation by locking the event first.
   * Only a still-pending ticket for a still-published event can transition.
   */
  @Transactional
  public boolean complete(String ticketId, PaymentGateway.Outcome outcome) {
    List<String> eventIds = jdbc.query("SELECT event_id FROM ticket WHERE id = ?",
      (rs, row) -> rs.getString("event_id"), ticketId);
    if (eventIds.isEmpty()) return false;

    String eventId = eventIds.get(0);
    List<String> statuses = jdbc.query("SELECT status FROM event WHERE id = ? FOR UPDATE",
      (rs, row) -> rs.getString("status"), eventId);
    if (statuses.isEmpty() || !"published".equals(statuses.get(0))) return false;

    String target = outcome == PaymentGateway.Outcome.APPROVED ? "confirmed" : "declined";
    return jdbc.update("""
      UPDATE ticket
      SET status = ?, payment_processed_at = CURRENT_TIMESTAMP, payment_outcome = ?
      WHERE id = ? AND event_id = ? AND status = 'pending'
      """, target, outcome.name(), ticketId, eventId) == 1;
  }
}
