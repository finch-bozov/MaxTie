# MaxTie

A football match organization app. Spring Boot 4 + PostgreSQL backend, Angular frontend.
See [FEATURES.md](FEATURES.md) for what it does.

## Run it (one command)

Requires only [Docker](https://docs.docker.com/get-docker/) with Compose.

```bash
docker compose up --build
```

Then open <http://localhost:4200> and register an account.

The first build downloads dependencies and takes a few minutes; later starts are fast.
Database migrations run automatically on startup.

| Service  | URL                    | Notes                                  |
|----------|------------------------|----------------------------------------|
| Frontend | http://localhost:4200  | nginx; proxies `/api` and `/uploads`   |
| Backend  | http://localhost:8080  | Spring Boot REST API                   |
| Postgres | localhost:5432         | db / user / password: `maxtie`         |

Data (database and uploaded images) is kept in Docker volumes, so it survives restarts.
To wipe everything and start fresh: `docker compose down -v`.

### Configuration

Copy `.env.example` to `.env` to override defaults:

- `JWT_SECRET` — signing key, at least 32 characters. **Set this for anything other than a
  local demo**; the built-in default is public.
- `FRONTEND_PORT`, `BACKEND_PORT`, `POSTGRES_PORT` — host ports, if the defaults are taken.

### Sample data (optional)

`seed_sample_data.sql` fills the database with sample players, teams, events and feedback
(all seeded players use the password `test`). With the stack running:

```bash
docker compose exec -T postgres psql -U maxtie -d maxtie < seed_sample_data.sql
```

## Development without Docker for the app

Run only the database in Docker and the apps on your machine (needs JDK 21 and Node 22+):

```bash
docker compose up -d postgres
./mvnw spring-boot:run                 # backend on :8080
cd maxtie-ui && npm install && npm start   # frontend on :4200, proxies to :8080
```
