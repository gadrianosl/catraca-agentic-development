# F02 — Spec: Gestão de eventos

## Objetivo
Permitir ao organizador criar, editar, publicar e cancelar seus próprios eventos, com página de gestão por URL e validação de estado.

## Modelo e regras
- Campos: id string, organizerId, name, startsAt, venue, capacity inteiro >= 1, priceCents inteiro > 0, status.
- Evento nasce `draft`.
- Somente `published` e não cancelado é público e comprável.
- startsAt deve estar no futuro na criação e edição.
- capacity não pode ficar menor que tickets pending + confirmed.
- Alteração de preço não altera o snapshot de preço de tickets anteriores.
- Cancelamento irreversível; somente evento publicado pode ser cancelado. Após cancelar, bloquear edição e republicação.
- Página de gestão tem URL própria.
- Toda operação carrega escopo do organizer autenticado (F01).

## Interfaces
F03 consome consulta de elegibilidade de compra e disponibilidade. F07 consome listagem publicada e disponível. F04/F05 dependem do estado de cancelamento.

## Decisões
- Dinheiro em centavos.
- ID string.
- Persistência de estado cancelado; não excluir evento.
- Validação de capacidade deve consultar estados que ocupam vaga em transação/concorrência coerente com F03.