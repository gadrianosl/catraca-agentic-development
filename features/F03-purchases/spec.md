# F03 — Spec: Vitrine, disponibilidade e compras

## Objetivo
Apresentar eventos elegíveis e realizar compra de exatamente um ingresso, tanto pelo fluxo web quanto pelo serviço compartilhado consumido pela API de parceiros.

## Regras
- Vitrine contém somente eventos published e não cancelados.
- Compra exige participante autenticado no canal web.
- Validar cartão com exatamente 16 dígitos antes de criar ticket.
- Criar ticket pending e responder sem esperar gateway.
- Ticket pending já ocupa vaga.
- Vagas ocupadas = pending + confirmed.
- Reserva de capacidade precisa ser atômica sob concorrência.
- Guardar código único e preço em centavos no momento da compra.
- Participante vê seus próprios tickets, evento, status e código.
- Compra API não fica vinculada a participante, mas cria ticket no mesmo domínio.

## Concorrência
Contrato exige duas rodadas de 30 POST simultâneos para lotação 5, com 5 respostas 202 e 25 respostas 409 em cada rodada. A estratégia concreta de lock deve ser decidida em ADR; contador separado por canal é proibido.

## Interface com F04
Após inserir ticket pending, publicar/agendar processamento assíncrono. A resposta HTTP da compra não espera a conclusão.