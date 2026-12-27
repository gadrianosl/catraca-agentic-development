package br.com.catraca.partner;

import br.com.catraca.tickets.TicketService;
import java.sql.Timestamp;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PartnerApiService {
  private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
  private static final Pattern CARD = Pattern.compile("^\\d{16}$");

  private final JdbcTemplate jdbc;
  private final TicketService tickets;

  public PartnerApiService(JdbcTemplate jdbc, TicketService tickets) {
    this.jdbc = jdbc;
    this.tickets = tickets;
  }

  public List<PartnerEventView> listEvents() {
    return jdbc.query("""
      SELECT e.id, e.name, e.starts_at, e.price_cents,
        GREATEST(0, e.capacity - COALESCE(SUM(
          CASE WHEN t.status IN ('pending','confirmed') THEN 1 ELSE 0 END
        ), 0)) AS available_seats
      FROM event e
      LEFT JOIN ticket t ON t.event_id = e.id
      WHERE e.status = 'published'
      GROUP BY e.id, e.name, e.starts_at, e.price_cents, e.capacity
      ORDER BY e.starts_at
      """, (rs, row) -> new PartnerEventView(
        rs.getString("id"), rs.getString("name"), rs.getTimestamp("starts_at").toInstant(),
        rs.getLong("price_cents"), rs.getInt("available_seats")));
  }

  public PartnerPurchaseView purchase(String eventId, PurchaseRequest request) {
    // Contract precedence: validate the entire request before looking up event or capacity.
    if (request == null || request.buyerEmail() == null || request.buyerEmail().isBlank()
        || !EMAIL.matcher(request.buyerEmail().trim()).matches()
        || request.cardNumber() == null || !CARD.matcher(request.cardNumber()).matches()) {
      throw new PartnerApiException(HttpStatus.UNPROCESSABLE_ENTITY, "invalid_request");
    }

    TicketService.TicketView ticket;
    try {
      ticket = tickets.purchaseForPartner(eventId, request.buyerEmail(), request.cardNumber());
    } catch (ResponseStatusException exception) {
      if (exception.getStatusCode() == HttpStatus.NOT_FOUND) {
        throw new PartnerApiException(HttpStatus.NOT_FOUND, "event_not_available");
      }
      if (exception.getStatusCode() == HttpStatus.CONFLICT) {
        throw new PartnerApiException(HttpStatus.CONFLICT, "sold_out");
      }
      throw exception;
    }
    return new PartnerPurchaseView(ticket.id(), ticket.code(), "pending");
  }

  public PartnerTicketView getTicket(String ticketId) {
    List<PartnerTicketView> found = jdbc.query("""
      SELECT id, code, event_id, status, checked_in
      FROM ticket WHERE id = ?
      """, (rs, row) -> new PartnerTicketView(rs.getString("id"), rs.getString("code"),
        rs.getString("event_id"), rs.getString("status"), rs.getBoolean("checked_in")), ticketId);
    if (found.isEmpty()) throw new PartnerApiException(HttpStatus.NOT_FOUND, "ticket_not_found");
    return found.get(0);
  }

  public record PurchaseRequest(String buyerEmail, String cardNumber) {}
  public record PartnerEventView(String id, String name, java.time.Instant startsAt,
      long priceCents, int availableSeats) {}
  public record PartnerPurchaseView(String ticketId, String code, String status) {}
  public record PartnerTicketView(String ticketId, String code, String eventId,
      String status, boolean checkedIn) {}
}
