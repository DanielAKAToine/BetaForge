# BetaForge

Plataforma que liga programadores de jogos a testers. Frontend em React (Vite), backend em Java com Spring Boot e base de dados PostgreSQL.

## Requisitos
- Docker (com Docker Compose)
- Node.js 22

## Arrancar
```bash
docker compose up --build    # backend (8080), PostgreSQL e caixa de email de testes
npm install
npm run dev                  # site em http://localhost:5173
```

Os emails de confirmação e de recuperação de password não são enviados de verdade: aparecem em http://localhost:8025 (Mailpit).

A base de dados começa vazia. Para a apagar e recomeçar (perde todos os dados): `docker compose down -v`.

## Testes
```bash
npm test                     # frontend
mvn -f backend test          # backend (precisa de Java 25, Maven e Docker)
```
O GitHub Actions corre os testes em cada envio para o ramo `backend-spring-boot`.

## Antes de publicar online
Esta configuração é só para o teu computador: a password da base de dados é de desenvolvimento e não há HTTPS. Para publicar é preciso mudar as passwords, usar HTTPS com cookie `secure`, configurar um serviço de email e fazer cópias de segurança.
