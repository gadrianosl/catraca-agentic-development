# F06 — Spec: Painel do evento

## Indicadores
- Confirmados: tickets confirmed, inclusive checkedIn.
- Pendentes: tickets pending.
- Check-ins: tickets confirmed com checkedIn.
- Vagas disponíveis: capacity - pending - confirmed; cancelado = zero.
- Receita: soma do priceCents capturado dos tickets confirmed.
- Estornados: tickets refunded.

Declined e cancelled não contam em ocupação, confirmados ou receita. Refunded não compõe receita. A agregação deriva dos tickets persistidos, sem contadores separados por canal. Somente organizador proprietário acessa o painel. Atualização em tempo real não é necessária.