package br.com.catraca.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.catraca.events.EventService;
import br.com.catraca.tickets.TicketService;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(properties = {
  "payment.simulator.enabled=true",
  "payment.simulator.fast-min-delay-ms=80",
  "payment.simulator.fast-max-delay-ms=80",
  "payment.simulator.slow-min-delay-ms=250",
  "payment.simulator.slow-max-delay-ms=250"
})
class PaymentFlowIntegrationTest {
  @Autowired JdbcTemplate jdbc;
  @Autowired TicketService tickets;
  @Autowired EventService events;
  @Autowired TicketPaymentService paymentService;

  private final String organizerId = UUID.randomUUID().toString();
  private final String participantId = UUID.randomUUID().toString();
  private final String organizerEmail = "payment-organizer-" + organizerId + "@catraca.local";
  private final String participantEmail = "payment-participant-" + participantId + "@catraca.local";
  private String eventId;

  @BeforeEach
  void setUp() {
    jdbc.update("""
      INSERT INTO app_user (id, name, email, password_hash, role)
      VALUES (?, 'Payment Organizer', ?, 'not-used', 'ORGANIZER')
      """, organizerId, organizerEmail);
    jdbc.update("""
      INSERT INTO app_user (id, name, email, password_hash, role)
      VALUES (?, 'Payment Participant', ?, 'not-used', 'PARTICIPANT')
      """, participantId, participantEmail);
    eventId = UUID.randomUUID().toString();
    jdbc.update("""
      INSERT INTO event (id, organizer_id, name, starts_at, venue, capacity, price_cents, status)
      VALUES (?, ?, 'Payment Test Event', ?, 'Payment Test Venue', 20, 12500, 'published')
      """, eventId, organizerId, Timestamp.from(Instant.now().plusSeconds(3600)));
  }

  @AfterEach
  void cleanUp() {
    jdbc.update("DELETE FROM ticket WHERE event_id = ?", eventId);
    jdbc.update("DELETE FROM event WHERE id = ?", eventId);
    jdbc.update("DELETE FROM app_user WHERE id IN (?, ?)", participantId, organizerId);
  }

  @Test
  void purchaseReturnsPendingAndFastApprovedCallbackConfirmsTicket() throws Exception {
    TicketService.TicketView created = tickets.purchase(eventId, participantEmail, "4111111111110001");
    assertEquals("pending", created.status(), "HTTP purchase result must not wait for the gateway");

    awaitStatus(created.id(), "confirmed", 2000);
    assertEquals("APPROVED", paymentOutcome(created.id()));
    assertNotNull(paymentProcessedAt(created.id()));
    assertFalse(paymentService.complete(created.id(), PaymentGateway.Outcome.DECLINED),
      "A repeated callback must not overwrite a terminal payment result");
    assertEquals("confirmed", status(created.id()));
  }

  @Test
  void suffix0002IsDeclined() throws Exception {
    TicketService.TicketView created = tickets.purchase(eventId, participantEmail, "4111111111110002");
    assertEquals("pending", created.status());
    awaitStatus(created.id(), "declined", 2000);
    assertEquals("DECLINED", paymentOutcome(created.id()));
  }

  @Test
  void slowApprovalCompletesAfterTheConfiguredDelay() throws Exception {
    long started = System.nanoTime();
    TicketService.TicketView created = tickets.purchase(eventId, participantEmail, "4111111111110003");
    assertEquals("pending", created.status());
    awaitStatus(created.id(), "confirmed", 3000);
    long elapsedMs = (System.nanoTime() - started) / 1_000_000;
    assertTrue(elapsedMs >= 200, "Slow card should not complete immediately");
  }

  @Test
  void suffix0004IsSlowAndDeclined() throws Exception {
    TicketService.TicketView created = tickets.purchase(eventId, participantEmail, "4111111111110004");
    awaitStatus(created.id(), "declined", 3000);
    assertEquals("DECLINED", paymentOutcome(created.id()));
  }

  @Test
  void anyOtherSuffixIsDeclined() throws Exception {
    TicketService.TicketView created = tickets.purchase(eventId, participantEmail, "4111111111111234");
    awaitStatus(created.id(), "declined", 2000);
  }

  @Test
  void lateSlowApprovalCannotReopenTicketAfterEventCancellation() throws Exception {
    TicketService.TicketView created = tickets.purchase(eventId, participantEmail, "4111111111110003");
    assertEquals("pending", created.status());

    events.cancel(organizerEmail, eventId);
    assertEquals("cancelled", status(created.id()));

    Thread.sleep(450);
    assertEquals("cancelled", status(created.id()));
    assertFalse(paymentService.complete(created.id(), PaymentGateway.Outcome.APPROVED));
    assertEquals("cancelled", status(created.id()));
  }

  @Test
  void cancellingEventRefundsConfirmedTickets() throws Exception {
    TicketService.TicketView created = tickets.purchase(eventId, participantEmail, "4111111111110001");
    awaitStatus(created.id(), "confirmed", 2000);

    events.cancel(organizerEmail, eventId);

    assertEquals("refunded", status(created.id()));
    assertFalse(paymentService.complete(created.id(), PaymentGateway.Outcome.APPROVED));
    assertEquals("refunded", status(created.id()));
  }

  private void awaitStatus(String ticketId, String expected, long timeoutMs) throws Exception {
    long deadline = System.nanoTime() + timeoutMs * 1_000_000;
    while (System.nanoTime() < deadline) {
      if (expected.equals(status(ticketId))) return;
      Thread.sleep(20);
    }
    assertEquals(expected, status(ticketId), "Ticket did not reach expected status before timeout");
  }

  private String status(String ticketId) {
    return jdbc.queryForObject("SELECT status FROM ticket WHERE id = ?", String.class, ticketId);
  }

  private String paymentOutcome(String ticketId) {
    return jdbc.queryForObject("SELECT payment_outcome FROM ticket WHERE id = ?", String.class, ticketId);
  }

  private Timestamp paymentProcessedAt(String ticketId) {
    return jdbc.queryForObject("SELECT payment_processed_at FROM ticket WHERE id = ?", Timestamp.class, ticketId);
  }
}
