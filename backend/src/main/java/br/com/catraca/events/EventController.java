package br.com.catraca.events;

import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EventController {
  private final EventService events;
  public EventController(EventService events) { this.events = events; }

  @GetMapping("/api/events")
  public List<EventService.EventView> published() { return events.listPublished(); }

  @GetMapping("/api/organizer/events")
  public List<EventService.EventView> mine(Principal principal) { return events.listMine(principal.getName()); }

  @PostMapping("/api/organizer/events")
  @ResponseStatus(HttpStatus.CREATED)
  public EventService.EventView create(Principal principal, @RequestBody EventService.EventCommand command) {
    return events.create(principal.getName(), command);
  }

  @GetMapping("/api/organizer/events/{id}")
  public EventService.EventView get(Principal principal, @PathVariable String id) {
    return events.getMine(principal.getName(), id);
  }

  @PutMapping("/api/organizer/events/{id}")
  public EventService.EventView update(Principal principal, @PathVariable String id,
      @RequestBody EventService.EventCommand command) {
    return events.update(principal.getName(), id, command);
  }

  @PostMapping("/api/organizer/events/{id}/publish")
  public EventService.EventView publish(Principal principal, @PathVariable String id) {
    return events.publish(principal.getName(), id);
  }

  @PostMapping("/api/organizer/events/{id}/cancel")
  public EventService.EventView cancel(Principal principal, @PathVariable String id) {
    return events.cancel(principal.getName(), id);
  }
}