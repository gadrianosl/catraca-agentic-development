package br.com.catraca.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(properties = "payment.simulator.enabled=false")
class EventDashboardServiceIntegrationTest {
  @Autowired JdbcTemplate jdbc;
  @Autowired EventDashboardService dashboard;

  private final String organizerId = UUID.randomUUID().toString();
  private final String organizerEmail = "dashboard-" + organizerId + "@catraca.local";
  private String eventId;

  @BeforeEach
  void setUp() {
    jdbc.update("""
      INSERT INTO app_user (id, name, email, password_hash, role)
      VALUES (?, 'Dashboard Organizer', ?, 'not-used', 'ORGANIZER')
      """, organizerId, organizerEmail);
    eventId = UUID.randomUUID().toString();
    jdbc.update("""
      INSERT INTO event (id, organizer_id, name, starts_at, venue, capacity, price_cents, status)
      VALUES (?, ?, 'Dashboard Event', ?, 'Venue', 20, 15000, 'published')
      """, eventId, organizerId, Timestamp.from(Instant.now().plusSeconds(3600)));
  }

  @AfterEach
  void cleanUp() {
    jdbc.update("DELETE FROM ticket WHERE event_id = ?", eventId);
    jdbc.update("DELETE FROM event WHERE id = ?", eventId);
    jdbc.update("DELETE FROM app_user WHERE id = ?", organizerId);
  }

  @Test
  void aggregatesAllTicketStatesUsingCapturedPriceAndCheckInFlag() {
    ticket("confirmed", 10000, false);
    ticket("confirmed", 12500, true);
    ticket("pending", 14000, false);
    ticket("declined", 15000, false);
    ticket("refunded", 16000, false);
    ticket("cancelled", 17000, false);

    EventDashboardService.DashboardView view = dashboard.getDashboard(eventId, organizerEmail);
    assertEquals(2, view.confirmed());
    assertEquals(1, view.pending());
    assertEquals(1, view.checkIns());
    assertEquals(17, view.availableSeats());
    assertEquals(22500, view.revenueCents());
    assertEquals(1, view.refunded());
  }

  @Test
  void refundedTicketDoesNotContributeToRevenueOrConfirmed() {
    ticket("refunded", 20000, true);
    EventDashboardService.DashboardView view = dashboard.getDashboard(eventId, organizerEmail);
    assertEquals(0, view.confirmed());
    assertEquals(0, view.checkIns());
    assertEquals(0, view.revenueCents());
    assertEquals(1, view.refunded());
    assertEquals(20, view.availableSeats());
  }

  @Test
  void cancelledEventHasNoAvailableSeatsAndNoRevenueFromRefundedTickets() {
    ticket("refunded", 12000, false);
    jdbc.update("UPDATE event SET status = 'cancelled' WHERE id = ?", eventId);
    EventDashboardService.DashboardView view = dashboard.getDashboard(eventId, organizerEmail);
    assertEquals(0, view.availableSeats());
    assertEquals(0, view.revenueCents());
  }

  @Test
  void usesCapturedTicketPriceWhenEventPriceChanges() {
    ticket("confirmed", 9900, false);
    jdbc.update("UPDATE event SET price_cents = 50000 WHERE id = ?", eventId);
    assertEquals(9900, dashboard.getDashboard(eventId, organizerEmail).revenueCents());
  }

  @Test
  void emptyEventReturnsZeroIndicatorsAndFullCapacity() {
    EventDashboardService.DashboardView view = dashboard.getDashboard(eventId, organizerEmail);
    assertEquals(0, view.confirmed());
    assertEquals(0, view.pending());
    assertEquals(0, view.checkIns());
    assertEquals(20, view.availableSeats());
    assertEquals(0, view.revenueCents());
    assertEquals(0, view.refunded());
  }

  @Test
  void otherOrganizerCannotReadDashboard() {
    String otherId = UUID.randomUUID().toString();
    String otherEmail = "other-" + otherId + "@catraca.local";
    jdbc.update("""
      INSERT INTO app_user (id, name, email, password_hash, role)
      VALUES (?, 'Other Organizer', ?, 'not-used', 'ORGANIZER')
      """, otherId, otherEmail);
    try {
      assertThrows(ResponseStatusException.class,
        () -> dashboard.getDashboard(eventId, otherEmail));
    } finally {
      jdbc.update("DELETE FROM app_user WHERE id = ?", otherId);
    }
  }

  private void ticket(String status, long priceCents, boolean checkedIn) {
    jdbc.update("""
      INSERT INTO ticket (id, event_id, buyer_email, code, status, price_cents, checked_in)
      VALUES (?, ?, 'buyer@catraca.local', ?, ?, ?, ?)
      """, UUID.randomUUID().toString(), eventId, "CAT-" + UUID.randomUUID(),
      status, priceCents, checkedIn);
  }
}
