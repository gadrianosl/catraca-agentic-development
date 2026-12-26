package br.com.catraca.tickets;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicketService {
  private final JdbcTemplate jdbc;
  private final ApplicationEventPublisher events;

  public TicketService(JdbcTemplate jdbc, ApplicationEventPublisher events) {
    this.jdbc = jdbc;
    this.events = events;
  }

  /**
   * Shared purchase boundary for web participants and partner API callers.
   * The event row is the serialization point: every channel locks the same row
   * before counting occupied tickets and inserting a pending ticket.
   */
  @Transactional
  public TicketView purchase(String eventId, String buyerEmail, String cardNumber) {
    return purchaseInternal(eventId, normalizeEmail(buyerEmail), cardNumber, true);
  }

  /** Partner API purchases use the same event lock and capacity counter, without a participant account. */
  @Transactional
  public TicketView purchaseForPartner(String eventId, String buyerEmail, String cardNumber) {
    return purchaseInternal(eventId, normalizeEmail(buyerEmail), cardNumber, false);
  }

  private TicketView purchaseInternal(String eventId, String normalizedEmail, String cardNumber, boolean participantPurchase) {
    if (cardNumber == null || !cardNumber.matches("\\d{16}")) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Card number must contain exactly 16 digits");
    }

    List<PurchaseEvent> eligible = jdbc.query("""
      SELECT id, status, capacity, price_cents
      FROM event
      WHERE id = ?
      FOR UPDATE
      """, (rs, row) -> new PurchaseEvent(rs.getString("id"), rs.getString("status"),
        rs.getInt("capacity"), rs.getLong("price_cents")), eventId);

    if (eligible.isEmpty() || !"published".equals(eligible.get(0).status())) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found");
    }
    PurchaseEvent event = eligible.get(0);
    // Do not perform a consistent-read query before acquiring the event lock.
    // Under MySQL REPEATABLE READ, the first snapshot must be taken after this lock
    // so a waiter sees tickets committed by the transaction that held the lock first.
    String participantId = participantPurchase ? findParticipantId(normalizedEmail) : null;
    Integer occupied = jdbc.queryForObject("""
      SELECT COUNT(*) FROM ticket
      WHERE event_id = ? AND status IN ('pending', 'confirmed')
      """, Integer.class, eventId);
    if (occupied != null && occupied >= event.capacity()) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "sold_out");
    }

    String ticketId = UUID.randomUUID().toString();
    String code = "CAT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    String lastFour = cardNumber.substring(12);
    jdbc.update("""
      INSERT INTO ticket (id, event_id, participant_id, buyer_email, code, status, price_cents, card_last_four)
      VALUES (?, ?, ?, ?, ?, 'pending', ?, ?)
      """, ticketId, eventId, participantId, normalizedEmail, code, event.priceCents(), lastFour);

    events.publishEvent(new TicketPurchaseRequestedEvent(ticketId, lastFour));
    return new TicketView(ticketId, eventId, code, "pending", event.priceCents(), Instant.now());
  }

  public Availability availability(String eventId) {
    List<Integer> capacities = jdbc.query("""
      SELECT capacity FROM event WHERE id = ? AND status = 'published'
      """, (rs, row) -> rs.getInt("capacity"), eventId);
    if (capacities.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found");
    Integer occupied = jdbc.queryForObject("""
      SELECT COUNT(*) FROM ticket
      WHERE event_id = ? AND status IN ('pending', 'confirmed')
      """, Integer.class, eventId);
    int remaining = Math.max(0, capacities.get(0) - (occupied == null ? 0 : occupied));
    return new Availability(capacities.get(0), occupied == null ? 0 : occupied, remaining, remaining == 0);
  }

  public List<ParticipantTicketView> listMine(String participantEmail) {
    String email = normalizeEmail(participantEmail);
    return jdbc.query("""
      SELECT t.id, t.event_id, e.name AS event_name, e.starts_at, e.venue,
             t.code, t.status, t.price_cents, t.created_at
      FROM ticket t
      JOIN app_user u ON u.id = t.participant_id
      JOIN event e ON e.id = t.event_id
      WHERE u.email = ? AND u.role = 'PARTICIPANT'
      ORDER BY t.created_at DESC
      """, (rs, row) -> new ParticipantTicketView(rs.getString("id"), rs.getString("event_id"),
        rs.getString("event_name"), rs.getTimestamp("starts_at").toInstant(), rs.getString("venue"),
        rs.getString("code"), rs.getString("status"), rs.getLong("price_cents"),
        rs.getTimestamp("created_at").toInstant()), email);
  }

  private String findParticipantId(String email) {
    List<String> ids = jdbc.query("""
      SELECT id FROM app_user WHERE email = ? AND role = 'PARTICIPANT'
      """, (rs, row) -> rs.getString("id"), email);
    if (ids.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Participant required");
    return ids.get(0);
  }

  private static String normalizeEmail(String email) {
    if (email == null || email.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Buyer email required");
    return email.trim().toLowerCase();
  }

  private record PurchaseEvent(String id, String status, int capacity, long priceCents) {}
  public record TicketView(String id, String eventId, String code, String status, long priceCents, Instant createdAt) {}
  public record Availability(int capacity, int occupied, int remaining, boolean soldOut) {}
  public record ParticipantTicketView(String id, String eventId, String eventName, Instant startsAt,
      String venue, String code, String status, long priceCents, Instant purchasedAt) {}
}
