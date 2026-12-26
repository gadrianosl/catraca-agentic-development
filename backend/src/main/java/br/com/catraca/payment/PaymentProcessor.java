package br.com.catraca.payment;

import br.com.catraca.tickets.TicketPurchaseRequestedEvent;
import org.springframework.stereotype.Service;

@Service
public class PaymentProcessor {
  private final PaymentGateway gateway;
  private final TicketPaymentService tickets;

  public PaymentProcessor(PaymentGateway gateway, TicketPaymentService tickets) {
    this.gateway = gateway;
    this.tickets = tickets;
  }

  public void process(TicketPurchaseRequestedEvent request) {
    PaymentGateway.PaymentDecision decision = gateway.authorize(request.cardLastFour());
    tickets.complete(request.ticketId(), decision.outcome());
  }
}
