package br.com.catraca.tickets;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TicketController {
  private final TicketService tickets;

  public TicketController(TicketService tickets) { this.tickets = tickets; }

  @GetMapping("/api/events/{eventId}/availability")
  public TicketService.Availability availability(@PathVariable String eventId) {
    return tickets.availability(eventId);
  }

  @PostMapping("/api/participant/events/{eventId}/purchase")
  public ResponseEntity<TicketService.TicketView> purchase(Principal principal,
      @PathVariable String eventId, @Valid @RequestBody PurchaseRequest request) {
    TicketService.TicketView ticket = tickets.purchase(eventId, principal.getName(), request.cardNumber());
    return ResponseEntity.status(HttpStatus.ACCEPTED).body(ticket);
  }

  @GetMapping("/api/participant/tickets")
  public java.util.List<TicketService.ParticipantTicketView> mine(Principal principal) {
    return tickets.listMine(principal.getName());
  }

  public record PurchaseRequest(@NotBlank @Pattern(regexp = "\\d{16}") String cardNumber) {}
}
