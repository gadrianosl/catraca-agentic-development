# F06 — Contrato de avaliação

## Pré-requisitos
Ambiente iniciado; evento conhecido; tickets web/API em estados variados.

## Itens verificáveis
| ID | Verificação | Resultado esperado |
|---|---|---|
| C01 | Criar mix confirmed/pending/declined/refunded/cancelled | Contadores conforme definição |
| C02 | Ticket confirmed checkedIn | Conta em Confirmados e Check-ins |
| C03 | Ticket refunded | Estornados +1; não entra em receita/confirmados |
| C04 | Alterar preço após compra | Receita usa preço capturado |
| C05 | Evento cancelado | Vagas disponíveis = zero |
| C06 | Compra via API | Atualiza os mesmos indicadores |
| C07 | Participante/visitante/outro organizador acessa painel | Acesso negado |
| C08 | Comparar painel com conjunto conhecido | Todos os seis valores coincidem |

## Mapeamento PRD
- F06-A01 → C01, C02
- F06-A02 → C01, C05
- F06-A03 → C03, C04
- F06-A04 → C03
- F06-A05 cross F06 com F03/F04/F05/F07 → C01–C08

## Evidências
Registrar conjunto de tickets com status/preço/checkedIn e resposta do painel; demonstrar cálculo independente.