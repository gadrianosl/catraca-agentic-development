package br.com.catraca.tickets;

/** Published after the purchase transaction commits; F04 consumes it to simulate the gateway. */
public record TicketPurchaseRequestedEvent(String ticketId, String cardLastFour) {}
