# BetaForge: passar do Firebase para Spring Boot

## Intenção
O Daniel sente que o Firebase limita muito o uso da aplicação. O BetaForge passa a ter um backend próprio em Java com Spring Boot, base de dados PostgreSQL e contas próprias, a correr com Docker.

## Objetivos
- Nenhuma dependência do Firebase no fim.
- `docker compose up` arranca backend, PostgreSQL e uma caixa de email de testes (Mailpit).
- O site em React mantém o aspeto, as páginas e as funcionalidades atuais.
- As regras de negócio e de permissões são garantidas no servidor.

## Fora do âmbito
- Publicar online (alojamento, domínio, email real, cópias de segurança).
- Redesenhar o site ou criar funcionalidades novas.
- Migrar dados do Firebase: a base de dados começa vazia.

## A evitar
- Perder algo que hoje funciona (confirmação de email, recuperar password, favoritos).
- Segurança apenas escondendo botões.

## Abordagens consideradas
| Abordagem | Vantagem | Desvantagem |
|---|---|---|
| A. Spring Boot, PostgreSQL, contas no Spring Security (**escolhida pelo Daniel**) | Sem Firebase, controlo total | Mais trabalho, sobretudo contas e emails |
| B. Como A, mas login no Firebase | Menos trabalho | Continua dependente |
| C. Como A, mas MongoDB | Dados mudam pouco | Relações menos naturais |

## Desenho
**Estrutura:** pasta `backend/` no mesmo repositório e `compose.yaml` na raiz. O frontend continua com `npm run dev` e usa o proxy do Vite para `/api`, evitando CORS.

**Tecnologia:** Java 25, Spring Boot 4 (última versão estável), Maven, Spring Data JPA, Flyway, Spring Security.

**Dados**
- `users`: email único, hash da password, email confirmado, nome, apelido, data de nascimento, tipo (player ou developer), dados de programador (tipo, estúdio, projeto principal), Discord e hardware.
- `projects`: dono, nome, plataforma, chaves disponíveis, requisitos, recompensas, data de fim, versão.
- `favorites`: jogador e projeto.
- `applications`: projeto, jogador, motivação, estado, chave, datas de candidatura e aprovação.
- `reviews`: candidatura, nota de 1 a 5, comentário, bugs, especificações.
- Tokens de confirmação de email e de recuperação de password, com validade e uso único.

**Contas**
- Sessão em cookie HttpOnly com proteção CSRF. A sessão expira 1 hora após o login, como hoje.
- Login só com email confirmado. Passwords guardadas com hash (BCrypt).
- Mantém as regras do registo: 18 a 120 anos; password com 8 caracteres, uma maiúscula e um número.
- Limite de tentativas de login falhadas.
- "Alterar password" no perfil continua a enviar o email de recuperação.

**Regras no servidor**
- A lista de projetos é pública.
- Só programadores criam projetos, e só o dono os edita.
- Só jogadores se candidatam e marcam favoritos; uma candidatura por jogador e projeto.
- Só o dono do projeto aprova ou rejeita, e apenas candidaturas pendentes.
- Aprovar gera a chave no servidor e desconta uma chave na mesma transação; sem chaves, falha.
- Avaliação: só numa candidatura aprovada, nos 15 dias seguintes, uma única vez.
- Cada utilizador só vê as suas candidaturas; o dono do projeto vê as que recebeu e as respetivas avaliações.

## Fases
Cada fase fica testada antes da seguinte, num ramo à parte. O site só fica completo no fim.
1. Base: Docker, base de dados e lista pública de projetos.
2. Contas: registo, confirmação, login, logout, recuperação.
3. Perfil, gestão de projetos e favoritos.
4. Candidaturas, chaves e avaliações.
5. Remover o Firebase e atualizar o README.

## Decisões minhas (a confirmar)
- A consola é detetada pela plataforma do projeto (corrige o caso especial do "tetris").
- "Recuperar password" responde sempre o mesmo, para não revelar que emails existem.
- Duas páginas novas simples, no estilo atual, para os links dos emails: confirmar email e definir nova password (com as regras do registo). Hoje são ecrãs do Firebase.
- Recuperar a password também confirma o email, para nenhuma conta ficar presa se o link de confirmação expirar.
- A data de fim do projeto não bloqueia candidaturas nem aprovações, como hoje.

## Ao critério de quem constrói
Formato dos endpoints, organização das classes, bibliotecas de teste e textos dos emails.
