# F03 — Decisões de implementação

## ADR-F03-001 — Serialização da reserva por linha do evento

- **Decisão:** usar InnoDB row lock na linha de `event` com `SELECT ... FOR UPDATE` dentro da mesma transação que conta tickets ocupantes e insere o ticket `pending`.
- **Motivo:** todas as compras (web e API de parceiros) convergem para o mesmo serviço e bloqueiam a mesma linha do evento. Isso impede que duas transações observem simultaneamente a última vaga como disponível.
- **Ocupação:** estados `pending` e `confirmed`; `declined`, `cancelled` e `refunded` liberam vaga.
- **Preço:** snapshot de `event.price_cents` gravado no ticket no momento da compra.
- **Cartão:** validar 16 dígitos, persistir somente os quatro últimos dígitos para simulação F04; nunca persistir o número completo.
- **Integração F04:** publicar `TicketPurchaseRequestedEvent` dentro da transação; o consumidor de pagamento deve usar `@TransactionalEventListener(AFTER_COMMIT)` e atualizar apenas tickets ainda `pending`.
- **Limite conhecido:** a atomicidade precisa ser comprovada contra MySQL real com o teste concorrente do contrato; teste unitário isolado não comprova o comportamento do lock.
