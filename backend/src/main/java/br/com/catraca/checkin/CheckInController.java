package br.com.catraca.checkin;

import java.security.Principal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CheckInController {
  private final CheckInService checkIns;
  public CheckInController(CheckInService checkIns) { this.checkIns = checkIns; }

  @PostMapping("/api/organizer/events/{eventId}/check-in")
  public CheckInService.CheckInResult checkIn(Principal principal,
      @PathVariable String eventId, @Valid @RequestBody CheckInRequest request) {
    return checkIns.checkIn(eventId, request.code(), principal.getName());
  }

  public record CheckInRequest(@NotBlank String code) {}
}
