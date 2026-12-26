# F04 — Decisões de implementação

## ADR-F04-001 — Gateway assíncrono após commit
- A compra publica `TicketPurchaseRequestedEvent` na mesma transação que cria o ticket.
- O listener usa `@TransactionalEventListener(AFTER_COMMIT)` e `@Async`, de modo que a resposta HTTP não espera o gateway.
- O gateway recebe somente os quatro últimos dígitos e o identificador do ticket; não recebe nem persiste o PAN completo.
- Os delays padrão permanecem em 2–5 s para cartões rápidos e 30–40 s para cartões lentos. Propriedades configuráveis permitem testes acelerados.
- A transição é condicional e idempotente: apenas ticket `pending` de evento `published` pode ir para `confirmed` ou `declined`.

## ADR-F04-002 — Cancelamento serializado com resposta do gateway
- A conclusão do pagamento e o cancelamento bloqueiam primeiro a linha do evento.
- Cancelar evento converte tickets `pending` em `cancelled` e `confirmed` em `refunded`.
- Resposta do gateway recebida após o cancelamento não pode alterar estado terminal.
- A serialização usa a mesma ordem de locks (evento antes de ticket) para reduzir deadlocks.

## Limitação operacional
O simulador usa eventos assíncronos em memória, não uma outbox durável. Uma queda do processo entre o commit da compra e o consumo do evento pode exigir reprocessamento operacional; não há gateway real nem cobrança financeira.
