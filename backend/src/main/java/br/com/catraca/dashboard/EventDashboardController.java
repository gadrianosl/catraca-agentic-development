package br.com.catraca.dashboard;

import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EventDashboardController {
  private final EventDashboardService dashboard;
  public EventDashboardController(EventDashboardService dashboard) { this.dashboard = dashboard; }

  @GetMapping("/api/organizer/events/{eventId}/dashboard")
  public EventDashboardService.DashboardView dashboard(Principal principal,
      @PathVariable String eventId) {
    return dashboard.getDashboard(eventId, principal.getName());
  }
}
