# F01 — Decisões de implementação

## Autenticação
- Sessão HTTP no servidor (cookie JSESSIONID), sem JWT nesta feature.
- Login/logout são endpoints JSON/HTTP; a sessão é invalidada no logout.
- CSRF permanece habilitado para operações que alteram estado. O cliente obtém token em GET /api/auth/csrf e envia o valor no header informado (por padrão X-XSRF-TOKEN) junto com o cookie XSRF-TOKEN.
- Senhas são armazenadas com BCrypt; cadastro público sempre cria papel PARTICIPANT.
- Papel ORGANIZER só é provisionado pela seed.

## API inicial
- POST /api/auth/register: { "name": "...", "email": "...", "password": "..." }, retorna 201; email duplicado 409; senha exige 12–72 caracteres.
- POST /api/auth/login: { "email": "...", "password": "..." }, cria sessão e retorna email/role.
- POST /api/auth/logout: invalida sessão e retorna 204.
- GET /api/auth/me: identidade autenticada.
- GET /api/auth/csrf: fornece token e nome do header.
- /api/organizer/** exige ORGANIZER; /api/participant/** exige PARTICIPANT.

## Integração com F02
OrganizerAccessService.requireOwnership(eventId, authenticatedOrganizerEmail) deve ser chamado no backend em toda operação de gestão por ID. Recurso de outro organizador retorna 404 para não revelar sua existência.
authenticatedOrganizerEmail deve vir de Authentication.getName(), nunca do corpo ou query string.
OrganizerAccessService não substitui a autorização por papel; ambas são necessárias.
event.organizer_id deve apontar para app_user.id.
app_user.role aceita somente PARTICIPANT e ORGANIZER.
