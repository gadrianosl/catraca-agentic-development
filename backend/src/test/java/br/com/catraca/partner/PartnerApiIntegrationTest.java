package br.com.catraca.partner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.catraca.events.EventService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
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
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "payment.simulator.enabled=false")
@AutoConfigureMockMvc
class PartnerApiIntegrationTest {
  private static final String API_KEY = "integration-partner-key";

  @Autowired MockMvc mvc;
  @Autowired JdbcTemplate jdbc;
  @Autowired PasswordEncoder encoder;
  @Autowired ObjectMapper mapper;
  @Autowired EventService events;

  private final String organizerId = UUID.randomUUID().toString();
  private final String organizerEmail = "partner-owner-" + organizerId + "@catraca.local";
  private String publishedEvent;
  private String draftEvent;
  private String cancelledEvent;
  private String apiKeyId;

  @BeforeEach
  void setUp() {
    apiKeyId = UUID.randomUUID().toString();
    jdbc.update("INSERT INTO partner_api_key (id, name, key_hash, active) VALUES (?, ?, ?, TRUE)",
      apiKeyId, "test-" + apiKeyId, encoder.encode(API_KEY));
    jdbc.update("""
      INSERT INTO app_user (id, name, email, password_hash, role)
      VALUES (?, 'Partner Owner', ?, 'not-used', 'ORGANIZER')
      """, organizerId, organizerEmail);
    publishedEvent = event("published", 3);
    draftEvent = event("draft", 3);
    cancelledEvent = event("cancelled", 3);
  }

  @AfterEach
  void cleanUp() {
    jdbc.update("DELETE FROM ticket WHERE event_id IN (?, ?, ?)", publishedEvent, draftEvent, cancelledEvent);
    jdbc.update("DELETE FROM event WHERE id IN (?, ?, ?)", publishedEvent, draftEvent, cancelledEvent);
    jdbc.update("DELETE FROM app_user WHERE id = ?", organizerId);
    jdbc.update("DELETE FROM partner_api_key WHERE id = ?", apiKeyId);
  }

