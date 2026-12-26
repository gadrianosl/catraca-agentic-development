package br.com.catraca.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

class EventServiceTest {
  private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
  private final EventService service = new EventService(jdbc);

  @Test
  void rejectsEventWithPastStartBeforeDatabaseAccess() {
    ResponseStatusException exception = assertThrows(ResponseStatusException.class,
      () -> service.create("organizador.a@catraca.local",
        new EventService.EventCommand("Show", Instant.now().minusSeconds(60), "Arena", 100, 5000)));
    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    verifyNoInteractions(jdbc);
  }

  @Test
  void rejectsBlankNameBeforeDatabaseAccess() {
    ResponseStatusException exception = assertThrows(ResponseStatusException.class,
      () -> service.create("organizador.a@catraca.local",
        new EventService.EventCommand("  ", Instant.now().plusSeconds(3600), "Arena", 100, 5000)));
    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    verifyNoInteractions(jdbc);
  }

  @Test
  void rejectsZeroCapacityBeforeDatabaseAccess() {
    ResponseStatusException exception = assertThrows(ResponseStatusException.class,
      () -> service.create("organizador.a@catraca.local",
        new EventService.EventCommand("Show", Instant.now().plusSeconds(3600), "Arena", 0, 5000)));
    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    verifyNoInteractions(jdbc);
  }

  @Test
  void rejectsNonPositivePriceBeforeDatabaseAccess() {
    ResponseStatusException exception = assertThrows(ResponseStatusException.class,
      () -> service.create("organizador.a@catraca.local", new EventService.EventCommand(
        "Show", Instant.now().plusSeconds(3600), "Arena", 100, 0)));
    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    verifyNoInteractions(jdbc);
  }
}