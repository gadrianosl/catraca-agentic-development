# F03 — Contrato de avaliação

## Pré-requisitos
Ambiente completo; participante seed e organizador seed; gateway simulado. Evento publicado com capacidade conhecida.

## Itens verificáveis
| ID | Verificação | Resultado esperado |
|---|---|---|
| F03-C01 | Comprar evento publicado com cartão válido | HTTP/UI retorna sem esperar gateway; ticket pending |
| F03-C02 | Cartão com tamanho diferente de 16 | Rejeitado e nenhum ticket criado |
| F03-C03 | Consultar disponibilidade com ticket pending | Vaga já consumida |
| F03-C04 | Gateway recusa compra | Ticket declined; vaga liberada |
| F03-C05 | Capacidade esgotada | UI “Ingressos esgotados”; serviço sinaliza sold_out |
| F03-C06 | Disparar 30 compras simultâneas, capacity 5 | Exatamente 5 respostas 202 e 25 respostas 409 |
| F03-C07 | Repetir C06 em outro evento novo | Mesmo resultado; repetir várias vezes durante desenvolvimento |
| F03-C08 | Participante consultar Meus ingressos | Evento, status e código aparecem |
| F03-C09 | Participante consultar ingresso de outro participante | Não expõe dados |
| F03-C10 | Alterar preço após primeira compra e comprar novamente | Cada ticket mantém preço da respectiva compra |
| F03-C11 | Compra via API e web no mesmo evento | Ambas disputam o mesmo limite de capacidade |

## Mapeamento PRD
- F03-A01 → C01, C03
- F03-A02 → C02
- F03-A03 → C03, C04
- F03-A04 → C05
- F03-A05 → C06, C07
- F03-A06 → C08, C09
- F03-A07 → C10
- F03-A08 cross F03→F04 → C01, C04
- F03-A09 cross F03→F05 → C08 e verificação do mesmo código no check-in
- F03-A10 cross F03→F07 → C11

## Evidência obrigatória
Salvar saída da rajada concorrente (contagem 202/409), IDs dos eventos/ingressos usados e logs sanitizados. Uma única execução não é suficiente.