  @Test
  void everyRouteRejectsMissingAndInvalidKeys() throws Exception {
    mvc.perform(get("/api/partner/events")).andExpect(status().isUnauthorized())
      .andExpect(jsonPath("$.error").value("unauthorized"));
    mvc.perform(get("/api/partner/events").header("X-Api-Key", "wrong"))
      .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").value("unauthorized"));

    mvc.perform(post("/api/partner/events/" + publishedEvent + "/purchases")
      .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
    mvc.perform(post("/api/partner/events/" + publishedEvent + "/purchases")
      .header("X-Api-Key", "wrong").contentType(MediaType.APPLICATION_JSON).content("{}"))
      .andExpect(status().isUnauthorized());

    mvc.perform(get("/api/partner/tickets/" + UUID.randomUUID())).andExpect(status().isUnauthorized());
    mvc.perform(get("/api/partner/tickets/" + UUID.randomUUID()).header("X-Api-Key", "wrong"))
      .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").value("unauthorized"));
  }

  @Test
  void listsOnlyPublishedEventsAndCalculatesAvailableSeatsFromOccupiedTickets() throws Exception {
    ticket(publishedEvent, "pending");
    ticket(publishedEvent, "confirmed");
    ticket(publishedEvent, "declined");

    String body = mvc.perform(get("/api/partner/events").header("X-Api-Key", API_KEY))
      .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    JsonNode events = mapper.readTree(body);
    JsonNode selected = null;
    for (JsonNode event : events) if (publishedEvent.equals(event.get("id").asText())) selected = event;
    assertNotNull(selected);
    assertEquals(1, selected.get("availableSeats").asInt());
    assertEquals(12500, selected.get("priceCents").asLong());
    assertTrue(selected.has("startsAt"));
    assertEquals(5, selected.size());
    for (JsonNode event : events) {
      assertTrue(!draftEvent.equals(event.get("id").asText()));
      assertTrue(!cancelledEvent.equals(event.get("id").asText()));
    }
  }

  @Test
  void validatesPayloadBeforeCheckingEventAndMapsMalformedJsonTo422() throws Exception {
    mvc.perform(post("/api/partner/events/" + draftEvent + "/purchases")
      .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON)
      .content(purchaseBody("not-an-email", "123")))
      .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.error").value("invalid_request"));
    mvc.perform(post("/api/partner/events/" + draftEvent + "/purchases")
      .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON).content("{"))
      .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.error").value("invalid_request"));
  }

  @Test
  void unavailableEventsReturn404AndSoldOutReturns409() throws Exception {
    assertPurchaseError(UUID.randomUUID().toString(), "buyer@example.com", "4111111111110001", 404, "event_not_available");
    assertPurchaseError(draftEvent, "buyer@example.com", "4111111111110001", 404, "event_not_available");
    assertPurchaseError(cancelledEvent, "buyer@example.com", "4111111111110001", 404, "event_not_available");
    for (int i = 0; i < 3; i++) ticket(publishedEvent, "pending");
    assertPurchaseError(publishedEvent, "buyer@example.com", "4111111111110001", 409, "sold_out");
  }

  @Test
  void validPartnerPurchaseReturns202AndTicketCanBeRead() throws Exception {
    String response = mvc.perform(post("/api/partner/events/" + publishedEvent + "/purchases")
      .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON)
      .content(purchaseBody("buyer@example.com", "4111111111110001")))
      .andExpect(status().isAccepted()).andExpect(jsonPath("$.status").value("pending"))
      .andExpect(jsonPath("$.ticketId").isNotEmpty()).andExpect(jsonPath("$.code").isNotEmpty())
      .andReturn().getResponse().getContentAsString();
    String ticketId = mapper.readTree(response).get("ticketId").asText();

    mvc.perform(get("/api/partner/tickets/" + ticketId).header("X-Api-Key", API_KEY))
      .andExpect(status().isOk()).andExpect(jsonPath("$.ticketId").value(ticketId))
      .andExpect(jsonPath("$.eventId").value(publishedEvent)).andExpect(jsonPath("$.status").value("pending"))
      .andExpect(jsonPath("$.checkedIn").value(false));
  }

  @Test
  void partnerCanReadTicketCreatedByWebChannel() throws Exception {
    String ticketId = UUID.randomUUID().toString();
    String code = "CAT-" + UUID.randomUUID();
    jdbc.update("""
      INSERT INTO ticket (id, event_id, buyer_email, code, status, price_cents, checked_in)
      VALUES (?, ?, 'web-buyer@example.com', ?, 'confirmed', 12500, TRUE)
      """, ticketId, publishedEvent, code);

    mvc.perform(get("/api/partner/tickets/" + ticketId).header("X-Api-Key", API_KEY))
      .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(code))
      .andExpect(jsonPath("$.status").value("confirmed")).andExpect(jsonPath("$.checkedIn").value(true));
  }

  @Test
  void unknownTicketReturnsExact404() throws Exception {
    mvc.perform(get("/api/partner/tickets/" + UUID.randomUUID()).header("X-Api-Key", API_KEY))
      .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("ticket_not_found"));
  }

  @Test
  void partnerPurchaseParticipatesInEventCancellation() throws Exception {
    String response = mvc.perform(post("/api/partner/events/" + publishedEvent + "/purchases")
      .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON)
      .content(purchaseBody("buyer@example.com", "4111111111110001")))
      .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
    String ticketId = mapper.readTree(response).get("ticketId").asText();
    jdbc.update("UPDATE ticket SET status = 'confirmed' WHERE id = ?", ticketId);

    events.cancel(organizerEmail, publishedEvent);
    mvc.perform(get("/api/partner/tickets/" + ticketId).header("X-Api-Key", API_KEY))
      .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("refunded"));
  }

  @Test
  void thirtyConcurrentPartnerRequestsNeverExceedFiveSeats() throws Exception {
    String loadEvent = event("published", 5);
    int requestCount = 30;
    CountDownLatch ready = new CountDownLatch(requestCount);
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService pool = Executors.newFixedThreadPool(requestCount);
    try {
      List<Future<Integer>> futures = new ArrayList<>();
      for (int i = 0; i < requestCount; i++) {
        futures.add(pool.submit(() -> {
          ready.countDown();
          if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Start barrier timed out");
          return mvc.perform(post("/api/partner/events/" + loadEvent + "/purchases")
            .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON)
            .content(purchaseBody("load@example.com", "4111111111110001")))
            .andReturn().getResponse().getStatus();
        }));
      }
      assertTrue(ready.await(10, TimeUnit.SECONDS), "All requests must be ready");
      start.countDown();
      int accepted = 0;
      int soldOut = 0;
      for (Future<Integer> future : futures) {
        int response = future.get(30, TimeUnit.SECONDS);
        if (response == 202) accepted++;
        else if (response == 409) soldOut++;
        else throw new AssertionError("Unexpected HTTP status: " + response);
      }
      assertEquals(5, accepted);
      assertEquals(25, soldOut);
      Integer occupied = jdbc.queryForObject(
        "SELECT COUNT(*) FROM ticket WHERE event_id = ? AND status IN ('pending','confirmed')",
        Integer.class, loadEvent);
      assertEquals(5, occupied);
    } finally {
      pool.shutdownNow();
      jdbc.update("DELETE FROM ticket WHERE event_id = ?", loadEvent);
      jdbc.update("DELETE FROM event WHERE id = ?", loadEvent);
    }
  }

  private void assertPurchaseError(String eventId, String email, String card,
      int expectedStatus, String expectedError) throws Exception {
    mvc.perform(post("/api/partner/events/" + eventId + "/purchases")
      .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON)
      .content(purchaseBody(email, card)))
      .andExpect(status().is(expectedStatus)).andExpect(jsonPath("$.error").value(expectedError));
  }

  private String event(String state, int capacity) {
    String id = UUID.randomUUID().toString();
    jdbc.update("""
      INSERT INTO event (id, organizer_id, name, starts_at, venue, capacity, price_cents, status)
      VALUES (?, ?, 'Partner Test', ?, 'Partner Venue', ?, 12500, ?)
      """, id, organizerId, Timestamp.from(Instant.now().plusSeconds(3600)), capacity, state);
    return id;
  }

  private void ticket(String eventId, String state) {
    jdbc.update("""
      INSERT INTO ticket (id, event_id, buyer_email, code, status, price_cents)
      VALUES (?, ?, 'buyer@example.com', ?, ?, 12500)
      """, UUID.randomUUID().toString(), eventId, "CAT-" + UUID.randomUUID(), state);
  }

  private String purchaseBody(String email, String card) {
    return "{\"buyerEmail\":\"" + email + "\",\"cardNumber\":\"" + card + "\"}";
  }
}
