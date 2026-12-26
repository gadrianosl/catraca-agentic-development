package br.com.catraca.tickets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(properties = "payment.simulator.enabled=false")
class TicketPurchaseConcurrencyIntegrationTest {
  @Autowired JdbcTemplate jdbc;
  @Autowired TicketService tickets;

  private final String participantId = UUID.randomUUID().toString();
  private final String organizerId = UUID.randomUUID().toString();
  private final String participantEmail = "load-" + UUID.randomUUID() + "@catraca.local";
  private final List<String> eventIds = new ArrayList<>();

  @BeforeEach
  void createUsers() {
    jdbc.update("""
      INSERT INTO app_user (id, name, email, password_hash, role)
      VALUES (?, 'Load Test Participant', ?, 'not-used', 'PARTICIPANT')
      """, participantId, participantEmail);
    jdbc.update("""
      INSERT INTO app_user (id, name, email, password_hash, role)
      VALUES (?, 'Load Test Organizer', ?, 'not-used', 'ORGANIZER')
      """, organizerId, "organizer-" + organizerId + "@catraca.local");
  }

  @AfterEach
  void cleanUp() {
    for (String eventId : eventIds) {
      jdbc.update("DELETE FROM ticket WHERE event_id = ?", eventId);
      jdbc.update("DELETE FROM event WHERE id = ?", eventId);
    }
    jdbc.update("DELETE FROM app_user WHERE id IN (?, ?)", participantId, organizerId);
  }

  @Test
  void twoIndependentMixedChannelBurstsNeverOversellCapacityFive() throws Exception {
    assertBurstHasExactlyFiveWinners();
    assertBurstHasExactlyFiveWinners();
  }

  private void assertBurstHasExactlyFiveWinners() throws Exception {
    String eventId = UUID.randomUUID().toString();
    eventIds.add(eventId);
    jdbc.update("""
      INSERT INTO event (id, organizer_id, name, starts_at, venue, capacity, price_cents, status)
      VALUES (?, ?, 'Concurrency Test', ?, 'Test Venue', 5, 9900, 'published')
      """, eventId, organizerId, java.sql.Timestamp.from(Instant.now().plusSeconds(3600)));

    int requests = 30;
    CountDownLatch ready = new CountDownLatch(requests);
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService pool = Executors.newFixedThreadPool(requests);
    try {
      List<Future<Boolean>> futures = new ArrayList<>();
      for (int i = 0; i < requests; i++) {
        boolean partnerChannel = i % 2 != 0;
        futures.add(pool.submit(() -> {
          ready.countDown();
          if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Start barrier timed out");
          try {
            if (!partnerChannel) {
              tickets.purchase(eventId, participantEmail, "4111111111110001");
            } else {
              tickets.purchaseForPartner(eventId, "partner-buyer@example.com", "4111111111110001");
            }
            return true;
          } catch (ResponseStatusException error) {
            if (error.getStatusCode() == HttpStatus.CONFLICT) return false;
            throw error;
          }
        }));
      }
      assertTrue(ready.await(10, TimeUnit.SECONDS), "All purchase threads must be ready");
      start.countDown();

      int accepted = 0;
      int soldOut = 0;
      for (Future<Boolean> future : futures) {
        if (future.get(30, TimeUnit.SECONDS)) accepted++; else soldOut++;
      }
      assertEquals(5, accepted, "Only five purchases may reserve seats");
      assertEquals(25, soldOut, "The remaining requests must receive sold_out");
      Integer occupied = jdbc.queryForObject("""
        SELECT COUNT(*) FROM ticket WHERE event_id = ? AND status IN ('pending','confirmed')
        """, Integer.class, eventId);
      assertEquals(5, occupied);
    } finally {
      pool.shutdownNow();
    }
  }
}
