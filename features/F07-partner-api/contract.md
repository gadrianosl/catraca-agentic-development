# F07 — Contrato de avaliação

## Pré-requisitos
Ambiente iniciado; chave de parceiro de desenvolvimento no README; eventos/tickets de teste.

## Itens verificáveis
| ID | Verificação | Resultado esperado |
|---|---|---|
| C01 | Cada rota sem X-Api-Key | 401 unauthorized |
| C02 | Cada rota com chave errada | 401 unauthorized |
| C03 | GET events | Somente publicados não cancelados, campos/tipos certos |
| C04 | Conferir availableSeats | Capacidade - pending - confirmed; cancelados ausentes |
| C05 | POST com payload inválido e chave válida | 422 invalid_request |
| C06 | POST para evento inexistente/draft/cancelado | 404 event_not_available |
| C07 | POST sem vaga | 409 sold_out |
| C08 | POST válido | 202 com ticketId, code e pending |
| C09 | GET ticket válido web e API | Campos exatos, status e checkedIn |
| C10 | GET ticket inexistente | 404 ticket_not_found |
| C11 | Compras web/API disputam vagas | Capacidade nunca excedida |
| C12 | Cancelar evento com tickets de API | Tickets transitam conforme R11 |

## Mapeamento PRD
- F07-A01 → C01, C02
- F07-A02 → C03, C04
- F07-A03 → C05, C06, C07
- F07-A04 → C08
- F07-A05 → C09, C10
- F07-A06 → C11, C12
- F07-A07 → C03, C08, C09

## Evidências
Guardar curl e respostas HTTP de todos os casos. Concorrência: registrar contagem de 202/409 e repetir com eventos novos.