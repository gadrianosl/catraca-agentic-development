# F01 — Plano de implementação

1. Definir entidades User, enum Role e migração/schema.
2. Implementar cadastro público de participante com validação e hash de senha.
3. Implementar autenticação e logout; documentar política de sessão/token e CSRF.
4. Implementar autorização por role no backend.
5. Implementar mecanismo reutilizável para validar organizerId do recurso contra principal.
6. Integrar com seed idempotente de organizadores e participante.
7. Criar testes unitários e HTTP para autenticação, papéis e acesso direto por ID.
8. Executar `make gates` (quando harness existir) e registrar evidências para avaliador independente.

## Entrega
Código, migrações, testes e documentação de configuração. Não incluir dados de senha em texto puro no banco.