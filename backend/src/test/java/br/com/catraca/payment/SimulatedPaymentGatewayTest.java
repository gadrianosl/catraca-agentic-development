package br.com.catraca.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SimulatedPaymentGatewayTest {
  private final SimulatedPaymentGateway gateway = new SimulatedPaymentGateway(0, 0, 0, 0);

  @Test void suffix0001IsApproved() {
    assertEquals(PaymentGateway.Outcome.APPROVED, gateway.authorize("0001").outcome());
  }

  @Test void suffix0002IsDeclined() {
    assertEquals(PaymentGateway.Outcome.DECLINED, gateway.authorize("0002").outcome());
  }

  @Test void suffix0003IsApproved() {
    assertEquals(PaymentGateway.Outcome.APPROVED, gateway.authorize("0003").outcome());
  }

  @Test void suffix0004IsDeclined() {
    assertEquals(PaymentGateway.Outcome.DECLINED, gateway.authorize("0004").outcome());
  }

  @Test void anyOtherSuffixIsDeclined() {
    assertEquals(PaymentGateway.Outcome.DECLINED, gateway.authorize("1234").outcome());
  }
}
