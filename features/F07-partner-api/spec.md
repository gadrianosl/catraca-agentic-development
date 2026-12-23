# F07 — Spec: API de parceiros

## Autenticação
Todas as rotas exigem X-Api-Key. Ausente/inválida: HTTP 401 `{"error":"unauthorized"}`.

## Endpoints
### GET /api/partner/events
Somente eventos published e não cancelados. Campos: id (string), name, startsAt, priceCents, availableSeats.

### POST /api/partner/events/{eventId}/purchases
Body: buyerEmail, cardNumber. Ordem após autenticação:
1. Corpo/campo/e-mail/cartão inválido (cartão não tem 16 dígitos): 422 `{"error":"invalid_request"}`.
2. Evento inexistente, draft ou cancelado: 404 `{"error":"event_not_available"}`.
3. Sem vaga: 409 `{"error":"sold_out"}`.
Sucesso: 202 `{"ticketId":"...","code":"...","status":"pending"}`.

### GET /api/partner/tickets/{ticketId}
Retorna ticketId, code, eventId, status e checkedIn. Inexistente: 404 `{"error":"ticket_not_found"}`.

Compras API contam para lotação, painel, check-in e cancelamento como compras web. Não duplicar caso de uso de compra.