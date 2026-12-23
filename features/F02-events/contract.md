# F02 — Contrato de avaliação

## Pré-requisitos
Seed com dois organizadores; usuário A autenticado. Banco vazio de eventos ou IDs novos.

## Itens verificáveis
| ID | Verificação | Resultado esperado |
|---|---|---|
| F02-C01 | Criar evento válido | Criado em draft |
| F02-C02 | Criar/editar com início passado | Rejeitado |
| F02-C03 | Draft na vitrine e GET partner events | Ausente |
| F02-C04 | Publicar evento | Presente na vitrine e API |
| F02-C05 | Reduzir capacidade abaixo de pending + confirmed | Rejeitado |
| F02-C06 | Aumentar capacidade e alterar preço | Aceitos; preço histórico de tickets inalterado |
| F02-C07 | Organizador B abrir URL de gestão de A | Sem dados do evento |
| F02-C08 | Cancelar evento publicado | Estado cancelado; fora da vitrine/API; edição/publicação bloqueadas |
| F02-C09 | Tentar comprar draft/cancelled via serviço consumidor | Não cria ticket |

## Mapeamento PRD
- F02-A01 → C01, C02
- F02-A02 → C03, C04
- F02-A03 → C05, C06
- F02-A04 → C07 e URL de gestão individual
- F02-A05 → C08
- F02-A06 cross F02→F03 → C09
- F02-A07 cross F02→F07 → C03, C04 (validar availableSeats)

## Evidências exigidas
HTTP request/response, registros persistidos relevantes e screenshots da vitrine/gestão quando necessários. Avaliador independente informa commit e modelo.