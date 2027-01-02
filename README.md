# BetaForge

Plataforma que liga programadores de jogos a testers. Frontend em React (Vite), backend em Java com Spring Boot e base de dados PostgreSQL.

## Pastas
| Pasta | O que tem |
|---|---|
| `frontend/` | o site (React): páginas, componentes e o teste no browser |
| `backend/` | o servidor (Java e Spring Boot) e a base de dados |
| `deploy/` | ficheiros para publicar num servidor |
| `scripts/` | teste rápido do servidor |

## Requisitos
- Docker (com Docker Compose)
- Node.js 22

## Arrancar
```bash
docker compose up --build    # backend (8080), PostgreSQL e caixa de email de testes
```

Noutro terminal:
```bash
cd frontend
npm install
npm run dev                  # site em http://localhost:5173
```

Os emails de confirmação e de recuperação de password não são enviados de verdade: aparecem em http://localhost:8025 (Mailpit).

A base de dados começa vazia. Para a apagar e recomeçar (perde todos os dados): `docker compose down -v`.

## Testes
```bash
cd frontend && npm test      # frontend
mvn -f backend test          # backend (precisa de Java 25, Maven e Docker)
```
O GitHub Actions corre os testes em cada envio para o GitHub.

## Publicar online
Precisas de:
- um servidor Linux com Docker, com as portas 80 e 443 abertas;
- um domínio com o registo DNS a apontar para o servidor;
- um serviço de email com acesso SMTP.

No servidor:
```bash
git clone https://github.com/DanielAKAToine/BetaForge.git
cd BetaForge
cp .env.prod.example .env.prod   # preenche o ficheiro
docker compose -f compose.prod.yaml --env-file .env.prod up -d --build
```
O certificado HTTPS é pedido e renovado automaticamente.

Cópia de segurança da base de dados (guarda o ficheiro fora do servidor):
```bash
docker compose -f compose.prod.yaml --env-file .env.prod exec -T db pg_dump -U betaforge betaforge > copia.sql
```

### O que ainda falta para um site aberto ao público
- O registo diz quando um email já está registado.
- Não há limite de pedidos de registo nem de recuperação de password, por isso podem ser usados para enviar muitos emails.
