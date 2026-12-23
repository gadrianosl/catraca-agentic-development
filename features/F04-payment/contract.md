# F04 — Contrato de avaliação

## Pré-requisitos
Ambiente iniciado; evento publicado; ferramenta para consultar status de ticket.

## Itens verificáveis
| ID | Verificação | Resultado esperado |
|---|---|---|
| F04-C01 | Cartão termina 0001 | confirmed em 2–5 s |
| F04-C02 | Cartão termina 0002 | declined em 2–5 s |
| F04-C03 | Cartão termina 0003 | confirmed após 30–40 s |
| F04-C04 | Cartão termina 0004 | declined após 30–40 s |
| F04-C05 | Outro sufixo | declined em 2–5 s |
| F04-C06 | Observar resposta de compra | Ticket pending retornado antes da resposta gateway |
| F04-C07 | Repetir callback/processamento | Não muda estado terminal nem duplica efeitos |
| F04-C08 | Cancelar evento com ticket confirmed e outro pending | confirmed → refunded; pending → cancelled em até 10 s |
| F04-C09 | Aguardar resposta tardia do ticket lento | Continua cancelled; status não é sobrescrito |
| F04-C10 | Consultar painel após refund | Receita exclui ticket e Estornados inclui ticket |

## Mapeamento PRD
- F04-A01 → C01–C05
- F04-A02 → C01, C02
- F04-A03 → C07
- F04-A04 cross F04→F02 → C08, C09
- F04-A05 cross F04→F06 → C10

## Evidências
Registrar horário da criação, resposta HTTP inicial, timestamps das transições e consulta final do ticket. Sanitizar cartão; armazenar somente final/marcador necessário.