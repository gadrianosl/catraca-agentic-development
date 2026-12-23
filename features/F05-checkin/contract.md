# F05 — Contrato de avaliação

## Pré-requisitos
Evento gerido pelo organizador autenticado; tickets pending/declined/confirmed/used; evento cancelável.

## Itens verificáveis
| ID | Verificação | Resultado esperado |
|---|---|---|
| F05-C01 | Código inexistente | “Ingresso inválido para este evento” |
| F05-C02 | Código válido de outro evento | “Ingresso inválido para este evento” |
| F05-C03 | Evento cancelado com código existente | “Evento cancelado” se campo presente |
| F05-C04 | Ticket pending ou declined | “Ingresso não confirmado” |
| F05-C05 | Ticket confirmed ainda não usado | “Entrada liberada”; checkedIn=true |
| F05-C06 | Repetir código já usado | “Ingresso já utilizado” |
| F05-C07 | Disparar duas tentativas simultâneas para mesmo ticket | No máximo uma “Entrada liberada” |
| F05-C08 | Organizador sem propriedade tentar check-in | Negado |
| F05-C09 | Ticket originado pela API parceira | Mesmo comportamento dos tickets web |

## Mapeamento PRD
- F05-A01 → C01, C02
- F05-A02 → C03
- F05-A03 → C04
- F05-A04 → C06
- F05-A05 → C05, C06
- F05-A06 → C01–C06 verificando precedência
- F05-A07 cross F05→F06 → C05 e leitura do contador do painel

## Evidências
Para cada situação, registrar código de teste, eventId, mensagem exata e estado checkedIn antes/depois. Não incluir dados pessoais desnecessários.