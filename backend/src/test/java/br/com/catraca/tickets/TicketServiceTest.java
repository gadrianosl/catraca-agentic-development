package br.com.catraca.tickets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;

class TicketServiceTest {
  private JdbcTemplate jdbc;
  private ApplicationEventPublisher events;
  private TicketService service;

  @BeforeEach
  void setUp() {
    jdbc = mock(JdbcTemplate.class);
    events = mock(ApplicationEventPublisher.class);
    service = new TicketService(jdbc, events);
  }

  @Test
  void rejectsCardThatDoesNotContainExactlySixteenDigitsBeforeDatabaseAccess() {
    ResponseStatusException error = assertThrows(ResponseStatusException.class,
      () -> service.purchase("event-1", "buyer@example.com", "1234-abcd"));

    assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    verify(jdbc, never()).query(anyString(), any(RowMapper.class), any());
    verify(jdbc, never()).update(anyString(), any(Object[].class));
    verify(events, never()).publishEvent(any(Object.class));
  }

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  void createsPendingTicketWithPriceSnapshotAndPublishesPurchaseRequest() throws Exception {
    String eventId = "event-1";
    String email = "buyer@example.com";
    String participantId = "participant-1";
    when(jdbc.query(contains("SELECT id FROM app_user"), any(RowMapper.class), eq(email)))
      .thenReturn(List.of(participantId));
    when(jdbc.query(contains("FOR UPDATE"), any(RowMapper.class), eq(eventId))).thenAnswer(call -> {
      RowMapper mapper = call.getArgument(1);
      ResultSet rs = mock(ResultSet.class);
      when(rs.getString("id")).thenReturn(eventId);
      when(rs.getString("status")).thenReturn("published");
      when(rs.getInt("capacity")).thenReturn(5);
      when(rs.getLong("price_cents")).thenReturn(12500L);
      return List.of(mapper.mapRow(rs, 0));
    });
    when(jdbc.queryForObject(contains("COUNT(*)"), eq(Integer.class), eq(eventId))).thenReturn(2);
    when(jdbc.update(contains("INSERT INTO ticket"), any(Object[].class))).thenReturn(1);

    TicketService.TicketView ticket = service.purchase(eventId, email, "4111111111110001");

    assertEquals(eventId, ticket.eventId());
    assertEquals("pending", ticket.status());
    assertEquals(12500L, ticket.priceCents());
    assertTrue(ticket.code().startsWith("CAT-"));
    verify(jdbc).query(contains("FOR UPDATE"), any(RowMapper.class), eq(eventId));
    verify(jdbc).update(contains("INSERT INTO ticket"), any(Object[].class));
    verify(events).publishEvent(any(TicketPurchaseRequestedEvent.class));
  }

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  void rejectsPurchaseWhenEventIsNotPublished() throws Exception {
    String eventId = "event-1";
    when(jdbc.query(contains("SELECT id FROM app_user"), any(RowMapper.class), eq("buyer@example.com")))
      .thenReturn(List.of("participant-1"));
    when(jdbc.query(contains("FOR UPDATE"), any(RowMapper.class), eq(eventId))).thenAnswer(call -> {
      RowMapper mapper = call.getArgument(1);
      ResultSet rs = mock(ResultSet.class);
      when(rs.getString("id")).thenReturn(eventId);
      when(rs.getString("status")).thenReturn("draft");
      when(rs.getInt("capacity")).thenReturn(5);
      when(rs.getLong("price_cents")).thenReturn(12500L);
      return List.of(mapper.mapRow(rs, 0));
    });

    ResponseStatusException error = assertThrows(ResponseStatusException.class,
      () -> service.purchase(eventId, "buyer@example.com", "4111111111110001"));

    assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    verify(jdbc, never()).update(contains("INSERT INTO ticket"), any(Object[].class));
    verify(events, never()).publishEvent(any(Object.class));
  }
}
