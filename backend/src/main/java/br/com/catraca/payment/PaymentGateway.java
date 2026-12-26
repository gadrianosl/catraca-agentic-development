package br.com.catraca.payment;

/** Adapter boundary for the external payment provider. */
public interface PaymentGateway {
  PaymentDecision authorize(String cardLastFour);

  enum Outcome { APPROVED, DECLINED }
  record PaymentDecision(Outcome outcome) {}
}
