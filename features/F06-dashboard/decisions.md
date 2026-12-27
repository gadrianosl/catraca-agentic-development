# F06 — Decisões de implementação

- Endpoint: `GET /api/organizer/events/{eventId}/dashboard`.
- Propriedade validada no servidor com `OrganizerAccessService`; a autorização de rota exige papel ORGANIZER.
- Uma única consulta agregada lê os tickets persistidos, sem contadores duplicados por canal.
- Confirmados: status `confirmed`, inclusive check-in realizado.
- Pendentes: status `pending`.
- Check-ins: `confirmed AND checked_in=TRUE`.
- Vagas: `capacity - pending - confirmed`, limitado a zero; evento cancelado retorna zero.
- Receita: soma do `price_cents` capturado nos tickets `confirmed`.
- Estornados: status `refunded`; não compõem confirmados, ocupação ou receita.
- Declined e cancelled são ignorados nas métricas financeiras e de ocupação.
- F06-C06 será verificado após integração com F07; o modelo de consulta já é independente do canal.
