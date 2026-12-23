# F05 — Spec: Check-in

## Objetivo
Permitir ao organizador validar um código de ingresso na página de gestão do evento e registrar uso único.

## Ordem obrigatória de validação (R10)
1. Código não existe ou pertence a outro evento: “Ingresso inválido para este evento”.
2. Evento cancelado: “Evento cancelado”.
3. Ticket não confirmed: “Ingresso não confirmado”.
4. Ticket já utilizado: “Ingresso já utilizado”.
5. Caso contrário: “Entrada liberada” e marca checkedIn.

Se evento cancelado, a interface pode substituir o campo por “Evento cancelado”. Se campo permanecer, seguir a ordem acima.

## Segurança e consistência
- Somente organizador proprietário opera o check-in.
- Campo checkedIn separado do status.
- Marcação deve ser atômica para impedir duas liberações simultâneas.
- Compras de qualquer canal são válidas para check-in.
- Não aceitar ticket confirmado de outro evento.