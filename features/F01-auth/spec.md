# F01 — Spec: Identidade e autorização

## Objetivo
Autenticar participantes e organizadores e garantir autorização no servidor. Organizadores são provisionados pela seed; somente participantes possuem cadastro público.

## Escopo
- Cadastro de participante com nome, e-mail único e senha armazenada com hash forte.
- Login/logout e sessão/token conforme decisão arquitetural.
- Papéis PARTICIPANT e ORGANIZER.
- Rotas e serviços para área do organizador protegidos por papel.
- Isolamento de eventos por organizerId, aplicado no backend.
- Seed de dois organizadores e um participante pertence ao harness, mas os identificadores/roles devem ser compatíveis com esta feature.

## Decisões
- Nunca confiar em organizerId enviado pelo cliente.
- Identidade do ator deve vir do principal autenticado.
- A consulta por eventId deve aplicar escopo de propriedade no backend.
- Visitante e participante recebem negação consistente ao acessar área do organizador.
- Credenciais seed são exclusivamente de desenvolvimento e documentadas no README.

## Não escopo
Cadastro de organizador, recuperação de senha por e-mail, MFA e provedores externos.

## Dependências / interfaces
Provê principal autenticado e role para F02/F03. F02 deve consultar a propriedade com base no principal, não em parâmetro informado pelo frontend.