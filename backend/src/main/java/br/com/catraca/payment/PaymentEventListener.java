package br.com.catraca.payment;

import br.com.catraca.tickets.TicketPurchaseRequestedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@ConditionalOnProperty(name = "payment.simulator.enabled", havingValue = "true", matchIfMissing = true)
public class PaymentEventListener {
  private static final Logger log = LoggerFactory.getLogger(PaymentEventListener.class);
  private final PaymentProcessor processor;

  public PaymentEventListener(PaymentProcessor processor) { this.processor = processor; }

  @Async("paymentExecutor")
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onPurchaseRequested(TicketPurchaseRequestedEvent request) {
    try {
      processor.process(request);
    } catch (RuntimeException error) {
      log.error("Payment simulation failed for ticket {}", request.ticketId(), error);
    }
  }
}
