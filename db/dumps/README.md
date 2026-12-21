# Database dumps

Point-in-time snapshots of the MaxTie PostgreSQL database (schema + data),
produced with `pg_dump`. Kept for future reference / reseeding.

| File | Contents | Safe for public repo? |
|------|----------|-----------------------|
| `maxtie_sanitized.sql.gz` | Full schema + data, but every player's `password_hash` is replaced with a dummy bcrypt hash and `email` with `<username>@example.com`. | **Yes** |
| `maxtie_full.sql.gz` | Full schema + data, including real password hashes and emails. | **No** — keep private. |

Both are plain-SQL dumps (`--no-owner --no-privileges`), gzip-compressed
(~0.8 MB each; ~4.2 MB uncompressed).

## Restore

Into a fresh database:

```bash
createdb maxtie                     # or: CREATE DATABASE maxtie;
gunzip -c maxtie_sanitized.sql.gz | psql -h localhost -U maxtie -d maxtie
```

The dump includes the `flyway_schema_history` table, so Flyway will see the
schema as already migrated up to the version captured at dump time.

## Sanitized dump credentials

In `maxtie_sanitized.sql.gz` every account shares the same placeholder bcrypt
hash, so the original passwords will **not** work. To log in after restoring a
sanitized dump, set a known password hash for a user, e.g.:

```sql
UPDATE players SET password_hash = '<bcrypt-of-your-choice>' WHERE username = 'test';
```

## Regenerate

```bash
# Full
pg_dump -h localhost -U maxtie -d maxtie --no-owner --no-privileges \
  | gzip -9 > db/dumps/maxtie_full.sql.gz

# Sanitized: dump, redact the players COPY block, then gzip.
# (See the project history for the redaction step.)
```
