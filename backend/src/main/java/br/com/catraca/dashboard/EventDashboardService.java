package br.com.catraca.dashboard;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import br.com.catraca.security.OrganizerAccessService;

@Service
public class EventDashboardService {
  private final JdbcTemplate jdbc;
  private final OrganizerAccessService access;

  public EventDashboardService(JdbcTemplate jdbc, OrganizerAccessService access) {
    this.jdbc = jdbc;
    this.access = access;
  }

  public DashboardView getDashboard(String eventId, String organizerEmail) {
    access.requireOwnership(eventId, organizerEmail);
    List<DashboardView> results = jdbc.query("""
      SELECT e.id AS event_id,
             e.status AS event_status,
             e.capacity AS capacity,
             COALESCE(SUM(CASE WHEN t.status = 'confirmed' THEN 1 ELSE 0 END), 0) AS confirmed_count,
             COALESCE(SUM(CASE WHEN t.status = 'pending' THEN 1 ELSE 0 END), 0) AS pending_count,
             COALESCE(SUM(CASE WHEN t.status = 'confirmed' AND t.checked_in = TRUE THEN 1 ELSE 0 END), 0) AS check_in_count,
             COALESCE(SUM(CASE WHEN t.status = 'confirmed' THEN t.price_cents ELSE 0 END), 0) AS revenue_cents,
             COALESCE(SUM(CASE WHEN t.status = 'refunded' THEN 1 ELSE 0 END), 0) AS refunded_count
      FROM event e
      LEFT JOIN ticket t ON t.event_id = e.id
      WHERE e.id = ?
      GROUP BY e.id, e.status, e.capacity
      """, (rs, row) -> {
        long confirmed = rs.getLong("confirmed_count");
        long pending = rs.getLong("pending_count");
        long capacity = rs.getLong("capacity");
        long available = "cancelled".equals(rs.getString("event_status"))
          ? 0 : Math.max(0, capacity - pending - confirmed);
        return new DashboardView(rs.getString("event_id"), confirmed, pending,
          rs.getLong("check_in_count"), available, rs.getLong("revenue_cents"),
          rs.getLong("refunded_count"));
      }, eventId);
    if (results.isEmpty()) {
      // Ownership check already rejects absent/non-owned events; defensive fallback.
      throw new org.springframework.web.server.ResponseStatusException(
        org.springframework.http.HttpStatus.NOT_FOUND, "Event not found");
    }
    return results.get(0);
  }

  public record DashboardView(String eventId, long confirmed, long pending,
      long checkIns, long availableSeats, long revenueCents, long refunded) {}
}
