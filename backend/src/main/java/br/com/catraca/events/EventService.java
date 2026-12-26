package br.com.catraca.events;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EventService {
  private final JdbcTemplate jdbc;
  public EventService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

  @Transactional
  public EventView create(String organizerEmail, EventCommand command) {
    validate(command);
    String organizerId = organizerId(organizerEmail);
    String id = UUID.randomUUID().toString();
    jdbc.update("""
      INSERT INTO event (id, organizer_id, name, starts_at, venue, capacity, price_cents, status)
      VALUES (?, ?, ?, ?, ?, ?, ?, 'draft')
      """, id, organizerId, command.name().trim(), Timestamp.from(command.startsAt()),
      command.venue().trim(), command.capacity(), command.priceCents());
    return findOwned(organizerEmail, id);
  }

  public List<EventView> listMine(String organizerEmail) {
    return jdbc.query("""
      SELECT e.id, e.organizer_id, e.name, e.starts_at, e.venue, e.capacity, e.price_cents, e.status
      FROM event e JOIN app_user u ON u.id = e.organizer_id
      WHERE u.email = ? AND u.role = 'ORGANIZER' ORDER BY e.starts_at
      """, (rs, row) -> map(rs), organizerEmail.toLowerCase());
  }

  public EventView getMine(String organizerEmail, String eventId) { return findOwned(organizerEmail, eventId); }

  @Transactional
  public EventView update(String organizerEmail, String eventId, EventCommand command) {
    validate(command);
    EventView current = findOwned(organizerEmail, eventId);
    if ("cancelled".equals(current.status())) throw conflict("Cancelled events cannot be edited");
    Integer occupied = jdbc.queryForObject(
      "SELECT COUNT(*) FROM ticket WHERE event_id = ? AND status IN ('pending','confirmed')",
      Integer.class, eventId);
    if (command.capacity() < (occupied == null ? 0 : occupied))
      throw conflict("Capacity cannot be lower than occupied seats");
    jdbc.update("""
      UPDATE event SET name = ?, starts_at = ?, venue = ?, capacity = ?, price_cents = ? WHERE id = ?
      """, command.name().trim(), Timestamp.from(command.startsAt()), command.venue().trim(),
      command.capacity(), command.priceCents(), eventId);
    return findOwned(organizerEmail, eventId);
  }

  @Transactional
  public EventView publish(String organizerEmail, String eventId) {
    EventView event = findOwned(organizerEmail, eventId);
    if (!"draft".equals(event.status())) throw conflict("Only draft events can be published");
    jdbc.update("UPDATE event SET status = 'published' WHERE id = ?", eventId);
    return findOwned(organizerEmail, eventId);
  }

  @Transactional
  public EventView cancel(String organizerEmail, String eventId) {
    findOwned(organizerEmail, eventId);
    // Lock the event before touching tickets. Payment completion uses the same lock order.
    List<String> statuses = jdbc.query("SELECT status FROM event WHERE id = ? FOR UPDATE",
      (rs, row) -> rs.getString("status"), eventId);
    if (statuses.isEmpty() || !"published".equals(statuses.get(0)))
      throw conflict("Only published events can be cancelled");

    jdbc.update("UPDATE event SET status = 'cancelled' WHERE id = ?", eventId);
    jdbc.update("UPDATE ticket SET status = 'cancelled' WHERE event_id = ? AND status = 'pending'", eventId);
    jdbc.update("UPDATE ticket SET status = 'refunded' WHERE event_id = ? AND status = 'confirmed'", eventId);
    return findOwned(organizerEmail, eventId);
  }

  public List<EventView> listPublished() {
    return jdbc.query("""
      SELECT id, organizer_id, name, starts_at, venue, capacity, price_cents, status
      FROM event WHERE status = 'published' ORDER BY starts_at
      """, (rs, row) -> map(rs));
  }

  private EventView findOwned(String email, String eventId) {
    List<EventView> events = jdbc.query("""
      SELECT e.id, e.organizer_id, e.name, e.starts_at, e.venue, e.capacity, e.price_cents, e.status
      FROM event e JOIN app_user u ON u.id = e.organizer_id
      WHERE e.id = ? AND u.email = ? AND u.role = 'ORGANIZER'
      """, (rs, row) -> map(rs), eventId, email.toLowerCase());
    if (events.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found");
    return events.get(0);
  }

  private String organizerId(String email) {
    List<String> ids = jdbc.query("SELECT id FROM app_user WHERE email = ? AND role = 'ORGANIZER'",
      (rs, row) -> rs.getString(1), email.toLowerCase());
    if (ids.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organizer required");
    return ids.get(0);
  }

  private static EventView map(java.sql.ResultSet rs) throws java.sql.SQLException {
    return new EventView(rs.getString("id"), rs.getString("organizer_id"), rs.getString("name"),
      rs.getTimestamp("starts_at").toInstant(), rs.getString("venue"), rs.getInt("capacity"),
      rs.getLong("price_cents"), rs.getString("status"));
  }

  private static void validate(EventCommand command) {
    if (command == null || command.name() == null || command.name().isBlank()
        || command.name().length() > 160 || command.venue() == null || command.venue().isBlank()
        || command.venue().length() > 200 || command.startsAt() == null
        || !command.startsAt().isAfter(Instant.now()) || command.capacity() < 1 || command.priceCents() <= 0)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid event data");
  }

  private static ResponseStatusException conflict(String message) {
    return new ResponseStatusException(HttpStatus.CONFLICT, message);
  }

  public record EventCommand(String name, Instant startsAt, String venue, int capacity, long priceCents) {}
  public record EventView(String id, String organizerId, String name, Instant startsAt,
      String venue, int capacity, long priceCents, String status) {}
}
