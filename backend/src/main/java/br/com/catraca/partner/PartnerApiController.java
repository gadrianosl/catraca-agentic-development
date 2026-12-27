package br.com.catraca.partner;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/partner")
public class PartnerApiController {
  private final PartnerApiService partnerApi;

  public PartnerApiController(PartnerApiService partnerApi) { this.partnerApi = partnerApi; }

  @GetMapping("/events")
  public List<PartnerApiService.PartnerEventView> events() {
    return partnerApi.listEvents();
  }

  @PostMapping("/events/{eventId}/purchases")
  public ResponseEntity<PartnerApiService.PartnerPurchaseView> purchase(
      @PathVariable String eventId, @RequestBody(required = false) PartnerApiService.PurchaseRequest request) {
    return ResponseEntity.status(HttpStatus.ACCEPTED).body(partnerApi.purchase(eventId, request));
  }

  @GetMapping("/tickets/{ticketId}")
  public PartnerApiService.PartnerTicketView ticket(@PathVariable String ticketId) {
    return partnerApi.getTicket(ticketId);
  }
}
