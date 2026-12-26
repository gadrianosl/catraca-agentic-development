package br.com.catraca.checkin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(properties = "payment.simulator.enabled=false")
class CheckInServiceIntegrationTest {
  @Autowired JdbcTemplate jdbc;
  @Autowired CheckInService checkIns;

  private final String organizerId = UUID.randomUUID().toString();
  private final String organizerEmail = "checkin-" + organizerId + "@catraca.local";
  private String eventId;
  private String otherEventId;
  private String confirmedCode;
  private String pendingCode;
  private String declinedCode;

  @BeforeEach
  void setUp() {
    jdbc.update("""
      INSERT INTO app_user (id, name, email, password_hash, role)
      VALUES (?, 'Check-in Organizer', ?, 'not-used', 'ORGANIZER')
      """, organizerId, organizerEmail);
    eventId = createEvent("published");
    otherEventId = createEvent("published");
    confirmedCode = createTicket(eventId, "confirmed", false);
    pendingCode = createTicket(eventId, "pending", false);
    declinedCode = createTicket(eventId, "declined", false);
  }

  @AfterEach
  void cleanUp() {
    jdbc.update("DELETE FROM ticket WHERE event_id IN (?, ?)", eventId, otherEventId);
    jdbc.update("DELETE FROM event WHERE id IN (?, ?)", eventId, otherEventId);
    jdbc.update("DELETE FROM app_user WHERE id = ?", organizerId);
  }

  @Test
  void unknownCodeReturnsExactInvalidMessage() {
    assertEquals("Ingresso inválido para este evento",
      checkIns.checkIn(eventId, "NOT-A-CODE", organizerEmail).message());
  }

  @Test
  void codeFromAnotherEventIsInvalid() {
    String foreignCode = createTicket(otherEventId, "confirmed", false);
    assertEquals("Ingresso inválido para este evento",
      checkIns.checkIn(eventId, foreignCode, organizerEmail).message());
  }

  @Test
  void invalidCodeHasPrecedenceOverCancelledEvent() {
    setEventStatus(eventId, "cancelled");
    assertEquals("Ingresso inválido para este evento",
      checkIns.checkIn(eventId, "NOT-A-CODE", organizerEmail).message());
  }

  @Test
  void cancelledEventHasPrecedenceOverTicketStatus() {
    setEventStatus(eventId, "cancelled");
    assertEquals("Evento cancelado",
      checkIns.checkIn(eventId, confirmedCode, organizerEmail).message());
  }

  @Test
  void pendingAndDeclinedTicketsAreNotConfirmed() {
    assertEquals("Ingresso não confirmado",
      checkIns.checkIn(eventId, pendingCode, organizerEmail).message());
    assertEquals("Ingresso não confirmado",
      checkIns.checkIn(eventId, declinedCode, organizerEmail).message());
    assertFalse(isCheckedIn(pendingCode));
    assertFalse(isCheckedIn(declinedCode));
  }

  @Test
  void confirmedTicketIsCheckedInAndRepeatIsRejected() {
    CheckInService.CheckInResult first = checkIns.checkIn(eventId, confirmedCode, organizerEmail);
    assertEquals("Entrada liberada", first.message());
    assertTrue(first.checkedIn());
    assertTrue(isCheckedIn(confirmedCode));

    CheckInService.CheckInResult second = checkIns.checkIn(eventId, confirmedCode, organizerEmail);
    assertEquals("Ingresso já utilizado", second.message());
    assertFalse(second.checkedIn());
  }

  @Test
  void simultaneousAttemptsReleaseAtMostOneEntry() throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      Callable<String> attempt = () -> checkIns.checkIn(eventId, confirmedCode, organizerEmail).message();
      List<Future<String>> results = pool.invokeAll(List.of(attempt, attempt));
      long released = 0;
      for (Future<String> result : results) {
        if ("Entrada liberada".equals(result.get())) released++;
      }
      assertEquals(1, released);
      assertTrue(isCheckedIn(confirmedCode));
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void organizerCannotCheckInAnotherOrganizersEvent() {
    String otherOrganizerId = UUID.randomUUID().toString();
    String otherEmail = "other-" + otherOrganizerId + "@catraca.local";
    jdbc.update("""
      INSERT INTO app_user (id, name, email, password_hash, role)
      VALUES (?, 'Other Organizer', ?, 'not-used', 'ORGANIZER')
      """, otherOrganizerId, otherEmail);
    String foreignEvent = UUID.randomUUID().toString();
    jdbc.update("""
      INSERT INTO event (id, organizer_id, name, starts_at, venue, capacity, price_cents, status)
      VALUES (?, ?, 'Foreign Event', ?, 'Venue', 10, 1000, 'published')
      """, foreignEvent, otherOrganizerId, Timestamp.from(Instant.now().plusSeconds(3600)));
    try {
      org.junit.jupiter.api.Assertions.assertThrows(
        org.springframework.web.server.ResponseStatusException.class,
        () -> checkIns.checkIn(foreignEvent, "ANY", organizerEmail));
    } finally {
      jdbc.update("DELETE FROM event WHERE id = ?", foreignEvent);
      jdbc.update("DELETE FROM app_user WHERE id = ?", otherOrganizerId);
    }
  }

  private String createEvent(String status) {
    String id = UUID.randomUUID().toString();
    jdbc.update("""
      INSERT INTO event (id, organizer_id, name, starts_at, venue, capacity, price_cents, status)
      VALUES (?, ?, 'Check-in Event', ?, 'Venue', 10, 1000, ?)
      """, id, organizerId, Timestamp.from(Instant.now().plusSeconds(3600)), status);
    return id;
  }

  private String createTicket(String event, String status, boolean checkedIn) {
    String code = "CAT-" + UUID.randomUUID().toString().substring(0, 16).toUpperCase();
    jdbc.update("""
      INSERT INTO ticket (id, event_id, buyer_email, code, status, price_cents, checked_in)
      VALUES (?, ?, 'buyer@catraca.local', ?, ?, 1000, ?)
      """, UUID.randomUUID().toString(), event, code, status, checkedIn);
    return code;
  }

  private void setEventStatus(String id, String status) {
    jdbc.update("UPDATE event SET status = ? WHERE id = ?", status, id);
  }

  private boolean isCheckedIn(String code) {
    return Boolean.TRUE.equals(jdbc.queryForObject(
      "SELECT checked_in FROM ticket WHERE code = ?", Boolean.class, code));
  }
}
