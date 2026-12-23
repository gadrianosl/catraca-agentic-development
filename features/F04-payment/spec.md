# F04 — Spec: Gateway simulado e transições

## Objetivo
Simular pagamento externo de forma assíncrona e aplicar transições seguras de status.

## Regras de simulação
- Final 0001: aprovado, atraso aleatório/configurado entre 2–5 s.
- Final 0002: recusado, 2–5 s.
- Final 0003: aprovado, 30–40 s.
- Final 0004: recusado, 30–40 s.
- Qualquer outro final: recusado, 2–5 s.
- Cartão de 16 dígitos já validado por F03.

## Semântica
- Gateway recebe referência do ticket, nunca cria compra independente.
- A transição só ocorre se ticket ainda pending e evento não cancelado.
- Aprovação: pending → confirmed.
- Recusa: pending → declined.
- Cancelamento: confirmed → refunded; pending → cancelled em até 10 s.
- Resposta tardia ou repetida não altera status terminal.
- Processamento idempotente.

## Testabilidade
Permitir redução/configuração de delay somente em ambiente de teste, mantendo comportamento padrão exato para avaliador. Sem chave real.