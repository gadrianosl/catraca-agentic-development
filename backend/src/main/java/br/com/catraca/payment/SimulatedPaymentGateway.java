package br.com.catraca.payment;

import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class SimulatedPaymentGateway implements PaymentGateway {
  private final long fastMinDelayMs;
  private final long fastMaxDelayMs;
  private final long slowMinDelayMs;
  private final long slowMaxDelayMs;

  public SimulatedPaymentGateway(
      @Value("${payment.simulator.fast-min-delay-ms:2000}") long fastMinDelayMs,
      @Value("${payment.simulator.fast-max-delay-ms:5000}") long fastMaxDelayMs,
      @Value("${payment.simulator.slow-min-delay-ms:30000}") long slowMinDelayMs,
      @Value("${payment.simulator.slow-max-delay-ms:40000}") long slowMaxDelayMs) {
    this.fastMinDelayMs = fastMinDelayMs;
    this.fastMaxDelayMs = fastMaxDelayMs;
    this.slowMinDelayMs = slowMinDelayMs;
    this.slowMaxDelayMs = slowMaxDelayMs;
  }

  @Override
  public PaymentDecision authorize(String cardLastFour) {
    boolean slow = "0003".equals(cardLastFour) || "0004".equals(cardLastFour);
    long min = slow ? slowMinDelayMs : fastMinDelayMs;
    long max = slow ? slowMaxDelayMs : fastMaxDelayMs;
    if (min < 0 || max < min) throw new IllegalStateException("Invalid payment simulator delay configuration");
    long delay = min == max ? min : ThreadLocalRandom.current().nextLong(min, max + 1);
    try {
      Thread.sleep(delay);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Payment simulation interrupted", interrupted);
    }

    boolean approved = "0001".equals(cardLastFour) || "0003".equals(cardLastFour);
    return new PaymentDecision(approved ? Outcome.APPROVED : Outcome.DECLINED);
  }
}
