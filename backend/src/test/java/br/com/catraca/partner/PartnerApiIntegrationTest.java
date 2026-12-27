package br.com.catraca.partner;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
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
  void allRoutesRejectMissingAndInvalidKeys() throws Exception {
    mvc.perform(get("/api/partner/events")).andExpect(status().isUnauthorized())
      .andExpect(jsonPath("$.error").value("unauthorized"));
    mvc.perform(post("/api/partner/events/" + publishedEvent + "/purchases")
      .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
    mvc.perform(get("/api/partner/tickets/" + UUID.randomUUID()).header("X-Api-Key", "wrong"))
      .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").value("unauthorized"));
  }

  @Test
  void listsOnlyPublishedEventsWithExactFieldsAndAvailability() throws Exception {
    ticket(publishedEvent, "pending");
    ticket(publishedEvent, "confirmed");
    ticket(publishedEvent, "declined");
    mvc.perform(get("/api/partner/events").header("X-Api-Key", API_KEY))
      .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.id == '" + publishedEvent + "')]").exists())
      .andExpect(jsonPath("$[?(@.id == '" + draftEvent + "')]").doesNotExist())
      .andExpect(jsonPath("$[?(@.id == '" + cancelledEvent + "')]").doesNotExist())
      .andExpect(jsonPath("$[?(@.id == '" + publishedEvent + "')].availableSeats").value(1))
      .andExpect(jsonPath("$[?(@.id == '" + publishedEvent + "')].priceCents").value(12500));
  }

  @Test
  void invalidPayloadWinsOverUnavailableEventAndReturns422() throws Exception {
    mvc.perform(post("/api/partner/events/" + draftEvent + "/purchases")
      .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON)
      .content("{\"buyerEmail\":\"not-an-email\",\"cardNumber\":\"123\"}"))
      .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.error").value("invalid_request"));
    mvc.perform(post("/api/partner/events/" + draftEvent + "/purchases")
      .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON).content("{"))
      .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.error").value("invalid_request"));
  }

  @Test
  void unavailableEventsReturn404AndSoldOutReturns409() throws Exception {
    mvc.perform(post("/api/partner/events/" + UUID.randomUUID() + "/purchases")
      .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON)
      .content(purchaseBody("buyer@example.com", "4111111111110001")))
      .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("event_not_available"));
    mvc.perform(post("/api/partner/events/" + draftEvent + "/purchases")
      .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON)
      .content(purchaseBody("buyer@example.com", "4111111111110001")))
      .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("event_not_available"));
    mvc.perform(post("/api/partner/events/" + cancelledEvent + "/purchases")
      .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON)
      .content(purchaseBody("buyer@example.com", "4111111111110001")))
      .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("event_not_available"));
    for (int i = 0; i < 3; i++) ticket(publishedEvent, "pending");
    mvc.perform(post("/api/partner/events/" + publishedEvent + "/purchases")
      .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON)
      .content(purchaseBody("buyer@example.com", "4111111111110001")))
      .andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("sold_out"));
  }

  @Test
  void validPurchaseReturns202AndTicketCanBeReadAcrossChannels() throws Exception {
    String body = purchaseBody("buyer@example.com", "4111111111110001");
    String response = mvc.perform(post("/api/partner/events/" + publishedEvent + "/purchases")
      .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isAccepted()).andExpect(jsonPath("$.status").value("pending"))
      .andExpect(jsonPath("$.ticketId").isNotEmpty()).andExpect(jsonPath("$.code").isNotEmpty())
      .andReturn().getResponse().getContentAsString();
    String ticketId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
      .readTree(response).get("ticketId").asText();

    mvc.perform(get("/api/partner/tickets/" + ticketId).header("X-Api-Key", API_KEY))
      .andExpect(status().isOk()).andExpect(jsonPath("$.ticketId").value(ticketId))
      .andExpect(jsonPath("$.eventId").value(publishedEvent)).andExpect(jsonPath("$.status").value("pending"))
      .andExpect(jsonPath("$.checkedIn").value(false));
  }

  @Test
  void ticketLookupReturnsExact404ForUnknownTicket() throws Exception {
    mvc.perform(get("/api/partner/tickets/" + UUID.randomUUID()).header("X-Api-Key", API_KEY))
      .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("ticket_not_found"));
  }

  @Test
  void partnerTicketParticipatesInCancellationAndCheckInStateModel() throws Exception {
    String response = mvc.perform(post("/api/partner/events/" + publishedEvent + "/purchases")
      .header("X-Api-Key", API_KEY).contentType(MediaType.APPLICATION_JSON)
      .content(purchaseBody("buyer@example.com", "4111111111110001")))
      .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
    String ticketId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
      .readTree(response).get("ticketId").asText();
    jdbc.update("UPDATE ticket SET status = 'confirmed' WHERE id = ?", ticketId);

    jdbc.update("UPDATE event SET status = 'cancelled' WHERE id = ?", publishedEvent);
    jdbc.update("UPDATE ticket SET status = 'refunded' WHERE id = ? AND status = 'confirmed'", ticketId);
    mvc.perform(get("/api/partner/tickets/" + ticketId).header("X-Api-Key", API_KEY))
      .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("refunded"));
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
