# F02 — Decisões de implementação

- IDs de evento são UUIDs serializados como string.
- O início é recebido e exposto em ISO-8601 (Instant); a validação rejeita valores não futuros.
- Dinheiro é persistido em centavos inteiros (price_cents).
- Eventos são criados em draft; somente draft pode ser publicado e somente published pode ser cancelado.
- Cancelamento é persistido como estado, nunca exclui o evento; edição de cancelado é bloqueada.
- Consultas de gestão fazem JOIN com app_user e filtram pelo e-mail do Principal autenticado e pelo papel ORGANIZER. O cliente nunca informa organizerId.
- Alterar capacidade consulta tickets pending + confirmed; não permite reduzir abaixo da ocupação. O preço do ticket histórico não é atualizado.
- GET /api/events lista apenas eventos published; rotas /api/organizer/** serão protegidas por papel na integração com F01.
- Compras, propagação de cancelamento para tickets e disponibilidade/availableSeats continuam pertencendo aos contratos de integração com F03/F04/F07.
