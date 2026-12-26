# F05 — Decisões de implementação

## Endpoint
`POST /api/organizer/events/{eventId}/check-in`
Body: `{"code":"CAT-..."}`
Resposta HTTP 200: `{"message":"...","checkedIn":true|false}`.

## Consistência
- A autorização de propriedade é verificada no servidor por `OrganizerAccessService`.
- O código é validado no contexto do eventId; código de outro evento é inválido.
- A linha do evento é bloqueada com `SELECT ... FOR UPDATE`, serializando check-ins do evento e concorrendo de forma segura com cancelamento e processamento de pagamento, que adotam a mesma ordem de lock.
- O ticket é lido sob lock e atualizado somente quando `status='confirmed' AND checked_in=FALSE`.
- Check-in altera somente `checked_in`; nunca altera status.
- A coluna `checked_in` já existe desde V1; não é necessária migration.

## Ordem R10
1. Código inexistente/de outro evento.
2. Evento cancelado.
3. Ticket diferente de confirmed.
4. Ticket já utilizado.
5. Entrada liberada e checked_in=true.

A validação de propriedade é uma precondição de segurança e ocorre antes de revelar dados do evento/ingresso.
